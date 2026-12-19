package com.nexusremote.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassControlTile
import com.nexusremote.core.components.GlassDeviceCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassMetricCard
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.ShimmerBox
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
import com.nexusremote.domain.models.ConnectionState
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigate: (String) -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val metrics by viewModel.telemetry.collectAsStateWithLifecycle()
    val hasSample by viewModel.hasTelemetrySample.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val metricsError by viewModel.metricsError.collectAsStateWithLifecycle()
    val recentLogs by viewModel.recentLogs.collectAsStateWithLifecycle()
    val pairedCount by viewModel.pairedCount.collectAsStateWithLifecycle()

    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current
    var activityExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating Liquid Glass Header
        GlassFloatingToolbar(
            title = "NEXUS Remote",
            subtitle = "Ready to Connect",
            showNexusBrand = true,
            connectionState = connState,
            actions = {
                GlassStatusIndicator(state = connState)
                Spacer(modifier = Modifier.width(6.dp))
                GlassIconCapsule(
                    icon = Icons.Default.History,
                    contentDescription = "Connection History",
                    onClick = { onNavigate(Screen.ActivityHistory.route) },
                )
                Spacer(modifier = Modifier.width(6.dp))
                GlassIconCapsule(
                    icon = Icons.Default.Security,
                    contentDescription = "Security & Permissions",
                    onClick = { onNavigate(Screen.Permissions.route) },
                )
            },
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refreshNow() },
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (connState is ConnectionState.Error) {
                        ErrorState(
                            message = (connState as ConnectionState.Error).message,
                            onRetry = { viewModel.reconnectLastOrDefault() },
                        )
                    }
                    metricsError?.let {
                        ErrorState(message = it, onRetry = { viewModel.refreshNow() })
                    }

                    if (connState is ConnectionState.Disconnected) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.PRIMARY,
                            accentGlow = tokens.primaryAccent,
                        ) {
                            EmptyState(
                                title = "No Workstation Connected",
                                subtitle = "Select one of your $pairedCount paired PCs or scan a new QR code to start remote control.",
                                icon = Icons.Default.Computer,
                                actionLabel = if (pairedCount > 0) "Select Computer" else "Pair Windows PC",
                                onAction = {
                                    onNavigate(if (pairedCount > 0) Screen.ConnectedDevices.route else Screen.DevicePairing.route)
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(bottomClearance))
                        return@Column
                    }

                    val connected = connState as? ConnectionState.Connected

                    // Connected Computer Card
                    GlassDeviceCard(
                        computerName = metrics.computerName.ifBlank { connected?.computerName ?: "Connecting..." },
                        osVersion = metrics.osVersion.ifBlank { "Windows Host Agent" },
                        hostIp = connected?.host ?: "--",
                        port = connected?.port ?: 8443,
                        connectionLabel = connected?.connectionType?.label ?: "Establishing TLS",
                        uptimeSeconds = metrics.uptimeSeconds,
                        batteryPercent = metrics.batteryPercent,
                        batteryCharging = metrics.batteryCharging,
                        isConnected = connected != null,
                        onActionClick = {
                            if (connected != null) viewModel.disconnect() else viewModel.reconnectLastOrDefault()
                        },
                    )

                    // 4 Floating Quick Control Tiles
                    Text(
                        text = "Quick Controls",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassControlTile(
                            label = "Touchpad",
                            icon = Icons.Default.Mouse,
                            accentColor = tokens.primaryAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.RemoteMouse.route) }
                        GlassControlTile(
                            label = "Keyboard",
                            icon = Icons.Default.Keyboard,
                            accentColor = tokens.purpleAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.Keyboard.route) }
                        GlassControlTile(
                            label = "Mirror",
                            icon = Icons.Default.Cast,
                            accentColor = tokens.secondaryAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.ScreenMirroring.route) }
                        GlassControlTile(
                            label = "Power",
                            icon = Icons.Default.PowerSettingsNew,
                            accentColor = tokens.error,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.PowerManagement.route) }
                    }

                    // Hardware Telemetry Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hardware Telemetry", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        TextButton(onClick = { onNavigate(Screen.SystemMonitor.route) }) {
                            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Full Analytics", color = tokens.primaryAccent)
                        }
                    }

                    if (!hasSample && connected != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerBox(modifier = Modifier.weight(1f).height(142.dp))
                            ShimmerBox(modifier = Modifier.weight(1f).height(142.dp))
                        }
                    } else {
                        val throughputKbps = metrics.netSentKbps + metrics.netRecvKbps
                        val netNormalized = (throughputKbps / 10240.0).toFloat().coerceIn(0.05f, 1f)

                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GlassMetricCard(
                                    title = "CPU",
                                    valueText = "${metrics.cpuPercent.toInt()}%",
                                    subtitle = "${metrics.cpuCount} active cores",
                                    progress = metrics.cpuPercent / 100f,
                                    accentColor = tokens.primaryAccent,
                                    icon = Icons.Default.Speed,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    title = "RAM",
                                    valueText = "${metrics.ramPercent.toInt()}%",
                                    subtitle = "${metrics.ramUsedGb} / ${metrics.ramTotalGb} GB",
                                    progress = metrics.ramPercent / 100f,
                                    accentColor = tokens.success,
                                    icon = Icons.Default.Memory,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    title = "STORAGE (C:)",
                                    valueText = "${metrics.diskPercent.toInt()}%",
                                    subtitle = "${metrics.diskUsedGb} / ${metrics.diskTotalGb} GB",
                                    progress = metrics.diskPercent / 100f,
                                    accentColor = tokens.warning,
                                    icon = Icons.Default.Storage,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    title = "NETWORK",
                                    valueText = "${throughputKbps.toInt()} KB/s",
                                    subtitle = "↑${metrics.netSentKbps} ↓${metrics.netRecvKbps} KB/s",
                                    progress = netNormalized,
                                    accentColor = tokens.primaryAccent,
                                    icon = Icons.Default.Wifi,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GlassMetricCard(
                                    title = "CPU",
                                    valueText = "${metrics.cpuPercent.toInt()}%",
                                    subtitle = "${metrics.cpuCount} active cores",
                                    progress = metrics.cpuPercent / 100f,
                                    accentColor = tokens.primaryAccent,
                                    icon = Icons.Default.Speed,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    title = "RAM",
                                    valueText = "${metrics.ramPercent.toInt()}%",
                                    subtitle = "${metrics.ramUsedGb} / ${metrics.ramTotalGb} GB",
                                    progress = metrics.ramPercent / 100f,
                                    accentColor = tokens.success,
                                    icon = Icons.Default.Memory,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GlassMetricCard(
                                    title = "STORAGE (C:)",
                                    valueText = "${metrics.diskPercent.toInt()}%",
                                    subtitle = "${metrics.diskUsedGb} / ${metrics.diskTotalGb} GB",
                                    progress = metrics.diskPercent / 100f,
                                    accentColor = tokens.warning,
                                    icon = Icons.Default.Storage,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    title = "NETWORK",
                                    valueText = "${throughputKbps.toInt()} KB/s",
                                    subtitle = "↑${metrics.netSentKbps} ↓${metrics.netRecvKbps} KB/s",
                                    progress = netNormalized,
                                    accentColor = tokens.primaryAccent,
                                    icon = Icons.Default.Wifi,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Desktop Media Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassTier.SECONDARY,
                        accentGlow = tokens.purpleAccent,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Desktop Media Player", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(
                                    connected?.let { "${it.computerName} • System Audio & Playback" }
                                        ?: "Windows system audio & playback",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                )
                            }
                            TextButton(onClick = { onNavigate(Screen.MediaController.route) }) {
                                Text("Expand", color = tokens.primaryAccent)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassIconCapsule(
                                icon = Icons.Default.SkipPrevious,
                                contentDescription = "Previous Track",
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_PREV_TRACK) },
                            )
                            GlassButton(
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_PLAY_PAUSE) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(12.dp),
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Play / Pause",
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            GlassIconCapsule(
                                icon = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_NEXT_TRACK) },
                            )
                            GlassIconCapsule(
                                icon = Icons.AutoMirrored.Filled.VolumeDown,
                                contentDescription = "Volume Down",
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_DOWN, 2) },
                            )
                            GlassIconCapsule(
                                icon = Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Mute",
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_MUTE) },
                            )
                            GlassIconCapsule(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Volume Up",
                                onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_UP, 2) },
                            )
                        }
                    }

                    // Quick Utilities Row (Apps, Clipboard)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassButton(
                            onClick = { onNavigate(Screen.AppManager.route) },
                            variant = GlassButtonVariant.OUTLINE,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(18.dp), tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apps")
                        }
                        GlassButton(
                            onClick = { onNavigate(Screen.Clipboard.route) },
                            variant = GlassButtonVariant.OUTLINE,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp), tint = tokens.secondaryAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clipboard")
                        }
                    }

                    // Collapsible Activity & Session Overview
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassTier.SUBTLE,
                        onClick = { activityExpanded = !activityExpanded },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Activity & Session Overview", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(
                                    "$pairedCount paired PCs • ${recentLogs.size} recent commands",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                )
                            }
                            Icon(
                                imageVector = if (activityExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (activityExpanded) "Collapse" else "Expand",
                                tint = tokens.textSecondary,
                            )
                        }
                        AnimatedVisibility(
                            visible = activityExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (recentLogs.isEmpty()) {
                                    Text(
                                        "No commands executed in this session yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textMuted,
                                    )
                                } else {
                                    recentLogs.forEach { entry ->
                                        val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.timestampMs))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "${entry.category} • ${entry.action}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.textPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                "${entry.status} • $timeStr",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.status == "SUCCESS") tokens.success else tokens.textSecondary,
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onNavigate(Screen.ActivityHistory.route) }) {
                                        Text("View Full Activity History", color = tokens.primaryAccent)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(bottomClearance))
                }
            }
        }
    }
}
