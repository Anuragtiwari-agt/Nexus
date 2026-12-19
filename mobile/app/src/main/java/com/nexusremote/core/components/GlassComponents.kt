package com.nexusremote.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.PairedComputer
import java.text.DateFormat
import java.util.Date

enum class GlassTier {
    PRIMARY,
    SECONDARY,
    SUBTLE,
}

enum class GlassButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINE,
    DESTRUCTIVE,
}

/**
 * Core Liquid Glass container supporting tiered opacity, subtle internal light refraction,
 * RenderEffect backdrop glow on Android 12+, translucent gradient border, and press depth.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tier: GlassTier = GlassTier.SECONDARY,
    shape: Shape = RoundedCornerShape(GlassTheme.tokens.cardRadius),
    accentGlow: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !tokens.reduceMotion) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_card_scale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (tokens.reduceMotion) 0 else 160),
        label = "glass_card_sheen",
    )

    val topColor = when (tier) {
        GlassTier.PRIMARY -> tokens.primaryGlassTop
        GlassTier.SECONDARY -> tokens.secondaryGlassTop
        GlassTier.SUBTLE -> tokens.subtleGlass
    }
    val bottomColor = when (tier) {
        GlassTier.PRIMARY -> tokens.primaryGlassBottom
        GlassTier.SECONDARY -> tokens.secondaryGlassBottom
        GlassTier.SUBTLE -> tokens.subtleGlass.copy(alpha = tokens.subtleGlass.alpha * 0.7f)
    }
    val borderStart = when (tier) {
        GlassTier.PRIMARY -> accentGlow?.copy(alpha = 0.42f) ?: tokens.borderBright
        GlassTier.SECONDARY -> accentGlow?.copy(alpha = 0.30f) ?: tokens.borderSubtle
        GlassTier.SUBTLE -> tokens.borderSubtle.copy(alpha = tokens.borderSubtle.alpha * 0.7f)
    }
    val borderEnd = tokens.borderSubtle.copy(alpha = if (tokens.isDark) 0.08f else 0.35f)
    val elevationDp = when (tier) {
        GlassTier.PRIMARY -> 14.dp
        GlassTier.SECONDARY -> 8.dp
        GlassTier.SUBTLE -> 2.dp
    }

    val containerModifier = modifier
        .scale(scale)
        .shadow(
            elevation = elevationDp,
            shape = shape,
            ambientColor = tokens.ambientShadow,
            spotColor = accentGlow?.copy(alpha = 0.25f) ?: tokens.ambientShadow,
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (tokens.isDark) tokens.backgroundSecondary.copy(alpha = if (tier == GlassTier.PRIMARY) 0.62f else 0.48f)
                    else tokens.backgroundSecondary.copy(alpha = 0.74f),
                    if (tokens.isDark) tokens.backgroundMain.copy(alpha = if (tier == GlassTier.PRIMARY) 0.72f else 0.54f)
                    else tokens.backgroundMain.copy(alpha = 0.62f),
                ),
            ),
        )
        .border(
            width = tokens.borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(borderStart, borderEnd),
                start = Offset.Zero,
                end = Offset(600f, 600f),
            ),
            shape = shape,
        )
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        triggerHaptic()
                        onClick()
                    },
                )
            } else {
                base
            }
        }

    Box(modifier = containerModifier) {
        // Frosted inner glass tint + optional blurred ambient glow
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(topColor, bottomColor),
                        start = Offset(0f, 0f),
                        end = Offset(500f, 650f),
                    ),
                ),
        )

        if (accentGlow != null || tier == GlassTier.PRIMARY) {
            val glowColor = accentGlow ?: tokens.primaryAccent
            val blurMod = if (tokens.supportsBlur && !tokens.reduceMotion) Modifier.blur(26.dp) else Modifier
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod),
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = if (tier == GlassTier.PRIMARY) 0.14f else 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f,
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                )
            }
        }

        // Subtle press light reflection overlay
        if (pressAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f * pressAlpha),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Translucent glass action button with subtle highlight, semantic accent rim,
 * haptic feedback, and press-depth response.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: GlassButtonVariant = GlassButtonVariant.PRIMARY,
    accentColor: Color = GlassTheme.tokens.primaryAccent,
    shape: Shape = RoundedCornerShape(GlassTheme.tokens.controlRadius),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !tokens.reduceMotion) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_btn_scale",
    )

    val effectiveAccent = when (variant) {
        GlassButtonVariant.DESTRUCTIVE -> tokens.error
        GlassButtonVariant.SECONDARY -> tokens.secondaryAccent
        GlassButtonVariant.PRIMARY -> accentColor
        GlassButtonVariant.OUTLINE -> accentColor
    }

    val bgBrush = when (variant) {
        GlassButtonVariant.PRIMARY, GlassButtonVariant.DESTRUCTIVE, GlassButtonVariant.SECONDARY -> Brush.linearGradient(
            colors = listOf(
                effectiveAccent.copy(alpha = if (enabled) 0.34f else 0.14f),
                effectiveAccent.copy(alpha = if (enabled) 0.18f else 0.08f),
            ),
        )
        GlassButtonVariant.OUTLINE -> Brush.linearGradient(
            colors = listOf(
                tokens.secondaryGlassTop,
                tokens.secondaryGlassBottom,
            ),
        )
    }

    val borderBrush = when (variant) {
        GlassButtonVariant.OUTLINE -> Brush.linearGradient(
            colors = listOf(tokens.borderBright, tokens.borderSubtle),
        )
        else -> Brush.linearGradient(
            colors = listOf(
                effectiveAccent.copy(alpha = if (enabled) 0.65f else 0.25f),
                effectiveAccent.copy(alpha = if (enabled) 0.28f else 0.12f),
            ),
        )
    }

    val contentColor = when {
        !enabled -> tokens.textMuted
        variant == GlassButtonVariant.DESTRUCTIVE -> if (tokens.isDark) Color(0xFFFFB4C0) else tokens.error
        variant == GlassButtonVariant.OUTLINE -> tokens.textPrimary
        else -> tokens.textPrimary
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgBrush)
            .border(width = tokens.borderWidth, brush = borderBrush, shape = shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    triggerHaptic()
                    onClick()
                },
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides contentColor,
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * Refined illuminated connection status dot + optional frosted capsule pill.
 */
