package com.nexusremote.data.repositories

import com.nexusremote.data.local.PairedComputerDao
import com.nexusremote.data.local.PairedComputerEntity
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.network.api.HostClientFactory
import com.nexusremote.network.discovery.LanDiscoveryManager
import com.nexusremote.network.protocol.PairingRequestDto
import com.nexusremote.security.device_identity.DeviceIdentityManager
import com.nexusremote.security.secure_storage.SecureCredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.HttpException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PairingRepositoryImpl @Inject constructor(
    private val hostClientFactory: HostClientFactory,
    private val lanDiscoveryManager: LanDiscoveryManager,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val credentialStore: SecureCredentialStore,
    private val pairedComputerDao: PairedComputerDao,
) : PairingRepository {

    @Volatile
    private var prefillHost: DiscoveredHost? = null

    override fun discoverLanHosts(): Flow<List<DiscoveredHost>> = lanDiscoveryManager.discoverHosts()

    override fun setPrefillHost(host: DiscoveredHost?) {
        prefillHost = host
    }

    override fun consumePrefillHost(): DiscoveredHost? {
        val current = prefillHost
        prefillHost = null
        return current
    }

    override suspend fun probeHost(host: String, port: Int): Result<DiscoveredHost> = withContext(Dispatchers.IO) {
        runCatching {
            val (api, capturingTm) = hostClientFactory.createDiscoveryApi(host, port)
            val response = api.getDiscoveryInfo()
            val dto = response.data
            val fps = dto.tlsFingerprintSha256.ifBlank { capturingTm.capturedSha256ColonHex.orEmpty() }
            DiscoveredHost(
                hostname = dto.hostname.ifBlank { host },
                hostIp = dto.lanIp.ifBlank { host },
                port = dto.port,
                tlsFingerprintSha256 = fps,
                protocolVersion = dto.protocolVersion,
                agentVersion = dto.version,
                osVersion = dto.os,
                pairingActive = dto.pairingModeActive,
            )
        }
    }

    override suspend fun submitPairingRequest(
        host: String,
        port: Int,
        fingerprintSha256: String,
        token: String?,
        pin: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = hostClientFactory.createPinnedApi(host, port, fingerprintSha256)
            val clientId = deviceIdentityManager.getOrCreateClientId()
            val pubKeyPem = deviceIdentityManager.getOrCreatePublicKeyPem()
            val clientName = deviceIdentityManager.getDeviceDisplayName()

            val resp = try {
                api.requestPairing(
                    PairingRequestDto(
                        token = token?.trim()?.takeIf { it.isNotEmpty() },
                        pin = pin.trim(),
                        clientName = clientName,
                        clientId = clientId,
                        publicKeyPem = pubKeyPem,
                    ),
                )
            } catch (http: HttpException) {
                val rawBody = runCatching { http.response()?.errorBody()?.string() }.getOrNull().orEmpty()
                val detail = runCatching { JSONObject(rawBody).optString("detail") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                throw IllegalStateException(detail ?: "Pairing rejected (${http.code()}): ${http.message()}")
            }
            resp.approvalId ?: throw IllegalStateException(resp.message)
        }
    }

    override suspend fun pollPairingApproval(
        host: String,
        port: Int,
        fingerprintSha256: String,
        approvalId: String,
        fallbackHostname: String,
        osVersion: String,
    ): Result<PairedComputer?> = withContext(Dispatchers.IO) {
        runCatching {
            val api = hostClientFactory.createPinnedApi(host, port, fingerprintSha256)
            val status = api.getPairingStatus(approvalId)
            when (status.status) {
                "pending_approval" -> null
                "rejected" -> throw IllegalStateException(status.message)
                "approved" -> {
                    val secret = status.data?.deviceSecret?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Approved response omitted device_secret.")
                    val computerId = UUID.nameUUIDFromBytes("$fallbackHostname|$fingerprintSha256".toByteArray()).toString()
                    credentialStore.saveDeviceSecret(computerId, secret)
                    credentialStore.savePinnedFingerprint(computerId, fingerprintSha256)

                    val defaultPerms = listOf("system", "input", "files", "apps", "power", "media", "clipboard", "screen")
                    val now = System.currentTimeMillis()
                    val entity = PairedComputerEntity(
                        id = computerId,
                        displayName = fallbackHostname,
                        hostname = fallbackHostname,
                        osVersion = osVersion.ifBlank { "Windows 10/11" },
                        host = host,
                        port = port,
                        tlsFingerprintSha256 = fingerprintSha256,
                        permissionsCsv = defaultPerms.joinToString(","),
                        connectionType = ConnectionType.LOCAL_LAN.name,
                        lastConnectedAt = now,
                        createdAt = now,
                    )
                    pairedComputerDao.upsert(entity)
                    entity.toDomain()
                }
                else -> throw IllegalStateException("Unexpected pairing status: ${status.status}")
            }
        }
    }

    override fun observePairedComputers(): Flow<List<PairedComputer>> {
        return pairedComputerDao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getPairedComputers(): List<PairedComputer> = withContext(Dispatchers.IO) {
        pairedComputerDao.getAll().map { it.toDomain() }
    }

    override suspend fun updateComputerEndpoint(id: String, host: String, port: Int) = withContext(Dispatchers.IO) {
        if (host.isNotBlank() && port in 1..65535) {
            pairedComputerDao.updateEndpoint(id, host.trim(), port)
        }
    }

    override suspend fun renameComputer(id: String, newName: String) = withContext(Dispatchers.IO) {
        if (newName.isNotBlank()) pairedComputerDao.rename(id, newName.trim())
    }

    override suspend fun forgetComputer(id: String) = withContext(Dispatchers.IO) {
        credentialStore.removeComputerCredentials(id)
        pairedComputerDao.deleteById(id)
    }

    private fun PairedComputerEntity.toDomain(): PairedComputer {
        val perms = permissionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val connType = runCatching { ConnectionType.valueOf(connectionType) }.getOrDefault(ConnectionType.LOCAL_LAN)
        return PairedComputer(
            id = id,
            displayName = displayName,
            hostname = hostname,
            osVersion = osVersion,
            host = host,
            port = port,
            tlsFingerprintSha256 = tlsFingerprintSha256,
            permissions = perms,
            connectionType = connType,
            lastConnectedAt = lastConnectedAt,
            createdAt = createdAt,
        )
    }
}
