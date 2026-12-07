package com.nexusremote.core.navigation

sealed class Screen(val route: String, val title: String) {
    data object Splash : Screen("splash", "NEXUS Remote")
    data object Onboarding : Screen("onboarding", "Welcome")
    data object DevicePairing : Screen("device_pairing", "Pair Computer")
    data object DeviceSelection : Screen("device_selection", "Select Computer")
    data object Dashboard : Screen("dashboard", "Dashboard")
    data object RemoteMouse : Screen("remote_mouse", "Mouse")
    data object Keyboard : Screen("keyboard", "Keyboard")
    data object ScreenMirroring : Screen("screen_mirroring", "Screen Mirror")
    data object FileManager : Screen("file_manager", "Files")
    data object ToolsHub : Screen("tools_hub", "Tools")
    data object SystemMonitor : Screen("system_monitor", "System Monitor")
    data object PowerManagement : Screen("power_management", "Power Control")
    data object AppManager : Screen("app_manager", "Applications")
    data object MediaController : Screen("media_controller", "Media Control")
    data object Clipboard : Screen("clipboard", "Clipboard")
    data object ConnectedDevices : Screen("connected_devices", "Paired PCs")
    data object ActivityHistory : Screen("activity_history", "Activity History")
    data object Permissions : Screen("permissions", "Permissions")
    data object Settings : Screen("settings", "Settings")
    data object About : Screen("about", "About")
}