@Composable
fun GlassStatusIndicator(
    state: ConnectionState,
    modifier: Modifier = Modifier,
    compactDotOnly: Boolean = false,
) {
    val tokens = GlassTheme.tokens
    val (label, dotColor, isLive) = when (state) {
        is ConnectionState.Connected -> Triple("LIVE", tokens.success, true)
        is ConnectionState.Connecting -> Triple("LINKING", tokens.warning, true)
        is ConnectionState.Reconnecting -> Triple("RETRY ${state.attempt}", tokens.warning, true)
        is ConnectionState.Error -> Triple("OFFLINE", tokens.error, false)
        ConnectionState.Disconnected -> Triple("READY", tokens.textMuted, false)
    }

    val pulseAlpha = if (isLive && !tokens.reduceMotion) {
        val transition = rememberInfiniteTransition(label = "glass_status_pulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "status_alpha",
        )
        a
    } else {
        1f
    }

    val dotModifier = Modifier
        .size(9.dp)
        .drawBehind {
            if (isLive) {
                drawCircle(
                    color = dotColor.copy(alpha = 0.42f * pulseAlpha),
                    radius = size.minDimension * 0.95f,
                )
            }
        }
        .clip(CircleShape)
        .background(dotColor.copy(alpha = pulseAlpha))

    if (compactDotOnly) {
        Box(
            modifier = modifier
                .then(dotModifier)
                .semantics { contentDescription = "Connection status $label" },
        )
        return
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.13f))
            .border(1.dp, dotColor.copy(alpha = 0.34f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "Connection status $label" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = dotModifier)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = dotColor,
        )
    }
}

/**
 * Floating translucent glass header / toolbar supporting NEXUS emblem, app title,
 * connection subtitle, optional back navigation, and action icons.
 */
