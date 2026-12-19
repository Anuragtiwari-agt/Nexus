package com.nexusremote.core.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.PairedComputer

@Composable
fun rememberHapticTrigger(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = NexusTheme.colors.hapticEnabled
    return remember(haptics, enabled) {
        {
            if (enabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

@Composable
fun NexusCard(
    modifier: Modifier = Modifier,
    containerColor: Color = GlassTheme.tokens.secondaryGlassTop,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tier = if (containerColor == NexusTheme.colors.elevatedSurface) {
        GlassTier.PRIMARY
    } else {
        GlassTier.SECONDARY
    }
    GlassCard(
        modifier = modifier,
        tier = tier,
        onClick = onClick,
        content = content,
    )
}

@Composable
fun NexusTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    GlassFloatingToolbar(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        actions = actions,
    )
}

@Composable
fun ConnectionStatusIndicator(
    state: ConnectionState,
    modifier: Modifier = Modifier,
) = GlassStatusIndicator(state = state, modifier = modifier)

@Composable
fun ConnectionStatusPill(state: ConnectionState, modifier: Modifier = Modifier) =
    GlassStatusIndicator(state = state, modifier = modifier)

@Composable
fun DeviceStatusCard(
    computerName: String,
    osVersion: String,
    hostIp: String,
    port: Int,
    connectionLabel: String,
    uptimeSeconds: Long,
    batteryPercent: Float?,
    batteryCharging: Boolean?,
    isConnected: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) = GlassDeviceCard(
    computerName = computerName,
    osVersion = osVersion,
    hostIp = hostIp,
    port = port,
    connectionLabel = connectionLabel,
    uptimeSeconds = uptimeSeconds,
    batteryPercent = batteryPercent,
    batteryCharging = batteryCharging,
    isConnected = isConnected,
    onActionClick = onActionClick,
    modifier = modifier,
)

@Composable
fun QuickControlTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = GlassControlTile(
    label = label,
    icon = icon,
    accentColor = accentColor,
    modifier = modifier,
    onClick = onClick,
)

@Composable
fun TelemetryProgressBar(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) = GlassProgressBar(progress = progress, accentColor = accentColor, modifier = modifier)

@Composable
fun MetricCard(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) = GlassMetricCard(
    title = title,
    valueText = valueText,
    subtitle = subtitle,
    progress = progress,
    accentColor = accentColor,
    icon = icon,
    modifier = modifier,
)

@Composable
fun MetricProgressCard(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) = GlassMetricCard(title, valueText, subtitle, progress, accentColor, null, modifier)

@Composable
fun DeviceCard(
    computer: PairedComputer,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRename: () -> Unit,
    onForget: () -> Unit,
    modifier: Modifier = Modifier,
) = GlassDeviceCard(
    computer = computer,
    isConnected = isConnected,
    onConnect = onConnect,
    onDisconnect = onDisconnect,
    onRename = onRename,
    onForget = onForget,
    modifier = modifier,
)

@Composable
fun TransferProgressCard(
    fileName: String,
    isUpload: Boolean,
    bytesTransferred: Long,
    totalBytes: Long,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val fraction = (bytesTransferred.toFloat() / totalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = GlassTier.PRIMARY,
        accentGlow = tokens.primaryAccent,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isUpload) "Uploading File" else "Downloading File",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.primaryAccent,
                )
                Text(
                    fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "Cancel Transfer", tint = tokens.error)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassProgressBar(progress = fraction, accentColor = tokens.primaryAccent)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${FormatUtils.formatBytes(bytesTransferred)} / ${FormatUtils.formatBytes(totalBytes)} (${(fraction * 100).toInt()}%)",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
        )
    }
}

@Composable
fun PowerConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = GlassTheme.tokens
    GlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        isDestructive = isDestructive,
        content = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
        },
        confirmButton = {
            GlassButton(
                onClick = onConfirm,
                variant = if (isDestructive) GlassButtonVariant.DESTRUCTIVE else GlassButtonVariant.PRIMARY,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.textSecondary)
            }
        },
    )
}

@Composable
fun NexusConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = PowerConfirmationDialog(title, message, confirmLabel, isDestructive, onConfirm, onDismiss)

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Default.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val tokens = GlassTheme.tokens
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(tokens.primaryAccent.copy(alpha = 0.22f), tokens.purpleAccent.copy(alpha = 0.14f)),
                        ),
                    )
                    .border(1.dp, tokens.borderBright, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = tokens.primaryAccent,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                GlassButton(onClick = onAction) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun NexusEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Default.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) = EmptyState(title, subtitle, icon, actionLabel, onAction)

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val danger = tokens.error
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = GlassTier.SUBTLE,
        shape = RoundedCornerShape(18.dp),
        accentGlow = danger,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = danger)
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = message, style = MaterialTheme.typography.bodyMedium, color = danger)
            }
            if (onRetry != null) {
                TextButton(onClick = onRetry) { Text("Retry", color = danger) }
            }
        }
    }
}

@Composable
fun NexusErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) = ErrorState(message, onRetry, modifier)

@Composable
fun NexusLoadingState(message: String = "Loading...") {
    val tokens = GlassTheme.tokens
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = tokens.primaryAccent)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val translate = if (tokens.reduceMotion) {
        240f
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmer_x",
        )
        anim
    }
    val base = tokens.secondaryGlassBottom
    val highlight = tokens.glassHighlight
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(tokens.cardRadius))
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.cardRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(translate - 300f, 0f),
                    end = Offset(translate, 220f),
                ),
            ),
    )
}
