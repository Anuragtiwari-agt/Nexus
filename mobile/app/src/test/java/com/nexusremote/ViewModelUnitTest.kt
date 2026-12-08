package com.nexusremote

import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.domain.models.ApprovedApp
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.models.RunningApp
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import com.nexusremote.domain.usecases.QrPayloadParser
import com.nexusremote.features.keyboard.KeyboardViewModel
import com.nexusremote.features.pairing.PairingUiState
import com.nexusremote.features.pairing.PairingViewModel
import com.nexusremote.features.power_control.PowerControlViewModel
import com.nexusremote.features.power_control.PowerUiState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeSystemControlRepository : SystemControlRepository {
    var lockedCount = 0
    var confirmedShutdownToken: String? = null

    override suspend fun lockWorkstation(): Result<Unit> {
        lockedCount++
        return Result.success(Unit)
    }

    override suspend fun sleepWorkstation(): Result<Unit> = Result.success(Unit)

    override suspend fun requestPowerChallenge(operation: String): Result<String> =
        Result.success("challenge-tok-999")

    override suspend fun confirmPowerOperation(operation: String, challengeToken: String): Result<Unit> {
        confirmedShutdownToken = challengeToken
        return Result.success(Unit)
    }

    override suspend fun listRunningApps(): Result<List<RunningApp>> = Result.success(emptyList())
    override suspend fun listApprovedApps(): Result<List<ApprovedApp>> = Result.success(emptyList())
    override suspend fun launchApprovedApp(appId: String): Result<Unit> = Result.success(Unit)
    override suspend fun performWindowAction(hwnd: Long, action: String): Result<Unit> = Result.success(Unit)
    override suspend fun sendMediaAction(action: String, steps: Int): Result<Unit> = Result.success(Unit)
    override suspend fun getClipboardText(): Result<String> = Result.success("hello")
    override suspend fun setClipboardText(text: String): Result<Unit> = Result.success(Unit)
}

private class FakePairingRepository : PairingRepository {
    var probedCount = 0
    var submittedToken: String? = "UNSET"
    var submittedPin: String = ""

    override fun discoverLanHosts(): Flow<List<DiscoveredHost>> = flowOf(emptyList())
    override fun setPrefillHost(host: DiscoveredHost?) = Unit
    override fun consumePrefillHost(): DiscoveredHost? = null

    override suspend fun probeHost(host: String, port: Int): Result<DiscoveredHost> {
        probedCount++
        return Result.success(
            DiscoveredHost(
                hostname = "DESK-WIN",
                hostIp = host,
                port = port,
                tlsFingerprintSha256 = "AA:BB:CC",
                protocolVersion = "1.0",
                agentVersion = "1.1.0-beta.1",
                osVersion = "Windows 11",
            ),
        )
    }

    override suspend fun submitPairingRequest(
        host: String,
        port: Int,
        fingerprintSha256: String,
        token: String?,
        pin: String,
    ): Result<String> {
        submittedToken = token
        submittedPin = pin
        return Result.success("req-pin-01")
    }

    override suspend fun pollPairingApproval(
        host: String,
        port: Int,
        fingerprintSha256: String,
        approvalId: String,
        fallbackHostname: String,
        osVersion: String,
    ): Result<PairedComputer?> = Result.success(
        PairedComputer(
            id = "pc-id-1",
            displayName = fallbackHostname,
            hostname = fallbackHostname,
            osVersion = osVersion,
            host = host,
            port = port,
            tlsFingerprintSha256 = fingerprintSha256,
            permissions = listOf("system", "input"),
            connectionType = ConnectionType.LOCAL_LAN,
            lastConnectedAt = 1L,
            createdAt = 1L,
        ),
    )

    override fun observePairedComputers(): Flow<List<PairedComputer>> = flowOf(emptyList())
    override suspend fun getPairedComputers(): List<PairedComputer> = emptyList()
    override suspend fun updateComputerEndpoint(id: String, host: String, port: Int) = Unit
    override suspend fun renameComputer(id: String, newName: String) = Unit
    override suspend fun forgetComputer(id: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `keyboard keyNameToVk maps function, navigation, and alphanumeric keys accurately`() {
        assertEquals(0x0D, KeyboardViewModel.keyNameToVk("enter"))
        assertEquals(0x1B, KeyboardViewModel.keyNameToVk("Esc"))
        assertEquals(0x74, KeyboardViewModel.keyNameToVk("F5"))
        assertEquals(0x43, KeyboardViewModel.keyNameToVk("c"))
        assertEquals(0x25, KeyboardViewModel.keyNameToVk("left"))
    }

    @Test
    fun `format utils formats uptime and byte sizes cleanly`() {
        assertEquals("1d 1h 1m", FormatUtils.formatUptime(90065L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("2.0 MB", FormatUtils.formatBytes(2L * 1024L * 1024L))
    }

    @Test
    fun `power view model executes lock and 2-step challenge shutdown`() = runTest(testDispatcher) {
        val sysRepo = FakeSystemControlRepository()
        val sessRepo = mockk<RemoteSessionRepository>()
        val connectedState = ConnectionState.Connected(
            computerId = "pc1",
            computerName = "TITAN-PC",
            host = "192.168.1.20",
            port = 8443,
            sessionId = "s1",
            connectionType = ConnectionType.LOCAL_LAN,
            grantedPermissions = setOf("power"),
            lastCommunicationIso = "now",
        )
        every { sessRepo.connectionState } returns MutableStateFlow(connectedState)

        val vm = PowerControlViewModel(sysRepo, sessRepo)
        vm.lockWorkstation()
        advanceUntilIdle()
        assertEquals(1, sysRepo.lockedCount)
        assertTrue(vm.uiState.value is PowerUiState.ResultMessage)
        assertFalse((vm.uiState.value as PowerUiState.ResultMessage).isError)

        vm.confirmChallenge("shutdown", "challenge-tok-999")
        advanceUntilIdle()
        assertEquals("challenge-tok-999", sysRepo.confirmedShutdownToken)
        val res = vm.uiState.value as PowerUiState.ResultMessage
        assertFalse(res.isError)
    }

    @Test
    fun `pairing view model auto-probes host and submits pin-only pairing cleanly`() = runTest(testDispatcher) {
        val pairRepo = FakePairingRepository()
        val sessRepo = mockk<RemoteSessionRepository>(relaxed = true)
        val qrParser = mockk<QrPayloadParser>(relaxed = true)

        val vm = PairingViewModel(pairRepo, sessRepo, qrParser)
        vm.submitManualPairing(host = "192.168.1.40", port = 8443, pin = "482910")
        advanceTimeBy(1600L)
        advanceUntilIdle()

        assertEquals(1, pairRepo.probedCount)
        assertEquals(null, pairRepo.submittedToken)
        assertEquals("482910", pairRepo.submittedPin)
        assertTrue(vm.uiState.value is PairingUiState.Success)
        assertEquals("DESK-WIN", (vm.uiState.value as PairingUiState.Success).computer.displayName)
    }
}
