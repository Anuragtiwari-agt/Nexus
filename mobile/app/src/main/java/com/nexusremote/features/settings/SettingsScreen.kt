package com.nexusremote.features.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.BuildConfig
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.domain.models.AccentPreset
import com.nexusremote.domain.models.ThemeMode

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
    onManageComputers: () -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val computers by viewModel.pairedComputers.collectAsStateWithLifecycle()
    val colors = NexusTheme.colors
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { NexusTopBar(title = "Settings & Security", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Connection
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupHeader("Connection", Icons.Default.Wifi)
                SettingToggleRow("Auto-Reconnect on LAN Drop", prefs.autoReconnect) { viewModel.setAutoReconnect(it) }
                SettingToggleRow("Foreground Session Notification", prefs.keepForegroundSession) { viewModel.setKeepForeground(it) }
                SettingToggleRow("Session Alerts", prefs.notificationsEnabled) { viewModel.setNotifications(it) }
                Spacer(modifier = Modifier.height(6.dp))
                Text(viewModel.remoteInternetNotice, style = MaterialTheme.typography.bodyMedium, color = colors.warning)
                if (computers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Default Workstation", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        computers.forEach { pc ->
                            FilterChip(
                                selected = prefs.defaultComputerId == pc.id,
                                onClick = { viewModel.setDefaultComputer(pc.id) },
                                label = { Text(pc.displayName) },
                            )
                        }
                    }
                }
            }

            // Appearance
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupHeader("Appearance", Icons.Default.Palette)
                Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingToggleRow("Android Dynamic Color", prefs.dynamicColor) { viewModel.setDynamicColor(it) }
                }
                if (!prefs.dynamicColor) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.accentPreset == preset,
                                onClick = { viewModel.setAccentPreset(preset) },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                }
            }

            // Remote Controls
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupHeader("Remote Controls", Icons.Default.Gamepad)
                Text("Mouse Sensitivity (${String.format("%.1fx", prefs.mouseSensitivity)})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.mouseSensitivity,
                    onValueChange = { viewModel.setMouseSensitivity(it) },
                    valueRange = 0.4f..4.0f,
                )
                SettingToggleRow("Haptic Touch Feedback", prefs.hapticFeedback) { viewModel.setHapticFeedback(it) }
            }

            // Screen Mirroring
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupHeader("Screen Mirroring", Icons.Default.Cast)
                Text("Resolution & Quality (${prefs.screenMaxWidth}w @ ${prefs.screenQuality}%)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple("480p", 45, 854), Triple("720p", 70, 1280), Triple("1080p", 85, 1920)).forEach { (l, q, w) ->
                        FilterChip(selected = prefs.screenQuality == q, onClick = { viewModel.setScreenQuality(q, w) }, label = { Text(l) })
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Target Frame Rate (${prefs.screenFrameRate} FPS)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { fps ->
                        FilterChip(selected = prefs.screenFrameRate == fps, onClick = { viewModel.setScreenFrameRate(fps) }, label = { Text("${fps} FPS") })
                    }
                }
            }

            // Security
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupHeader("Security", Icons.Default.Security)
                SettingToggleRow(
                    label = if (viewModel.biometricSupported) "Biometric App Lock" else "Biometric Unlock (Unavailable)",
                    checked = prefs.biometricLockEnabled,
                    enabled = viewModel.biometricSupported,
                ) { viewModel.setBiometricLock(it) }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Session Timeout (${prefs.sessionTimeoutMinutes} min)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 120).forEach { m ->
                        FilterChip(selected = prefs.sessionTimeoutMinutes == m, onClick = { viewModel.setSessionTimeout(m) }, label = { Text("${m}m") })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onManageComputers,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Paired Device Management")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showClearDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Clear Local Logs & Preferences")
                }
            }

            // About
            NexusCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenAbout) {
                SettingsGroupHeader("About NEXUS Remote", Icons.Default.Info)
                Text("Version ${BuildConfig.VERSION_NAME} • Protocol v1.0", style = MaterialTheme.typography.bodyMedium)
                Text("Tap for documentation summary, architecture & Phase B status", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showClearDialog) {
        PowerConfirmationDialog(
            title = "Clear Local Cache?",
            message = "Clears local activity logs and resets UI preferences. Paired PC credentials remain protected in Android Keystore.",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                viewModel.clearLocalCache()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = NexusTheme.colors.primaryAccent)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
