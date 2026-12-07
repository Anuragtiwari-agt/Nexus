package com.nexusremote.domain.usecases

import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.network.protocol.DesktopQrPayload
import kotlinx.serialization.json.Json
import java.time.Instant
import javax.inject.Inject

sealed class QrParseResult {
    data class Valid(val payload: DesktopQrPayload) : QrParseResult()
    data class Expired(val pcName: String) : QrParseResult()
    data class Invalid(val reason: String) : QrParseResult()
}

class QrPayloadParser @Inject constructor(
    private val json: Json,
) {
    fun parseAndValidate(rawQr: String, now: Instant = Instant.now()): QrParseResult {
        val trimmed = rawQr.trim()
        if (trimmed.isEmpty()) return QrParseResult.Invalid("QR payload is empty.")

        val payload = runCatching {
            json.decodeFromString(DesktopQrPayload.serializer(), trimmed)
        }.getOrElse {
            return QrParseResult.Invalid("Not a valid NEXUS Remote pairing QR code.")
        }

        if (payload.version != ProtocolConstants.PROTOCOL_VERSION) {
            return QrParseResult.Invalid("Incompatible protocol version: ${payload.version}")
        }
        if (payload.host.isBlank() || payload.port !in 1..65535 || payload.token.isBlank() || payload.pin.length != 6) {
            return QrParseResult.Invalid("QR code is missing required host, port, token, or 6-digit PIN.")
        }
        if (payload.fingerprint.isBlank()) {
            return QrParseResult.Invalid("QR code lacks required TLS certificate fingerprint.")
        }

        val expInstant = runCatching { Instant.parse(payload.expiresAtIso) }.getOrNull()
            ?: return QrParseResult.Invalid("Invalid pairing expiry timestamp.")
        if (!expInstant.isAfter(now)) {
            return QrParseResult.Expired(payload.pcName)
        }

        return QrParseResult.Valid(payload)
    }
}
