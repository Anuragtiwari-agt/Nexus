package com.nexusremote

import com.nexusremote.network.api.NexusHostApi
import com.nexusremote.network.protocol.PairingRequestDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class MockWebServerIntegrationTest {

    private lateinit var server: MockWebServer
    private lateinit var api: NexusHostApi
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(NexusHostApi::class.java)
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun `discovery and pairing endpoints parse desktop JSON contracts accurately`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "status": "success",
                  "data": {
                    "agent_name": "NEXUS Remote",
                    "version": "1.0.0",
                    "protocol_version": "1.0",
                    "hostname": "DEV-WORKSTATION",
                    "os": "Windows 10 (Build 26300)",
                    "lan_ip": "192.168.1.50",
                    "port": 8443,
                    "tls_fingerprint_sha256": "AA:BB:CC",
                    "pairing_mode_active": true,
                    "active_sessions": 0
                  }
                }
                """.trimIndent(),
            ),
        )

        val discovery = api.getDiscoveryInfo()
        assertEquals("DEV-WORKSTATION", discovery.data.hostname)
        assertEquals("AA:BB:CC", discovery.data.tlsFingerprintSha256)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"status":"pending_approval","message":"Waiting","approval_id":"req-1234abcd"}""",
            ),
        )
        val pairReq = api.requestPairing(
            PairingRequestDto(
                token = "tok",
                pin = "123456",
                clientName = "Pixel 8",
                clientId = "client-sha",
                publicKeyPem = "PEM",
            ),
        )
        assertEquals("pending_approval", pairReq.status)
        assertEquals("req-1234abcd", pairReq.approvalId)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"status":"approved","message":"OK","approval_id":"req-1234abcd","data":{"device_secret":"secret-xyz","client_id":"client-sha"}}""",
            ),
        )
        val status = api.getPairingStatus("req-1234abcd")
        assertEquals("approved", status.status)
        assertNotNull(status.data)
        assertEquals("secret-xyz", status.data?.deviceSecret)

        // PIN-only pairing without raw token also parses cleanly
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"status":"pending_approval","message":"Waiting","approval_id":"req-pinonly1"}""",
            ),
        )
        val pinOnlyResp = api.requestPairing(
            PairingRequestDto(
                token = null,
                pin = "654321",
                clientName = "Pixel 9",
                clientId = "client-pin",
                publicKeyPem = "PEM",
            ),
        )
        assertEquals("pending_approval", pinOnlyResp.status)
        assertEquals("req-pinonly1", pinOnlyResp.approvalId)
    }
}
