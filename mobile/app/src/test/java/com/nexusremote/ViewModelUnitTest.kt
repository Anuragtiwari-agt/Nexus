package com.nexusremote

import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.domain.models.ApprovedApp
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.domain.models.RunningApp
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import com.nexusremote.features.keyboard.KeyboardViewModel
import com.nexusremote.features.power_control.PowerControlViewModel
import com.nexusremote.features.power_control.PowerUiState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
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
}
