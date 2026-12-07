package com.nexusremote

import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.utils.Sha256Utils
import com.nexusremote.network.protocol.CommandRequestEnvelope
import com.nexusremote.network.protocol.CommandResponseEnvelope
import com.nexusremote.security.authentication.PinnedFingerprintTrustManager
import com.nexusremote.security.permissions.RbacPermissionChecker
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.cert.CertificateException
import java.security.cert.X509Certificate

class ProtocolAndSecurityTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `command and response envelopes serialize matching desktop schema`() {
        val req = CommandRequestEnvelope(
            requestId = "req-001",
            deviceId = "dev-hash-123",
            action = ProtocolConstants.ACTION_SYSTEM_GET_METRICS,
            timestamp = "2026-12-07T12:00:00Z",
            payload = buildJsonObject { put("interval_ms", 1000) },
        )
        val encoded = json.encodeToString(CommandRequestEnvelope.serializer(), req)
        assertTrue(encoded.contains("\"protocol_version\":\"1.0\""))
        assertTrue(encoded.contains("\"message_type\":\"command\""))
        assertTrue(encoded.contains("\"request_id\":\"req-001\""))

        val rawResp = """
            {"protocol_version":"1.0","message_type":"response","request_id":"req-001","status":"error","error":{"code":"PERMISSION_DENIED","message":"Denied"}}
        """.trimIndent()
        val decoded = json.decodeFromString(CommandResponseEnvelope.serializer(), rawResp)
        assertEquals("error", decoded.status)
        assertEquals("PERMISSION_DENIED", decoded.error?.code)
    }

    @Test
    fun `pinned trust manager accepts matching sha256 fingerprint`() {
        val certBytes = "mock-der-certificate-bytes".toByteArray()
        val expectedFps = Sha256Utils.sha256ColonHex(certBytes)
        val cert = mockk<X509Certificate> {
            every { encoded } returns certBytes
        }

        val tm = PinnedFingerprintTrustManager(expectedFps)
        tm.checkServerTrusted(arrayOf(cert), "ECDHE_RSA")
    }

    @Test(expected = CertificateException::class)
    fun `pinned trust manager rejects mismatched certificate fingerprint`() {
        val legitimateFps = Sha256Utils.sha256ColonHex("real-cert".toByteArray())
        val rogueCert = mockk<X509Certificate> {
            every { encoded } returns "rogue-mitm-cert".toByteArray()
        }

        val tm = PinnedFingerprintTrustManager(legitimateFps)
        tm.checkServerTrusted(arrayOf(rogueCert), "ECDHE_RSA")
    }

    @Test(expected = CertificateException::class)
    fun `pinned trust manager rejects empty certificate chain`() {
        val validFps = Sha256Utils.sha256ColonHex("real-cert".toByteArray())
        val tm = PinnedFingerprintTrustManager(validFps)
        tm.checkServerTrusted(emptyArray(), "RSA")
    }

    @Test
    fun `rbac permission checker enforces runtime scopes files apps screen`() {
        val checker = RbacPermissionChecker()
        val granted = setOf("system", "input", "files")

        assertTrue(checker.isActionPermitted(granted, ProtocolConstants.ACTION_AUTH_HANDSHAKE))
        assertTrue(checker.isActionPermitted(granted, ProtocolConstants.ACTION_SYSTEM_GET_METRICS))
        assertTrue(checker.isActionPermitted(granted, ProtocolConstants.ACTION_FILE_LIST_DIRECTORY))
        assertFalse(checker.isActionPermitted(granted, ProtocolConstants.ACTION_POWER_LOCK))
        assertFalse(checker.isActionPermitted(granted, ProtocolConstants.ACTION_APP_LIST_RUNNING))
        assertFalse(checker.isActionPermitted(granted, ProtocolConstants.ACTION_SCREEN_CAPTURE_FRAME))
    }
}
