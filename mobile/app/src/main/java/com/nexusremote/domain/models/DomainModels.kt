package com.nexusremote.domain.models

enum class ConnectionType(val label: String) {
    LOCAL_LAN("Local Wi-Fi (LAN)"),
    REMOTE_DIRECT("Remote Direct (Phase B)"),
    REMOTE_RELAYED("Remote Relay (Phase B)"),
    DISCONNECTED("Disconnected"),
}

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data class Connecting(val host: String) : ConnectionState()
    data class Reconnecting(val attempt: Int, val host: String) : ConnectionState()
    data class Connected(
        val computerId: String,
        val computerName: String,
        val host: String,
        val port: Int,
        val sessionId: String,
        val connectionType: ConnectionType,
        val grantedPermissions: Set<String>,
        val lastCommunicationIso: String,
    ) : ConnectionState()
    data class Error(val message: String, val isAuthError: Boolean = false) : ConnectionState()
}

data class PairedComputer(
    val id: String,
    val displayName: String,
    val hostname: String,
    val osVersion: String,
    val host: String,
    val port: Int,
    val tlsFingerprintSha256: String,
    val permissions: List<String>,
    val connectionType: ConnectionType,
    val lastConnectedAt: Long?,
    val createdAt: Long,
)

data class DiscoveredHost(
    val hostname: String,
    val hostIp: String,
    val port: Int,
    val tlsFingerprintSha256: String,
    val protocolVersion: String,
    val agentVersion: String,
    val osVersion: String? = null,
    val pairingActive: Boolean = true,
)

data class TelemetryMetrics(
    val cpuPercent: Float = 0f,
    val cpuCount: Int = 1,
    val ramTotalGb: Double = 0.0,
    val ramUsedGb: Double = 0.0,
    val ramPercent: Float = 0f,
    val diskTotalGb: Double = 0.0,
    val diskUsedGb: Double = 0.0,
    val diskPercent: Float = 0f,
    val netSentKbps: Double = 0.0,
    val netRecvKbps: Double = 0.0,
    val batteryPercent: Float? = null,
    val batteryCharging: Boolean? = null,
    val uptimeSeconds: Long = 0L,
    val computerName: String = "",
    val osVersion: String = "",
    val timestamp: String = "",
)

data class FileRoot(
    val id: Int,
    val alias: String,
    val path: String,
    val isReadOnly: Boolean,
)

data class RemoteFileEntry(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val sizeBytes: Long,
    val modifiedAt: String,
)

data class RemoteFileMetadata(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val sizeBytes: Long,
    val createdAt: String,
    val modifiedAt: String,
    val extension: String,
    val sha256: String?,
)

data class RunningApp(
    val hwnd: Long,
    val title: String,
    val processName: String,
    val pid: Int,
    val memoryMb: Double,
)

data class ApprovedApp(
    val id: String,
    val name: String,
    val description: String,
)

data class ScreenFrame(
    val width: Int,
    val height: Int,
    val originalWidth: Int,
    val originalHeight: Int,
    val quality: Int,
    val sizeBytes: Int,
    val jpegBytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ScreenFrame) return false
        return width == other.width && height == other.height && sizeBytes == other.sizeBytes && jpegBytes.contentEquals(other.jpegBytes)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + sizeBytes
        result = 31 * result + jpegBytes.contentHashCode()
        return result
    }
}

data class ActivityLogEntry(
    val id: Long = 0,
    val computerId: String,
    val computerName: String,
    val category: String,
    val action: String,
    val status: String,
    val connectionType: String,
    val details: String,
    val timestampMs: Long,
)

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class AccentPreset(val label: String) {
    SKY("Electric Cyan"),
    MINT("Cyber Mint"),
    VIOLET("Iris Violet"),
}

data class UserPreferences(
    val darkTheme: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.SKY,
    val onboardingCompleted: Boolean = false,
    val autoReconnect: Boolean = true,
    val defaultComputerId: String? = null,
    val mouseSensitivity: Float = 1.5f,
    val hapticFeedback: Boolean = true,
    val screenQuality: Int = 70,
    val screenMaxWidth: Int = 1280,
    val screenFrameRate: Int = 10,
    val notificationsEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val sessionTimeoutMinutes: Int = 30,
    val keepForegroundSession: Boolean = true,
)