@Composable
fun GlassFloatingToolbar(
    title: String,
    subtitle: String? = null,
    showNexusBrand: Boolean = false,
    connectionState: ConnectionState? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val connected = connectionState as? ConnectionState.Connected

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        tier = GlassTier.PRIMARY,
        shape = RoundedCornerShape(24.dp),
        accentGlow = if (connected != null) tokens.success else tokens.primaryAccent,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(tokens.subtleGlass)
                            .border(1.dp, tokens.borderSubtle, CircleShape)
                            .clickable {
                                triggerHaptic()
                                onBack()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                } else if (showNexusBrand) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        tokens.primaryAccent.copy(alpha = 0.28f),
                                        tokens.purpleAccent.copy(alpha = 0.20f),
                                    ),
                                ),
                            )
                            .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "N",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.primaryAccent,
                        )
                    }
                    Spacer(modifier = Modifier.width(11.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (connectionState != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassStatusIndicator(state = connectionState, compactDotOnly = true)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = connected?.let { "${it.computerName} • ${it.connectionType.label}" }
                                    ?: subtitle
                                    ?: "Ready to Connect",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (connected != null) tokens.success else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = actions,
            )
        }
    }
}

/**
 * Floating pill-shaped Liquid Glass bottom navigation bar with sliding glowing pill
 * indicator and smooth icon color & scale transitions.
 */
@Composable
fun GlassNavigationBar(
    destinations: List<PrimaryNavDestination>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val barShape = RoundedCornerShape(tokens.pillRadius)
        val navBackdropBlur = if (tokens.supportsBlur && !tokens.reduceMotion) {
            Modifier.blur(20.dp)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = barShape,
                    ambientColor = tokens.ambientShadow,
                    spotColor = tokens.primaryAccent.copy(alpha = 0.20f),
                )
                .clip(barShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tokens.floatingBarTint,
                            tokens.backgroundMain.copy(alpha = if (tokens.isDark) 0.92f else 0.95f),
                        ),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(tokens.borderBright, tokens.borderSubtle),
                    ),
                    shape = barShape,
                ),
        ) {
            // Frosted internal ambient refraction layer blurred behind nav tabs
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .then(navBackdropBlur),
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.primaryAccent.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.2f),
                        radius = size.width * 0.35f,
                    ),
                    radius = size.width * 0.35f,
                    center = Offset(size.width * 0.22f, size.height * 0.2f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.purpleAccent.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 0.80f, size.height * 0.8f),
                        radius = size.width * 0.32f,
                    ),
                    radius = size.width * 0.32f,
                    center = Offset(size.width * 0.80f, size.height * 0.8f),
                )
            }

            // Subtle glass inner top highlight line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(tokens.glassHighlight.copy(alpha = 0.14f), Color.Transparent),
                        ),
                    ),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                val itemWidth = maxWidth / destinations.size.coerceAtLeast(1)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = if (tokens.reduceMotion) tween(0) else spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "nav_pill_offset",
                )

                // Animated floating active indicator capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .height(56.dp)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    tokens.primaryAccent.copy(alpha = 0.24f),
                                    tokens.primaryAccent.copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = tokens.primaryAccent.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(22.dp),
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEach { dest ->
                        val selected = dest.route == currentRoute
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) tokens.primaryAccent else tokens.textMuted,
                            animationSpec = tween(durationMillis = if (tokens.reduceMotion) 0 else 200),
                            label = "nav_icon_tint",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && !tokens.reduceMotion) 1.08f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav_icon_scale",
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    triggerHaptic()
                                    onSelect(dest.route)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .scale(iconScale)
                                    .drawBehind {
                                        if (selected) {
                                            drawCircle(
                                                color = tokens.primaryAccent.copy(alpha = 0.26f),
                                                radius = size.maxDimension * 0.72f,
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) tokens.primaryAccent else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated glass gradient progress bar for CPU, RAM, Disk, Network & File transfers.
 */
@Composable
fun GlassProgressBar(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = if (tokens.reduceMotion) 0 else 450,
            easing = FastOutSlowInEasing,
        ),
        label = "glass_progress_bar",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(tokens.subtleGlass)
            .border(0.75.dp, tokens.borderSubtle.copy(alpha = 0.45f), RoundedCornerShape(50)),
    ) {
        if (animatedProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.72f),
                                accentColor,
                            ),
                        ),
                    ),
            )
        }
    }
}

