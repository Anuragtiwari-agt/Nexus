package com.nexusremote.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.DeviceStatusCard
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.MetricCard
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.QuickControlTile
import com.nexusremote.core.components.ShimmerBox
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.NexusTheme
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

    val colors = NexusTheme.colors
    var activityExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // A. Top Application Header
        DashboardTopHeader(
            connState = connState,
            onOpenHistory = { onNavigate(Screen.ActivityHistory.route) },
            onOpenSecurity = { onNavigate(Screen.Permissions.route) },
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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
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
                        NexusCard(modifier = Modifier.fillMaxWidth()) {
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
                        return@Column
                    }

                    val connected = connState as? ConnectionState.Connected

                    // B. Prominent Connected Computer Card
                    DeviceStatusCard(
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

                    // C. Quick Controls (4 prominent semantic tiles)
                    Text(
                        text = "Quick Controls",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickControlTile(
                            label = "Touchpad",
                            icon = Icons.Default.Mouse,
                            accentColor = colors.primaryAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.RemoteMouse.route) }
                        QuickControlTile(
                            label = "Keyboard",
                            icon = Icons.Default.Keyboard,
                            accentColor = colors.tertiaryAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.Keyboard.route) }
                        QuickControlTile(
                            label = "Mirror",
                            icon = Icons.Default.Cast,
                            accentColor = colors.secondaryAccent,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.ScreenMirroring.route) }
                        QuickControlTile(
                            label = "Power",
                            icon = Icons.Default.PowerSettingsNew,
                            accentColor = colors.danger,
                            modifier = Modifier.weight(1f),
                        ) { onNavigate(Screen.PowerManagement.route) }
                    }

                    // D. Hardware Telemetry + Full Analytics Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hardware Telemetry", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(Screen.SystemMonitor.route) }) {
                            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Full Analytics")
                        }
                    }

                    if (!hasSample && connected != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerBox(modifier = Modifier.weight(1f).height(140.dp))
                            ShimmerBox(modifier = Modifier.weight(1f).height(140.dp))
                        }
                    } else {
                        val throughputKbps = metrics.netSentKbps + metrics.netRecvKbps
                        val netNormalized = (throughputKbps / 10240.0).toFloat().coerceIn(0.05f, 1f)

                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard(
                                    title = "CPU USAGE",
                                    valueText = "${metrics.cpuPercent.toInt()}%",
                                    subtitle = "${metrics.cpuCount} logical cores",
                                    progress = metrics.cpuPercent / 100f,
                                    accentColor = colors.primaryAccent,
                                    icon = Icons.Default.Speed,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCard(
                                    title = "MEMORY",
                                    valueText = "${metrics.ramPercent.toInt()}%",
                                    subtitle = "${metrics.ramUsedGb} / ${metrics.ramTotalGb} GB",
                                    progress = metrics.ramPercent / 100f,
                                    accentColor = colors.tertiaryAccent,
                                    icon = Icons.Default.Memory,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCard(
                                    title = "DRIVE C:",
                                    valueText = "${metrics.diskPercent.toInt()}%",
                                    subtitle = "${metrics.diskUsedGb} / ${metrics.diskTotalGb} GB",
                                    progress = metrics.diskPercent / 100f,
                                    accentColor = colors.warning,
                                    icon = Icons.Default.Storage,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCard(
                                    title = "NETWORK",
                                    valueText = "${throughputKbps.toInt()} KB/s",
                                    subtitle = "↑${metrics.netSentKbps} ↓${metrics.netRecvKbps}",
                                    progress = netNormalized,
                                    accentColor = colors.secondaryAccent,
                                    icon = Icons.Default.Wifi,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard(
                                    title = "CPU USAGE",
                                    valueText = "${metrics.cpuPercent.toInt()}%",
                                    subtitle = "${metrics.cpuCount} active cores",
                                    progress = metrics.cpuPercent / 100f,
                                    accentColor = colors.primaryAccent,
                                    icon = Icons.Default.Speed,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCard(
                                    title = "MEMORY",
                                    valueText = "${metrics.ramPercent.toInt()}%",
                                    subtitle = "${metrics.ramUsedGb} / ${metrics.ramTotalGb} GB",
                                    progress = metrics.ramPercent / 100f,
                                    accentColor = colors.tertiaryAccent,
                                    icon = Icons.Default.Memory,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard(
                                    title = "STORAGE (C:)",
                                    valueText = "${metrics.diskPercent.toInt()}%",
                                    subtitle = "${metrics.diskUsedGb} / ${metrics.diskTotalGb} GB",
                                    progress = metrics.diskPercent / 100f,
                                    accentColor = colors.warning,
                                    icon = Icons.Default.Storage,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCard(
                                    title = "NETWORK",
                                    valueText = "${throughputKbps.toInt()} KB/s",
                                    subtitle = "↑${metrics.netSentKbps} ↓${metrics.netRecvKbps}",
                                    progress = netNormalized,
                                    accentColor = colors.secondaryAccent,
                                    icon = Icons.Default.Wifi,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // E. Compact Desktop Media Controller
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Desktop Media Transport", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Windows system audio & playback",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText,
                                )
                            }
                            TextButton(onClick = { onNavigate(Screen.MediaController.route) }) {
                                Text("Expand")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_PREV_TRACK) }) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track")
                            }
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_PLAY_PAUSE) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play / Pause", tint = colors.primaryAccent)
                            }
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_NEXT_TRACK) }) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next Track")
                            }
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_DOWN, 2) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down")
                            }
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_MUTE) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute")
                            }
                            FilledTonalIconButton(onClick = { viewModel.sendMediaCommand(ProtocolConstants.ACTION_MEDIA_VOLUME_UP, 2) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up")
                            }
                        }
                    }

                    // Quick Utilities Row (Apps, Clipboard, All Tools)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onNavigate(Screen.AppManager.route) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apps")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(Screen.Clipboard.route) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clipboard")
                        }
                    }

                    // F. Collapsible Activity & Session Overview
                    NexusCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activityExpanded = !activityExpanded },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Activity & Session Overview", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$pairedCount paired PCs • ${recentLogs.size} recent commands",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText,
                                )
                            }
                            Icon(
                                imageVector = if (activityExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (activityExpanded) "Collapse" else "Expand",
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
                                        color = colors.mutedText,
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
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                "${entry.status} • $timeStr",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.status == "SUCCESS") colors.success else colors.secondaryText,
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onNavigate(Screen.ActivityHistory.route) }) {
                                        Text("View Full Activity History")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DashboardTopHeader(
    connState: ConnectionState,
    onOpenHistory: () -> Unit,
    onOpenSecurity: () -> Unit,
) {
    val colors = NexusTheme.colors
    val connected = connState as? ConnectionState.Connected

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primaryAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "N",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.primaryAccent,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "NEXUS Remote",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dotColor = if (connected != null) colors.success else colors.mutedText
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = connected?.let { "${it.computerName} • LAN Active" } ?: "Ready to Connect",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (connected != null) colors.success else colors.secondaryText,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            ConnectionStatusIndicator(state = connState)
            IconButton(onClick = onOpenHistory) {
                Icon(Icons.Default.History, contentDescription = "Activity History")
            }
            IconButton(onClick = onOpenSecurity) {
                Icon(Icons.Default.Security, contentDescription = "Security & Permissions")
            }
        }
    }
}
