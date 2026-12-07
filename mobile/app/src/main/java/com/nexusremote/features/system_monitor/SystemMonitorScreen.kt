package com.nexusremote.features.system_monitor

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.MetricCard
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.features.dashboard.DashboardViewModel

@Composable
fun SystemMonitorScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val metrics by viewModel.telemetry.collectAsStateWithLifecycle()
    val cpuHistory by viewModel.cpuHistory.collectAsStateWithLifecycle()
    val ramHistory by viewModel.ramHistory.collectAsStateWithLifecycle()
    val netHistory by viewModel.netHistory.collectAsStateWithLifecycle()

    val colors = NexusTheme.colors
    var sampleLimit by remember { mutableIntStateOf(30) }

    val cpuSlice = cpuHistory.takeLast(sampleLimit)
    val ramSlice = ramHistory.takeLast(sampleLimit)
    val netSlice = netHistory.takeLast(sampleLimit)

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "System Analytics",
                subtitle = metrics.computerName.ifBlank { "Live Windows Telemetry" },
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refreshNow() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Metrics")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Real collected sample window selector (never fabricates history)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10 to "Recent 10", 20 to "Recent 20", 30 to "All (${cpuHistory.size})").forEach { (limit, label) ->
                    FilterChip(
                        selected = sampleLimit == limit,
                        onClick = { sampleLimit = limit },
                        label = { Text(label) },
                    )
                }
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("CPU UTILIZATION", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${metrics.cpuPercent}% • ${metrics.cpuCount} logical cores", style = MaterialTheme.typography.titleLarge, color = colors.primaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveAreaChart(values = cpuSlice, maxValue = 100f, lineColor = colors.primaryAccent)
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("MEMORY (RAM)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${metrics.ramUsedGb} / ${metrics.ramTotalGb} GB (${metrics.ramPercent}%)", style = MaterialTheme.typography.titleLarge, color = colors.tertiaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveAreaChart(values = ramSlice, maxValue = 100f, lineColor = colors.tertiaryAccent)
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                val totalKbps = metrics.netSentKbps + metrics.netRecvKbps
                Text("NETWORK THROUGHPUT", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${totalKbps.toInt()} KB/s (↑${metrics.netSentKbps} • ↓${metrics.netRecvKbps})", style = MaterialTheme.typography.titleLarge, color = colors.secondaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                val maxNet = (netSlice.maxOrNull() ?: 100f).coerceAtLeast(100f)
                ExpressiveAreaChart(values = netSlice, maxValue = maxNet, lineColor = colors.secondaryAccent)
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
                NexusCard(modifier = Modifier.weight(1f)) {
                    Text("POWER & UPTIME", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(8.dp))
                    val bat = metrics.batteryPercent?.let {
                        "${it.toInt()}% (${if (metrics.batteryCharging == true) "Plugged" else "Battery"})"
                    } ?: "AC Power"
                    Text(bat, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Uptime: ${FormatUtils.formatUptime(metrics.uptimeSeconds)}", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                    Text("OS: ${metrics.osVersion.ifBlank { "Windows" }}", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ExpressiveAreaChart(
    values: List<Float>,
    maxValue: Float,
    lineColor: Color,
) {
    val gridColor = NexusTheme.colors.mutedText.copy(alpha = 0.25f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
    ) {
        listOf(0.25f, 0.5f, 0.75f).forEach { ratio ->
            val y = size.height * ratio
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        if (values.size < 2) return@Canvas

        val linePath = Path()
        val fillPath = Path()
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        values.forEachIndexed { idx, v ->
            val norm = (v / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val x = idx * stepX
            val y = size.height - (norm * size.height)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo((values.size - 1) * stepX, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f)),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round),
        )
    }
}
