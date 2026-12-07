package com.nexusremote.data.repositories

import android.content.Context
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.service.RemoteSessionForegroundService
import com.nexusremote.data.local.ActivityLogDao
import com.nexusremote.data.local.ActivityLogEntity
import com.nexusremote.data.local.PairedComputerDao
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.models.ActivityLogEntry
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.models.TelemetryMetrics
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.network.websocket.NexusWebSocketClient
import com.nexusremote.security.device_identity.DeviceIdentityManager
import com.nexusremote.security.permissions.RbacPermissionChecker
import com.nexusremote.security.secure_storage.SecureCredentialStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteSessionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val webSocketClient: NexusWebSocketClient,
    private val pairedComputerDao: PairedComputerDao,
    private val activityLogDao: ActivityLogDao,
    private val credentialStore: SecureCredentialStore,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val settingsDataStore: UserSettingsDataStore,
    private val rbacChecker: RbacPermissionChecker,
) : RemoteSessionRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val connectionState: StateFlow<ConnectionState> = webSocketClient.connectionState
    override val telemetryEvents: SharedFlow<TelemetryMetrics> = webSocketClient.telemetryEvents

    init {
        RemoteSessionForegroundService.onDisconnectRequested = { disconnect() }
        repoScope.launch {
            connectionState.collect { state ->
                val prefs = settingsDataStore.preferencesFlow.first()
                when (state) {
                    is ConnectionState.Connected -> {
                        pairedComputerDao.updateConnectionMeta(
                            id = state.computerId,
                            timestampMs = System.currentTimeMillis(),
                            type = state.connectionType.name,
                            host = state.host,
                            port = state.port,
                            permissionsCsv = state.grantedPermissions.joinToString(","),
                        )
                        if (prefs.keepForegroundSession) {
                            RemoteSessionForegroundService.start(context, state.computerName, state.host)
                        }
                    }
                    ConnectionState.Disconnected -> {
                        RemoteSessionForegroundService.stop(context)
                    }
                    is ConnectionState.Error -> {
                        if (state.isAuthError) RemoteSessionForegroundService.stop(context)
                    }
                    else -> Unit
                }
            }
        }
    }

    override suspend fun connectToComputer(computerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val entity = pairedComputerDao.getById(computerId)
                ?: throw IllegalStateException("Computer record not found.")
            val secret = credentialStore.getDeviceSecret(computerId)
                ?: throw IllegalStateException("Missing device secret in Android Keystore. Please re-pair.")
            val pinnedFps = credentialStore.getPinnedFingerprint(computerId) ?: entity.tlsFingerprintSha256
            val clientId = deviceIdentityManager.getOrCreateClientId()
            val prefs = settingsDataStore.preferencesFlow.first()

            val domainComputer = PairedComputer(
                id = entity.id,
                displayName = entity.displayName,
                hostname = entity.hostname,
                osVersion = entity.osVersion,
                host = entity.host,
                port = entity.port,
                tlsFingerprintSha256 = pinnedFps,
                permissions = entity.permissionsCsv.split(",").filter { it.isNotBlank() },
                connectionType = ConnectionType.LOCAL_LAN,
                lastConnectedAt = entity.lastConnectedAt,
                createdAt = entity.createdAt,
            )

            webSocketClient.connect(
                computer = domainComputer,
                mobileClientId = clientId,
                deviceSecret = secret,
                autoReconnect = prefs.autoReconnect,
            )
            settingsDataStore.updateDefaultComputer(computerId)
            logActivity("AUTH", "session.connect", "INITIATED", "Connecting to ${entity.host}:${entity.port}")
        }
    }

    override fun disconnect() {
        val prev = connectionState.value
        webSocketClient.disconnect()
        RemoteSessionForegroundService.stop(context)
        if (prev is ConnectionState.Connected) {
            repoScope.launch {
                activityLogDao.insert(
                    ActivityLogEntity(
                        computerId = prev.computerId,
                        computerName = prev.computerName,
                        category = "AUTH",
                        action = "session.disconnect",
                        status = "SUCCESS",
                        connectionType = prev.connectionType.label,
                        details = "Disconnected by user",
                        timestampMs = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    override fun hasPermission(scope: String): Boolean {
        val state = connectionState.value
        return if (state is ConnectionState.Connected) {
            state.grantedPermissions.contains(scope)
        } else {
            false
        }
    }

    override suspend fun fetchMetricsSnapshot(): Result<TelemetryMetrics> = withContext(Dispatchers.IO) {
        runCatching {
            if (!rbacChecker.isActionPermitted(currentPermissions(), ProtocolConstants.ACTION_SYSTEM_GET_METRICS)) {
                throw SecurityException("Device lacks 'system' permission.")
            }
            val resp = webSocketClient.sendCommand(ProtocolConstants.ACTION_SYSTEM_GET_METRICS, buildJsonObject {})
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to fetch system metrics")
            }
            webSocketClient.parseTelemetry(resp.data)
        }
    }

    override fun observeActivityLogs(): Flow<List<ActivityLogEntry>> {
        return activityLogDao.observeRecent().map { items ->
            items.map {
                ActivityLogEntry(
                    id = it.id,
                    computerId = it.computerId,
                    computerName = it.computerName,
                    category = it.category,
                    action = it.action,
                    status = it.status,
                    connectionType = it.connectionType,
                    details = it.details,
                    timestampMs = it.timestampMs,
                )
            }
        }
    }

    override suspend fun logActivity(category: String, action: String, status: String, details: String) {
        withContext(Dispatchers.IO) {
            val state = connectionState.value as? ConnectionState.Connected
            activityLogDao.insert(
                ActivityLogEntity(
                    computerId = state?.computerId ?: "local",
                    computerName = state?.computerName ?: "None",
                    category = category,
                    action = action,
                    status = status,
                    connectionType = state?.connectionType?.label ?: ConnectionType.DISCONNECTED.label,
                    details = details,
                    timestampMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun clearActivityLogs() = withContext(Dispatchers.IO) {
        activityLogDao.clearAll()
    }

    private fun currentPermissions(): Set<String> {
        return (connectionState.value as? ConnectionState.Connected)?.grantedPermissions ?: emptySet()
    }
}