/**
 * Frosted glass hardware telemetry card with prominent tabular reading,
 * semantic icon halo, and smooth animated gradient progress indicator.
 */
@Composable
fun GlassMetricCard(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    GlassCard(
        modifier = modifier,
        tier = GlassTier.SECONDARY,
        accentGlow = accentColor,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(0.8.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassProgressBar(progress = progress, accentColor = accentColor)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Floating Liquid Glass Quick Control tile with glowing semantic icon accent,
 * glass ripple/reflection overlay, press depth animation, and soft haptic feedback.
 */
@Composable
fun GlassControlTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = GlassTheme.tokens
    GlassCard(
        modifier = modifier,
        tier = GlassTier.SECONDARY,
        shape = RoundedCornerShape(tokens.tileRadius),
        accentGlow = accentColor,
        contentPadding = PaddingValues(vertical = 15.dp, horizontal = 8.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .drawBehind {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.22f),
                            radius = size.maxDimension * 0.65f,
                        )
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.28f),
                                accentColor.copy(alpha = 0.12f),
                            ),
                        ),
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(23.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Hero Connected Computer floating glass card for Dashboard.
 * Displays computer icon with soft cyan reflection, hostname, Windows version,
 * IP address, connection status, refined security indicator, and bottom telemetry strip.
 */
@Composable
fun GlassDeviceCard(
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
) {
    val tokens = GlassTheme.tokens
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = GlassTier.PRIMARY,
        shape = RoundedCornerShape(26.dp),
        accentGlow = if (isConnected) tokens.primaryAccent else tokens.warning,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // Computer icon with soft cyan glass reflection halo
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        tokens.primaryAccent.copy(alpha = 0.36f),
                                        Color.Transparent,
                                    ),
                                ),
                                radius = size.maxDimension * 0.85f,
                            )
                        }
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    tokens.primaryAccent.copy(alpha = 0.28f),
                                    tokens.primaryAccent.copy(alpha = 0.10f),
                                ),
                            ),
                        )
                        .border(1.dp, tokens.primaryAccent.copy(alpha = 0.48f), RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Computer,
                        contentDescription = null,
                        tint = tokens.primaryAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = computerName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Refined illuminated security indicator
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(tokens.success.copy(alpha = 0.16f))
                                .border(0.8.dp, tokens.success.copy(alpha = 0.42f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "TLS Verified",
                                tint = tokens.success,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Text(
                        text = osVersion.ifBlank { "Windows Workstation" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$hostIp:$port • $connectionLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            GlassButton(
                onClick = onActionClick,
                variant = if (isConnected) GlassButtonVariant.OUTLINE else GlassButtonVariant.PRIMARY,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isConnected) "Disconnect" else "Reconnect",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = tokens.borderSubtle.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassMiniStat(
                icon = Icons.Default.Schedule,
                label = "Uptime",
                value = FormatUtils.formatUptime(uptimeSeconds),
                tint = tokens.primaryAccent,
                modifier = Modifier.weight(1f),
            )
            val batLabel = batteryPercent?.let { "${it.toInt()}%" } ?: "AC Only"
            val batColor = when {
                batteryPercent == null -> tokens.textSecondary
                batteryCharging == true -> tokens.success
                batteryPercent < 20f -> tokens.error
                else -> tokens.secondaryAccent
            }
            GlassMiniStat(
                icon = if (batteryCharging == true) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                label = if (batteryCharging == true) "Charging" else "Battery",
                value = batLabel,
                tint = batColor,
                modifier = Modifier.weight(1f),
            )
            GlassMiniStat(
                icon = Icons.Default.Thermostat,
                label = "Temp",
                value = "Host N/A",
                tint = tokens.textMuted,
                modifier = Modifier.weight(1f),
            )
            GlassMiniStat(
                icon = Icons.Default.Shield,
                label = "Security",
                value = "TLS 1.3",
                tint = tokens.success,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Saved workstation GlassDeviceCard overload for Devices list.
 */
@Composable
fun GlassDeviceCard(
    computer: PairedComputer,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRename: () -> Unit,
    onForget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = if (isConnected) GlassTier.PRIMARY else GlassTier.SECONDARY,
        accentGlow = if (isConnected) tokens.success else tokens.primaryAccent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            (if (isConnected) tokens.success else tokens.primaryAccent).copy(alpha = 0.18f),
                        )
                        .border(
                            1.dp,
                            (if (isConnected) tokens.success else tokens.primaryAccent).copy(alpha = 0.40f),
                            RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Computer,
                        contentDescription = null,
                        tint = if (isConnected) tokens.success else tokens.primaryAccent,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        computer.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${computer.osVersion} • ${computer.host}:${computer.port}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row {
                IconButton(onClick = onRename) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename ${computer.displayName}", tint = tokens.textSecondary)
                }
                IconButton(onClick = onForget) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Forget ${computer.displayName}", tint = tokens.error)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val lastSeen = computer.lastConnectedAt?.let {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
        } ?: "Never"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${computer.connectionType.label} • Last: $lastSeen",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textMuted,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = tokens.success, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("TLS Pinned", style = MaterialTheme.typography.labelSmall, color = tokens.success)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (isConnected) {
            GlassButton(
                onClick = onDisconnect,
                variant = GlassButtonVariant.OUTLINE,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Disconnect Session")
            }
        } else {
            GlassButton(
                onClick = onConnect,
                variant = GlassButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Connect via LAN")
            }
        }
    }
}

@Composable
private fun GlassMiniStat(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted, maxLines = 1)
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Frosted glass modal dialog replacing opaque Material AlertDialogs.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    isDestructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val tokens = GlassTheme.tokens
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        val shape = RoundedCornerShape(28.dp)
        val accent = if (isDestructive) tokens.error else tokens.primaryAccent
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, shape, ambientColor = tokens.ambientShadow, spotColor = accent.copy(alpha = 0.25f))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(tokens.dialogBackdropTint, tokens.backgroundMain.copy(alpha = 0.96f)),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), tokens.borderSubtle)),
                    shape = shape,
                )
                .padding(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    confirmButton()
                }
            }
        }
    }
}

