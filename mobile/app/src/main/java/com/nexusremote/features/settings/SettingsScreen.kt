package com.nexusremote.features.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.BuildConfig
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFilterChip
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
import com.nexusremote.domain.models.AccentPreset
import com.nexusremote.domain.models.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
    onManageComputers: () -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val computers by viewModel.pairedComputers.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current
    var showClearDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Settings & Security",
            subtitle = "Liquid Glass OS Preferences",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Appearance
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.PRIMARY,
                accentGlow = tokens.purpleAccent,
            ) {
                SettingsGroupHeader("Appearance", Icons.Default.Palette, tokens.purpleAccent)
                Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        GlassFilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = mode.label,
                            accentColor = tokens.purpleAccent,
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingToggleRow("Android Dynamic Color", prefs.dynamicColor) { viewModel.setDynamicColor(it) }
                }
                if (!prefs.dynamicColor) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Accent Glow", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            GlassFilterChip(
                                selected = prefs.accentPreset == preset,
                                onClick = { viewModel.setAccentPreset(preset) },
                                label = preset.label,
                            )
                        }
                    }
                }
            }

            // 2. Connection
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.primaryAccent,
            ) {
                SettingsGroupHeader("Connection", Icons.Default.Wifi, tokens.primaryAccent)
                SettingToggleRow("Auto-Reconnect on LAN Drop", prefs.autoReconnect) { viewModel.setAutoReconnect(it) }
                Spacer(modifier = Modifier.height(6.dp))
                Text(viewModel.remoteInternetNotice, style = MaterialTheme.typography.bodyMedium, color = tokens.warning)
                if (computers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Default Workstation", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        computers.forEach { pc ->
                            GlassFilterChip(
                                selected = prefs.defaultComputerId == pc.id,
                                onClick = { viewModel.setDefaultComputer(pc.id) },
                                label = pc.displayName,
                            )
                        }
                    }
                }
            }

            // 3. Security
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.success,
            ) {
                SettingsGroupHeader("Security", Icons.Default.Security, tokens.success)
                SettingToggleRow(
                    label = if (viewModel.biometricSupported) "Biometric App Lock" else "Biometric Unlock (Unavailable)",
                    checked = prefs.biometricLockEnabled,
                    enabled = viewModel.biometricSupported,
                ) { viewModel.setBiometricLock(it) }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Session Timeout (${prefs.sessionTimeoutMinutes} min)", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15, 30, 60, 120).forEach { m ->
                        GlassFilterChip(
                            selected = prefs.sessionTimeoutMinutes == m,
                            onClick = { viewModel.setSessionTimeout(m) },
                            label = "${m}m",
                            accentColor = tokens.success,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlassButton(
                    onClick = onManageComputers,
                    variant = GlassButtonVariant.OUTLINE,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Paired Device Management")
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlassButton(
                    onClick = { showClearDialog = true },
                    variant = GlassButtonVariant.DESTRUCTIVE,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Clear Local Logs & Preferences")
                }
            }

            // 4. Remote Controls
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
            ) {
                SettingsGroupHeader("Remote Controls", Icons.Default.Gamepad, tokens.primaryAccent)
                Text(
                    "Mouse Sensitivity (${String.format("%.1fx", prefs.mouseSensitivity)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                )
                Slider(
                    value = prefs.mouseSensitivity,
                    onValueChange = { viewModel.setMouseSensitivity(it) },
                    valueRange = 0.4f..4.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.primaryAccent,
                        activeTrackColor = tokens.primaryAccent,
                        inactiveTrackColor = tokens.subtleGlass,
                    ),
                )
                SettingToggleRow("Haptic Touch Feedback", prefs.hapticFeedback) { viewModel.setHapticFeedback(it) }
            }

            // 5. Screen Quality
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.secondaryAccent,
            ) {
                SettingsGroupHeader("Screen Quality", Icons.Default.Cast, tokens.secondaryAccent)
                Text(
                    "Resolution & Quality (${prefs.screenMaxWidth}w @ ${prefs.screenQuality}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple("480p", 45, 854), Triple("720p", 70, 1280), Triple("1080p", 85, 1920)).forEach { (l, q, w) ->
                        GlassFilterChip(
                            selected = prefs.screenQuality == q,
                            onClick = { viewModel.setScreenQuality(q, w) },
                            label = l,
                            accentColor = tokens.secondaryAccent,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Target Frame Rate (${prefs.screenFrameRate} FPS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { fps ->
                        GlassFilterChip(
                            selected = prefs.screenFrameRate == fps,
                            onClick = { viewModel.setScreenFrameRate(fps) },
                            label = "$fps FPS",
                            accentColor = tokens.secondaryAccent,
                        )
                    }
                }
            }

            // 6. Notifications
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
            ) {
                SettingsGroupHeader("Notifications", Icons.Default.Notifications, tokens.warning)
                SettingToggleRow("Foreground Session Notification", prefs.keepForegroundSession) { viewModel.setKeepForeground(it) }
                SettingToggleRow("Session Status Alerts", prefs.notificationsEnabled) { viewModel.setNotifications(it) }
            }

            // 7. About
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SUBTLE,
                onClick = onOpenAbout,
            ) {
                SettingsGroupHeader("About NEXUS Remote", Icons.Default.Info, tokens.primaryAccent)
                Text("Version ${BuildConfig.VERSION_NAME} • Protocol v1.0", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Tap for architecture overview, security & compatibility details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(bottomClearance))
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
private fun SettingsGroupHeader(title: String, icon: ImageVector, accent: Color) {
    val tokens = GlassTheme.tokens
    Row(
        modifier = Modifier.padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(0.8.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = GlassTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) tokens.textPrimary else tokens.textMuted,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.textPrimary,
                checkedTrackColor = tokens.primaryAccent.copy(alpha = 0.72f),
                uncheckedThumbColor = tokens.textSecondary,
                uncheckedTrackColor = tokens.subtleGlass,
                uncheckedBorderColor = tokens.borderSubtle,
            ),
        )
    }
}
