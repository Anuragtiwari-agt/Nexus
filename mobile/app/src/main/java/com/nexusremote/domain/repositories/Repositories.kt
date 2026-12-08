package com.nexusremote.domain.repositories

import android.net.Uri
import com.nexusremote.domain.models.ActivityLogEntry
import com.nexusremote.domain.models.ApprovedApp
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.FileRoot
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.models.RemoteFileEntry
import com.nexusremote.domain.models.RemoteFileMetadata
import com.nexusremote.domain.models.RunningApp
import com.nexusremote.domain.models.ScreenFrame
import com.nexusremote.domain.models.TelemetryMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.OutputStream

interface PairingRepository {
    fun discoverLanHosts(): Flow<List<DiscoveredHost>>
    fun setPrefillHost(host: DiscoveredHost?)
    fun consumePrefillHost(): DiscoveredHost?
    suspend fun probeHost(host: String, port: Int): Result<DiscoveredHost>
    suspend fun submitPairingRequest(
        host: String,
        port: Int,
        fingerprintSha256: String,
        token: String? = null,
        pin: String,
    ): Result<String>
    suspend fun pollPairingApproval(
        host: String,
        port: Int,
        fingerprintSha256: String,
        approvalId: String,
        fallbackHostname: String,
        osVersion: String,
    ): Result<PairedComputer?>
    fun observePairedComputers(): Flow<List<PairedComputer>>
    suspend fun getPairedComputers(): List<PairedComputer>
    suspend fun updateComputerEndpoint(id: String, host: String, port: Int)
    suspend fun renameComputer(id: String, newName: String)
    suspend fun forgetComputer(id: String)
}

interface RemoteSessionRepository {
    val connectionState: StateFlow<ConnectionState>
    val telemetryEvents: SharedFlow<TelemetryMetrics>
    suspend fun connectToComputer(computerId: String): Result<Unit>
    fun disconnect()
    fun hasPermission(scope: String): Boolean
    suspend fun fetchMetricsSnapshot(): Result<TelemetryMetrics>
    fun observeActivityLogs(): Flow<List<ActivityLogEntry>>
    suspend fun logActivity(category: String, action: String, status: String, details: String = "")
    suspend fun clearActivityLogs()
}

interface InputAndScreenRepository {
    fun sendRelativeMouseMove(dx: Int, dy: Int): Boolean
    fun sendAbsoluteMouseMove(x: Int, y: Int): Boolean
    suspend fun sendMouseClick(button: String = "left", doubleClick: Boolean = false): Result<Unit>
    fun sendMousePress(button: String = "left"): Boolean
    fun sendMouseRelease(button: String = "left"): Boolean
    fun sendMouseScroll(deltaX: Int, deltaY: Int): Boolean
    suspend fun sendKeyPress(vkCode: Int? = null, keyName: String? = null, modifiers: List<String> = emptyList()): Result<Unit>
    suspend fun sendTypeText(text: String): Result<Unit>
    suspend fun captureScreenFrame(quality: Int, maxWidth: Int, maxHeight: Int): Result<ScreenFrame>
}

interface FileRepository {
    suspend fun listRoots(): Result<List<FileRoot>>
    suspend fun listDirectory(path: String): Result<Pair<Boolean, List<RemoteFileEntry>>>
    suspend fun getMetadata(path: String): Result<RemoteFileMetadata>
    suspend fun createFolder(parentPath: String, folderName: String): Result<String>
    suspend fun renameItem(path: String, newName: String): Result<String>
    suspend fun deleteItem(path: String): Result<Unit>
    suspend fun downloadFile(
        remotePath: String,
        outputStream: OutputStream,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): Result<String>
    suspend fun uploadFile(
        targetDir: String,
        fileUri: Uri,
        displayName: String,
        onProgress: (bytesSent: Long, totalBytes: Long) -> Unit,
    ): Result<String>
    fun cancelActiveTransfer()
}

interface SystemControlRepository {
    suspend fun lockWorkstation(): Result<Unit>
    suspend fun sleepWorkstation(): Result<Unit>
    suspend fun requestPowerChallenge(operation: String): Result<String>
    suspend fun confirmPowerOperation(operation: String, challengeToken: String): Result<Unit>

    suspend fun listRunningApps(): Result<List<RunningApp>>
    suspend fun listApprovedApps(): Result<List<ApprovedApp>>
    suspend fun launchApprovedApp(appId: String): Result<Unit>
    suspend fun performWindowAction(hwnd: Long, action: String): Result<Unit>

    suspend fun sendMediaAction(action: String, steps: Int = 1): Result<Unit>
    suspend fun getClipboardText(): Result<String>
    suspend fun setClipboardText(text: String): Result<Unit>
}
