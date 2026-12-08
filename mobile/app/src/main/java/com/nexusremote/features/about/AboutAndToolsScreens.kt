package com.nexusremote.features.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexusremote.BuildConfig
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.NexusTheme

@Composable
fun ToolsHubScreen(
    onNavigate: (String) -> Unit,
) {
    val tools = listOf(
        Triple("Keyboard", Screen.Keyboard.route, Icons.Default.Keyboard),
        Triple("Screen Mirror", Screen.ScreenMirroring.route, Icons.Default.Cast),
        Triple("System Monitor", Screen.SystemMonitor.route, Icons.Default.MonitorHeart),
        Triple("Power Control", Screen.PowerManagement.route, Icons.Default.PowerSettingsNew),
        Triple("Applications", Screen.AppManager.route, Icons.Default.Apps),
        Triple("Media Control", Screen.MediaController.route, Icons.Default.MusicNote),
        Triple("Clipboard", Screen.Clipboard.route, Icons.Default.ContentPaste),
        Triple("Connected PCs", Screen.ConnectedDevices.route, Icons.Default.Computer),
        Triple("Permissions", Screen.Permissions.route, Icons.Default.Security),
        Triple("Activity History", Screen.ActivityHistory.route, Icons.Default.History),
        Triple("Settings", Screen.Settings.route, Icons.Default.Settings),
        Triple("About", Screen.About.route, Icons.Default.Info),
    )

    Scaffold(
        topBar = { NexusTopBar(title = "Control & System Tools") },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            tools.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (label, route, icon) ->
                        ToolTile(label = label, icon = icon, modifier = Modifier.weight(1f)) {
                            onNavigate(route)
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ToolTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    NexusCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = { NexusTopBar(title = "About NEXUS Remote", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("NEXUS Remote — Android Client", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyLarge)
                Text("Protocol Version: ${ProtocolConstants.PROTOCOL_VERSION}", style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
                Text("Architecture: Clean Architecture + MVVM (Jetpack Compose)", style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("DESKTOP COMPATIBILITY & ROADMAP", style = MaterialTheme.typography.labelMedium, color = NexusTheme.colors.secondaryText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Compatible with NEXUS Remote Windows Host Agent v1.0.0 / v1.1.0-beta.1+ over TLS 1.3/1.2 REST & WebSocket (/ws/v1/control).\n\n" +
                        "Active Features: Local Wi-Fi mDNS discovery, 1-tap LAN PIN & QR pairing, automatic DHCP IP re-discovery, hardware telemetry, mouse/keyboard, adaptive JPEG screen stream, sandboxed files, apps, media, clipboard, and 2-step power control.\n\n" +
                        "Phase B Pending Desktop Support: WebRTC video signaling & STUN/TURN cloud internet relay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexusTheme.colors.secondaryText,
                )
            }
        }
    }
}