/**
 * Translucent glass search bar with subtle focus illumination and clear button.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) tokens.primaryAccent.copy(alpha = 0.72f) else tokens.borderSubtle,
        animationSpec = tween(durationMillis = if (tokens.reduceMotion) 0 else 180),
        label = "search_border",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(tokens.secondaryGlassTop, tokens.secondaryGlassBottom)),
            )
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (focused) tokens.primaryAccent else tokens.textMuted,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = tokens.textPrimary,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                ),
                cursorBrush = SolidColor(tokens.primaryAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Reusable capsule icon button styled in Liquid Glass.
 */
@Composable
fun GlassIconCapsule(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = GlassTheme.tokens.textPrimary,
    active: Boolean = false,
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val containerColor = if (active) tokens.primaryAccent.copy(alpha = 0.20f) else tokens.subtleGlass
    val borderColor = if (active) tokens.primaryAccent.copy(alpha = 0.50f) else tokens.borderSubtle

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable {
                triggerHaptic()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) tokens.primaryAccent else tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Selectable frosted glass pill chip for filters, themes, quality, and timeouts.
 */
@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = GlassTheme.tokens.primaryAccent,
) {
    val tokens = GlassTheme.tokens
    val triggerHaptic = rememberHapticTrigger()
    val bg = if (selected) accentColor.copy(alpha = 0.22f) else tokens.subtleGlass
    val border = if (selected) accentColor.copy(alpha = 0.60f) else tokens.borderSubtle
    val textColor = if (selected) tokens.textPrimary else tokens.textSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable {
                triggerHaptic()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
