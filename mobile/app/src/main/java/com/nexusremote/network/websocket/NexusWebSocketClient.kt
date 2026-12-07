package com.nexusremote.network.websocket

import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.models.TelemetryMetrics
import com.nexusremote.network.api.HostClientFactory
import com.nexusremote.network.protocol.CommandRequestEnvelope
import com.nexusremote.network.protocol.CommandResponseEnvelope
import com.nexusremote.network.protocol.ProtocolEventEnvelope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NexusWebSocketClient @Inject constructor(
    private val hostClientFactory: HostClientFactory,
    private val json: Json,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _telemetryEvents = MutableSharedFlow<TelemetryMetrics>(extraBufferCapacity = 16)
    val telemetryEvents: SharedFlow<TelemetryMetrics> = _telemetryEvents.asSharedFlow()

    private val pendingResponses = ConcurrentHashMap<String, CompletableDeferred<CommandResponseEnvelope>>()

    @Volatile
    private var activeSocket: WebSocket? = null
    @Volatile
    private var activeClient: OkHttpClient? = null
    @Volatile
    private var activeClientId: String = ""
    @Volatile
    private var activeComputer: PairedComputer? = null
    @Volatile
    private var activeSecret: String = ""
    @Volatile
    private var autoReconnectEnabled: Boolean = true
    @Volatile
    private var manualDisconnect: Boolean = false
    private var reconnectJob: Job? = null

    fun connect(
        computer: PairedComputer,
        mobileClientId: String,
        deviceSecret: String,
        autoReconnect: Boolean = true,
    ) {
        reconnectJob?.cancel()
        closeSocketOnly()
        manualDisconnect = false
        activeComputer = computer
        activeClientId = mobileClientId
        activeSecret = deviceSecret
        autoReconnectEnabled = autoReconnect

        openSocket(computer, mobileClientId, deviceSecret, attempt = 0)
    }

    private fun openSocket(
        computer: PairedComputer,
        mobileClientId: String,
        deviceSecret: String,
        attempt: Int,
    ) {
        _connectionState.value = if (attempt == 0) {
            ConnectionState.Connecting(computer.host)
        } else {
            ConnectionState.Reconnecting(attempt, computer.host)
        }

        val okHttp = runCatching {
            hostClientFactory.createPinnedOkHttpClient(
                host = computer.host,
                expectedFingerprintSha256 = computer.tlsFingerprintSha256,
            )
        }.getOrElse { err ->
            _connectionState.value = ConnectionState.Error(err.message ?: "TLS Pinning setup failed", isAuthError = false)
            return
        }
        activeClient = okHttp

        val request = Request.Builder()
            .url("wss://${computer.host}:${computer.port}${ProtocolConstants.WS_CONTROL_PATH}")
            .build()

        activeSocket = okHttp.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    scope.launch {
                        performHandshake(webSocket, computer, mobileClientId, deviceSecret)
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleIncomingText(text)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    handleDisconnect(code, reason)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    handleFailure(t)
                }
            },
        )
    }

    private suspend fun performHandshake(
        webSocket: WebSocket,
        computer: PairedComputer,
        mobileClientId: String,
        deviceSecret: String,
    ) {
        val reqId = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<CommandResponseEnvelope>()
        pendingResponses[reqId] = deferred

        val envelope = CommandRequestEnvelope(
            requestId = reqId,
            deviceId = mobileClientId,
            action = ProtocolConstants.ACTION_AUTH_HANDSHAKE,
            payload = buildJsonObject { put("auth_token", deviceSecret) },
        )

        val sent = webSocket.send(json.encodeToString(CommandRequestEnvelope.serializer(), envelope))
        if (!sent) {
            pendingResponses.remove(reqId)
            _connectionState.value = ConnectionState.Error("Failed to transmit auth handshake.")
            return
        }

        val resp = runCatching { withTimeout(8_000L) { deferred.await() } }
            .getOrElse {
                pendingResponses.remove(reqId)
                _connectionState.value = ConnectionState.Error("Auth handshake timed out.")
                webSocket.close(4008, "Handshake timeout")
                return
            }

        if (resp.status == "success" && resp.data != null) {
            val sessionId = resp.data["session_id"]?.jsonPrimitive?.content.orEmpty()
            val perms = resp.data["permissions"]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }?.toSet()
                ?: computer.permissions.toSet()
            _connectionState.value = ConnectionState.Connected(
                computerId = computer.id,
                computerName = computer.displayName,
                host = computer.host,
                port = computer.port,
                sessionId = sessionId,
                connectionType = ConnectionType.LOCAL_LAN,
                grantedPermissions = perms,
                lastCommunicationIso = Instant.now().toString(),
            )
            // Request telemetry push stream (also backed by adaptive polling on ViewModel/Repo if Gap G-01 applies)
            runCatching {
                sendCommand(ProtocolConstants.ACTION_SYSTEM_SUBSCRIBE_TELEMETRY, buildJsonObject { put("interval_ms", 1000) })
            }
        } else {
            val errMsg = resp.error?.message ?: "Authentication rejected by desktop host."
            val errCode = resp.error?.code.orEmpty()
            val isAuth = errCode == "UNAUTHORIZED" || errCode == "DEVICE_REVOKED" || errCode == "INVALID_CREDENTIALS"
            manualDisconnect = isAuth // Do not endlessly auto-reconnect if device is revoked
            _connectionState.value = ConnectionState.Error("$errCode: $errMsg", isAuthError = isAuth)
            webSocket.close(4401, errCode)
        }
    }

    private fun handleIncomingText(text: String) {
        runCatching {
            val element = json.parseToJsonElement(text) as? JsonObject ?: return
            val messageType = element["message_type"]?.jsonPrimitive?.content.orEmpty()
            if (messageType == "event") {
                val event = json.decodeFromJsonElement(ProtocolEventEnvelope.serializer(), element)
                if (event.eventType == ProtocolConstants.EVENT_TELEMETRY_UPDATE) {
                    _telemetryEvents.tryEmit(parseTelemetry(event.data))
                }
            } else {
                val response = json.decodeFromJsonElement(CommandResponseEnvelope.serializer(), element)
                touchLastCommunication()
                pendingResponses.remove(response.requestId)?.complete(response)
            }
        }
    }

    private fun touchLastCommunication() {
        val current = _connectionState.value
        if (current is ConnectionState.Connected) {
            _connectionState.value = current.copy(lastCommunicationIso = Instant.now().toString())
        }
    }

    suspend fun sendCommand(
        action: String,
        payload: JsonObject = buildJsonObject {},
        timeoutMs: Long = 10_000L,
    ): CommandResponseEnvelope {
        val socket = activeSocket ?: throw IllegalStateException("Not connected to desktop agent.")
        val reqId = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<CommandResponseEnvelope>()
        pendingResponses[reqId] = deferred

        val envelope = CommandRequestEnvelope(
            requestId = reqId,
            deviceId = activeClientId,
            action = action,
            payload = payload,
        )
        val raw = json.encodeToString(CommandRequestEnvelope.serializer(), envelope)
        if (!socket.send(raw)) {
            pendingResponses.remove(reqId)
            throw IllegalStateException("WebSocket send failed for $action.")
        }

        return try {
            withTimeout(timeoutMs) { deferred.await() }
        } catch (t: Throwable) {
            pendingResponses.remove(reqId)
            throw t
        }
    }

    fun sendFireAndForget(action: String, payload: JsonObject = buildJsonObject {}): Boolean {
        val socket = activeSocket ?: return false
        if (_connectionState.value !is ConnectionState.Connected) return false
        val envelope = CommandRequestEnvelope(
            requestId = UUID.randomUUID().toString(),
            deviceId = activeClientId,
            action = action,
            payload = payload,
        )
        return socket.send(json.encodeToString(CommandRequestEnvelope.serializer(), envelope))
    }

    private fun handleDisconnect(code: Int, reason: String) {
        cancelAllPending(IllegalStateException("Disconnected ($code): $reason"))
        if (manualDisconnect || code == 4401) {
            if (_connectionState.value !is ConnectionState.Error) {
                _connectionState.value = ConnectionState.Disconnected
            }
            return
        }
        scheduleReconnect()
    }

    private fun handleFailure(t: Throwable) {
        cancelAllPending(t)
        if (manualDisconnect) {
            _connectionState.value = ConnectionState.Disconnected
            return
        }
        val msg = t.message ?: "Connection lost"
        if (msg.contains("fingerprint mismatch", ignoreCase = true) || msg.contains("CertificateException", ignoreCase = true)) {
            manualDisconnect = true
            _connectionState.value = ConnectionState.Error("TLS Certificate Pinning Rejected Host: $msg", isAuthError = true)
            return
        }
        _connectionState.value = ConnectionState.Error(msg)
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        val computer = activeComputer ?: return
        if (!autoReconnectEnabled || manualDisconnect) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            var attempt = 1
            while (attempt <= 5 && !manualDisconnect && autoReconnectEnabled) {
                delay((attempt * 2000L).coerceAtMost(10_000L))
                if (manualDisconnect) break
                openSocket(computer, activeClientId, activeSecret, attempt)
                delay(6_000L)
                if (_connectionState.value is ConnectionState.Connected) break
                attempt++
            }
        }
    }

    fun disconnect() {
        manualDisconnect = true
        reconnectJob?.cancel()
        closeSocketOnly()
        cancelAllPending(IllegalStateException("Disconnected by user"))
        _connectionState.value = ConnectionState.Disconnected
    }

    private fun closeSocketOnly() {
        runCatching { activeSocket?.close(1000, "Client closed") }
        activeSocket = null
        activeClient?.dispatcher?.executorService?.shutdown()
        activeClient = null
    }

    private fun cancelAllPending(cause: Throwable) {
        val keys = pendingResponses.keys.toList()
        for (k in keys) {
            pendingResponses.remove(k)?.completeExceptionally(cause)
        }
    }

    fun parseTelemetry(data: JsonObject): TelemetryMetrics {
        return TelemetryMetrics(
            cpuPercent = data["cpu_percent"]?.jsonPrimitive?.floatOrNull ?: 0f,
            cpuCount = data["cpu_count"]?.jsonPrimitive?.intOrNull ?: 1,
            ramTotalGb = data["ram_total_gb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            ramUsedGb = data["ram_used_gb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            ramPercent = data["ram_percent"]?.jsonPrimitive?.floatOrNull ?: 0f,
            diskTotalGb = data["disk_total_gb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            diskUsedGb = data["disk_used_gb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            diskPercent = data["disk_percent"]?.jsonPrimitive?.floatOrNull ?: 0f,
            netSentKbps = data["net_sent_kbps"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            netRecvKbps = data["net_recv_kbps"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            batteryPercent = data["battery_percent"]?.jsonPrimitive?.floatOrNull,
            batteryCharging = data["battery_charging"]?.jsonPrimitive?.booleanOrNull,
            uptimeSeconds = data["uptime_seconds"]?.jsonPrimitive?.longOrNull ?: 0L,
            computerName = data["computer_name"]?.jsonPrimitive?.content.orEmpty(),
            osVersion = data["os_version"]?.jsonPrimitive?.content.orEmpty(),
            timestamp = data["timestamp"]?.jsonPrimitive?.content.orEmpty(),
        )
    }
}
