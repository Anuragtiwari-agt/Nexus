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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexusremote.BuildConfig
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.GlassTheme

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

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Control & System Tools",
            subtitle = "All Remote Workstation Modules",
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp)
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
    val tokens = GlassTheme.tokens
    GlassCard(
        modifier = modifier,
        tier = GlassTier.SECONDARY,
        accentGlow = tokens.primaryAccent,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = tokens.primaryAccent)
            Text(label, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    val tokens = GlassTheme.tokens
    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "About NEXUS Remote",
            subtitle = "Architecture & Security",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.PRIMARY,
                accentGlow = tokens.primaryAccent,
            ) {
                Text("NEXUS Remote — Android Client", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                Text("Protocol Version: ${ProtocolConstants.PROTOCOL_VERSION}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Text("Design System: Liquid Glass (Compose + Material 3)", style = MaterialTheme.typography.bodyMedium, color = tokens.primaryAccent)
                Text("Architecture: Clean Architecture + MVVM (Jetpack Compose)", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
            ) {
                Text("DESKTOP COMPATIBILITY & ROADMAP", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Compatible with NEXUS Remote Windows Desktop Agent v1.0.0 / v1.1.0+ over TLS 1.3/1.2 REST & WebSocket (/ws/v1/control).\n\n" +
                        "Active Features: Local Wi-Fi mDNS discovery, 1-tap LAN PIN & QR pairing, automatic DHCP IP re-discovery, hardware telemetry, mouse/keyboard, adaptive JPEG screen stream, sandboxed files, apps, media, clipboard, and 2-step power control.\n\n" +
                        "Phase B Pending Desktop Support: WebRTC video signaling & STUN/TURN cloud internet relay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }
        }
    }
}
