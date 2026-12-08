package com.nexusremote.network.protocol

import com.nexusremote.core.constants.ProtocolConstants
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import java.time.Instant
import java.util.UUID

@Serializable
data class CommandRequestEnvelope(
    @SerialName("protocol_version") val protocolVersion: String = ProtocolConstants.PROTOCOL_VERSION,
    @SerialName("message_type") val messageType: String = "command",
    @SerialName("request_id") val requestId: String = UUID.randomUUID().toString(),
    @SerialName("device_id") val deviceId: String,
    @SerialName("action") val action: String,
    @SerialName("timestamp") val timestamp: String = Instant.now().toString(),
    @SerialName("payload") val payload: JsonObject = buildJsonObject {},
)

@Serializable
data class ProtocolErrorDetail(
    @SerialName("code") val code: String,
    @SerialName("message") val message: String,
    @SerialName("details") val details: JsonObject? = null,
)

@Serializable
data class CommandResponseEnvelope(
    @SerialName("protocol_version") val protocolVersion: String = ProtocolConstants.PROTOCOL_VERSION,
    @SerialName("message_type") val messageType: String = "response",
    @SerialName("request_id") val requestId: String = "",
    @SerialName("status") val status: String = "error",
    @SerialName("data") val data: JsonObject? = null,
    @SerialName("error") val error: ProtocolErrorDetail? = null,
    @SerialName("timestamp") val timestamp: String = "",
)

@Serializable
data class ProtocolEventEnvelope(
    @SerialName("protocol_version") val protocolVersion: String = ProtocolConstants.PROTOCOL_VERSION,
    @SerialName("message_type") val messageType: String = "event",
    @SerialName("event_type") val eventType: String = "",
    @SerialName("timestamp") val timestamp: String = "",
    @SerialName("data") val data: JsonObject = buildJsonObject {},
)

/**
 * Schema inside desktop PairingView QR Code (`app/security/pairing.py` lines 69-78)
 */
@Serializable
data class DesktopQrPayload(
    @SerialName("v") val version: String = "1.0",
    @SerialName("host") val host: String,
    @SerialName("port") val port: Int,
    @SerialName("fps") val fingerprint: String,
    @SerialName("token") val token: String,
    @SerialName("pin") val pin: String,
    @SerialName("pc") val pcName: String,
    @SerialName("exp") val expiresAtIso: String,
)

@Serializable
data class DiscoveryApiResponse(
    @SerialName("status") val status: String,
    @SerialName("data") val data: DiscoveryDataDto,
)

@Serializable
data class DiscoveryDataDto(
    @SerialName("agent_name") val agentName: String = "NEXUS Remote",
    @SerialName("version") val version: String = "1.0.0",
    @SerialName("protocol_version") val protocolVersion: String = "1.0",
    @SerialName("hostname") val hostname: String = "",
    @SerialName("os") val os: String = "",
    @SerialName("lan_ip") val lanIp: String = "",
    @SerialName("port") val port: Int = 8443,
    @SerialName("tls_fingerprint_sha256") val tlsFingerprintSha256: String = "",
    @SerialName("pairing_mode_active") val pairingModeActive: Boolean = true,
    @SerialName("active_sessions") val activeSessions: Int = 0,
)

@Serializable
data class PairingRequestDto(
    @SerialName("token") val token: String? = null,
    @SerialName("pin") val pin: String,
    @SerialName("client_name") val clientName: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("public_key_pem") val publicKeyPem: String,
)

@Serializable
data class PairingResponseDto(
    @SerialName("status") val status: String,
    @SerialName("message") val message: String,
    @SerialName("approval_id") val approvalId: String? = null,
    @SerialName("data") val data: PairingApprovedDataDto? = null,
)

@Serializable
data class PairingApprovedDataDto(
    @SerialName("device_secret") val deviceSecret: String = "",
    @SerialName("client_id") val clientId: String = "",
)

@Serializable
data class FileUploadResponseDto(
    @SerialName("status") val status: String,
    @SerialName("data") val data: FileUploadDataDto? = null,
)

@Serializable
data class FileUploadDataDto(
    @SerialName("path") val path: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("sha256") val sha256: String = "",
)
