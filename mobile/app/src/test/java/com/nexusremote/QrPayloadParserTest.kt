package com.nexusremote

import com.nexusremote.domain.usecases.QrParseResult
import com.nexusremote.domain.usecases.QrPayloadParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class QrPayloadParserTest {

    private val parser = QrPayloadParser(Json { ignoreUnknownKeys = true })
    private val now = Instant.parse("2026-12-07T10:00:00Z")

    @Test
    fun `valid desktop QR payload parses cleanly`() {
        val raw = """
            {"v":"1.0","host":"192.168.1.42","port":8443,"fps":"44:BB:11:D7:30:75:9A:CB:03:0C:80:B1:67:45:50:90:E1:1D:BC:AD:C6:D4:82:76:FD:4E:C8:3F:A6:86:DF:5D","token":"abc123token","pin":"492018","pc":"TITAN-PC","exp":"2026-12-07T10:03:00Z"}
        """.trimIndent()

        val result = parser.parseAndValidate(raw, now)
        assertTrue(result is QrParseResult.Valid)
        val payload = (result as QrParseResult.Valid).payload
        assertEquals("192.168.1.42", payload.host)
        assertEquals(8443, payload.port)
        assertEquals("492018", payload.pin)
        assertEquals("TITAN-PC", payload.pcName)
    }

    @Test
    fun `expired QR payload returns Expired`() {
        val raw = """
            {"v":"1.0","host":"192.168.1.42","port":8443,"fps":"AA:BB","token":"tok","pin":"123456","pc":"LAB-PC","exp":"2026-12-07T09:59:59Z"}
        """.trimIndent()

        val result = parser.parseAndValidate(raw, now)
        assertTrue(result is QrParseResult.Expired)
        assertEquals("LAB-PC", (result as QrParseResult.Expired).pcName)
    }

    @Test
    fun `incompatible protocol version returns Invalid`() {
        val raw = """
            {"v":"2.0","host":"192.168.1.42","port":8443,"fps":"AA:BB","token":"tok","pin":"123456","pc":"LAB-PC","exp":"2026-12-07T10:03:00Z"}
        """.trimIndent()

        val result = parser.parseAndValidate(raw, now)
        assertTrue(result is QrParseResult.Invalid)
    }

    @Test
    fun `malformed JSON returns Invalid`() {
        val result = parser.parseAndValidate("{broken json", now)
        assertTrue(result is QrParseResult.Invalid)
    }
}
