package com.nexusremote.features.remote_mouse

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding

@Composable
fun RemoteMouseScreen(
    viewModel: RemoteMouseViewModel = hiltViewModel(),
    onOpenKeyboard: () -> Unit,
    onOpenScreenMirror: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val sensitivity by viewModel.sensitivity.collectAsStateWithLifecycle()
    val dragLocked by viewModel.dragLocked.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current
    val haptics = rememberHapticTrigger()
    var showSensitivity by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var activeFingerPos by remember { mutableStateOf<Offset?>(null) }

    DisposableEffect(isLandscape) {
        if (activity != null) {
            activity.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomClearance),
    ) {
        GlassFloatingToolbar(
            title = "Remote Controls",
            connectionState = connState,
            actions = {
                GlassStatusIndicator(state = connState, compactDotOnly = true)
                Spacer(modifier = Modifier.size(6.dp))
                GlassIconCapsule(
                    icon = Icons.Default.Keyboard,
                    contentDescription = "Virtual Keyboard",
                    onClick = onOpenKeyboard,
                )
                Spacer(modifier = Modifier.size(4.dp))
                GlassIconCapsule(
                    icon = Icons.Default.Cast,
                    contentDescription = "Screen Mirror",
                    onClick = onOpenScreenMirror,
                )
                Spacer(modifier = Modifier.size(4.dp))
                GlassIconCapsule(
                    icon = Icons.Default.Tune,
                    contentDescription = "Pointer Sensitivity",
                    active = showSensitivity,
                    onClick = { showSensitivity = !showSensitivity },
                )
                Spacer(modifier = Modifier.size(4.dp))
                GlassIconCapsule(
                    icon = Icons.Default.ScreenRotation,
                    contentDescription = "Toggle Landscape",
                    active = isLandscape,
                    onClick = { isLandscape = !isLandscape },
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            statusMsg?.let { ErrorState(message = it, onRetry = { viewModel.clearStatus() }) }

            AnimatedVisibility(
                visible = showSensitivity,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = GlassTier.PRIMARY,
                    accentGlow = tokens.primaryAccent,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pointer Sensitivity", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            String.format("%.1fx", sensitivity),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.primaryAccent,
                        )
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { viewModel.updateSensitivity(it) },
                        valueRange = 0.4f..4.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.primaryAccent,
                            activeTrackColor = tokens.primaryAccent,
                            inactiveTrackColor = tokens.subtleGlass,
                        ),
                    )
                }
            }

            // Large Translucent Frosted Glass Touchpad with edge lighting
            val padShape = RoundedCornerShape(28.dp)
            val edgeGlow = if (dragLocked) tokens.primaryAccent else tokens.borderBright
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(
                        elevation = 16.dp,
                        shape = padShape,
                        ambientColor = tokens.ambientShadow,
                        spotColor = tokens.primaryAccent.copy(alpha = 0.25f),
                    )
                    .clip(padShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                if (dragLocked) tokens.primaryAccent.copy(alpha = 0.16f) else tokens.primaryGlassTop,
                                tokens.primaryGlassBottom,
                                if (tokens.isDark) tokens.backgroundSecondary.copy(alpha = 0.65f) else tokens.backgroundSecondary.copy(alpha = 0.72f),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(700f, 1100f),
                        ),
                    )
                    .border(
                        width = if (dragLocked) 1.5.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                edgeGlow.copy(alpha = if (dragLocked) 0.85f else 0.45f),
                                tokens.purpleAccent.copy(alpha = 0.24f),
                                tokens.primaryAccent.copy(alpha = 0.35f),
                            ),
                        ),
                        shape = padShape,
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                haptics()
                                viewModel.click("left", doubleClick = false)
                            },
                            onDoubleTap = {
                                haptics()
                                viewModel.click("left", doubleClick = true)
                            },
                            onLongPress = {
                                haptics()
                                viewModel.click("right", doubleClick = false)
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            activeFingerPos = down.position
                            var maxPointers = 1
                            var totalMovement = 0f
                            val startTime = System.currentTimeMillis()

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    activeFingerPos = null
                                    if (maxPointers == 2 && totalMovement < 20f && (System.currentTimeMillis() - startTime) < 300L) {
                                        haptics()
                                        viewModel.click("right", doubleClick = false)
                                    }
                                    break
                                }
                                activeFingerPos = pressed.first().position
                                maxPointers = maxOf(maxPointers, pressed.size)
                                val avgDelta = pressed
                                    .map { it.positionChange() }
                                    .fold(Offset.Zero) { acc, off -> acc + off } / pressed.size.toFloat()

                                totalMovement += avgDelta.getDistance()
                                if (pressed.size >= 2) {
                                    viewModel.onScrollDelta(avgDelta.x, avgDelta.y)
                                } else {
                                    viewModel.onTouchpadDelta(avgDelta.x, avgDelta.y)
                                }
                            }
                        }
                    },
            ) {
                // Subtle glass edge glow + alignment grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = tokens.borderSubtle.copy(alpha = 0.16f)
                    val cols = 6
                    val rows = 8
                    for (c in 1 until cols) {
                        val x = size.width * c / cols
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8f)
                    }
                    for (r in 1 until rows) {
                        val y = size.height * r / rows
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8f)
                    }

                    // Active finger luminous glass halo
                    val finger = activeFingerPos
                    if (finger != null) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.primaryAccent.copy(alpha = 0.36f),
                                    Color.Transparent,
                                ),
                                center = finger,
                                radius = 110f,
                            ),
                            radius = 110f,
                            center = finger,
                        )
                        drawCircle(
                            color = tokens.primaryAccent.copy(alpha = 0.78f),
                            radius = 14f,
                            center = finger,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = if (dragLocked) tokens.primaryAccent else tokens.textMuted,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (dragLocked) "Drag Hold Active" else "Liquid Glass Touchpad",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (dragLocked) tokens.primaryAccent else tokens.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap click • 2-finger tap right-click • 2-finger slide scroll",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                    )
                }
            }

            // Glass Mouse Action Strip (Left / Drag / Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    onClick = { viewModel.click("left") },
                    variant = GlassButtonVariant.PRIMARY,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) { Text("Left Click", style = MaterialTheme.typography.labelMedium) }

                GlassButton(
                    onClick = { viewModel.toggleDragLock() },
                    variant = if (dragLocked) GlassButtonVariant.SECONDARY else GlassButtonVariant.OUTLINE,
                    modifier = Modifier.height(52.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                ) { Text(if (dragLocked) "Drop" else "Drag", style = MaterialTheme.typography.labelMedium) }

                GlassButton(
                    onClick = { viewModel.click("right") },
                    variant = GlassButtonVariant.OUTLINE,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) { Text("Right Click", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}
