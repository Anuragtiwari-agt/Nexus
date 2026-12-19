package com.nexusremote.features.screen_mirror

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFilterChip
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
import com.nexusremote.domain.models.ConnectionState
import kotlinx.coroutines.delay

@Composable
fun ScreenMirrorScreen(
    viewModel: ScreenMirrorViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val bitmap by viewModel.imageBitmap.collectAsStateWithLifecycle()
    val frame by viewModel.currentFrame.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val frameRate by viewModel.frameRate.collectAsStateWithLifecycle()
    val latencyMs by viewModel.latencyMs.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val notice by viewModel.screenshotNotice.collectAsStateWithLifecycle()

    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current
    val haptics = rememberHapticTrigger()

    var isLandscape by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var lastTapIndicator by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(lastTapIndicator) {
        if (lastTapIndicator != null) {
            delay(360L)
            lastTapIndicator = null
        }
    }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060913)),
    ) {
        // Immersive Fullscreen Desktop Stream Viewport
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (connState !is ConnectionState.Connected) {
                GlassCard(
                    modifier = Modifier.padding(24.dp),
                    tier = GlassTier.PRIMARY,
                    accentGlow = tokens.primaryAccent,
                ) {
                    EmptyState(
                        title = "Mirror Disconnected",
                        subtitle = "Connect to a paired Windows host from Dashboard or Devices to stream the desktop.",
                        icon = Icons.Default.Cast,
                    )
                }
            } else {
                val bmp = bitmap
                val meta = frame
                if (bmp == null || meta == null) {
                    NexusLoadingState("Connecting adaptive Windows desktop stream...")
                } else {
                    val aspectRatio = (meta.originalWidth.toFloat() / meta.originalHeight.coerceAtLeast(1).toFloat())
                        .coerceIn(0.5f, 3.0f)

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspectRatio)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale <= 1f) Offset.Zero else offset + pan
                                }
                            }
                            .pointerInput(meta) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        haptics()
                                        lastTapIndicator = tapOffset
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        viewModel.onRemoteTouchTap(tapOffset.x / w, tapOffset.y / h, rightClick = false)
                                    },
                                    onLongPress = { tapOffset ->
                                        haptics()
                                        lastTapIndicator = tapOffset
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        viewModel.onRemoteTouchTap(tapOffset.x / w, tapOffset.y / h, rightClick = true)
                                    },
                                )
                            },
                    ) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Live Windows Desktop",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )

                        lastTapIndicator?.let { tap ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(tokens.primaryAccent.copy(alpha = 0.55f), Color.Transparent),
                                        center = tap,
                                        radius = 48f,
                                    ),
                                    radius = 48f,
                                    center = tap,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal Translucent Floating Glass Capsule HUD (top)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Stream status & resolution capsule
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.floatingBarTint)
                        .border(1.dp, tokens.borderBright, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        GlassIconCapsule(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    GlassStatusIndicator(state = connState, compactDotOnly = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isPaused) "Paused" else "Live Mirror",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                        Text(
                            text = frame?.let { "${it.width}×${it.height} • ${latencyMs}ms" }
                                ?: viewModel.transportKind.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                        )
                    }
                }

                // Floating glass action capsules (Pause, Quality, Screenshot, Fullscreen)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.floatingBarTint)
                        .border(1.dp, tokens.borderBright, RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GlassIconCapsule(
                        icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause/Resume",
                        active = isPaused,
                        onClick = { viewModel.togglePause() },
                        modifier = Modifier.size(34.dp),
                    )
                    GlassIconCapsule(
                        icon = Icons.Default.Tune,
                        contentDescription = "Quality & FPS",
                        active = showQualitySheet,
                        onClick = { showQualitySheet = !showQualitySheet },
                        modifier = Modifier.size(34.dp),
                    )
                    GlassIconCapsule(
                        icon = Icons.Default.CameraAlt,
                        contentDescription = "Screenshot",
                        onClick = { viewModel.saveScreenshotToGallery() },
                        modifier = Modifier.size(34.dp),
                    )
                    GlassIconCapsule(
                        icon = if (isLandscape) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Fullscreen",
                        active = isLandscape,
                        onClick = { isLandscape = !isLandscape },
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            AnimatedVisibility(visible = showQualitySheet, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
                GlassCard(
                    tier = GlassTier.PRIMARY,
                    shape = RoundedCornerShape(22.dp),
                    accentGlow = tokens.primaryAccent,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text("Stream Quality & Resolution", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Triple("480p", 45, 854), Triple("720p", 70, 1280), Triple("1080p", 85, 1920)).forEach { (lbl, q, w) ->
                            GlassFilterChip(
                                selected = quality == q,
                                onClick = { viewModel.setQualityPreset(q, w) },
                                label = lbl,
                            )
                        }
                    }
                    Text("Target Frame Rate ($frameRate FPS)", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { fps ->
                            GlassFilterChip(
                                selected = frameRate == fps,
                                onClick = { viewModel.setTargetFrameRate(fps) },
                                label = "$fps FPS",
                            )
                        }
                    }
                }
            }

            error?.let { ErrorState(message = it, onRetry = { viewModel.clearNotices() }) }
            notice?.let {
                GlassCard(
                    tier = GlassTier.SUBTLE,
                    shape = RoundedCornerShape(16.dp),
                    accentGlow = tokens.success,
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Text(it, color = tokens.success, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Minimal bottom-end Disconnect glass capsule when connected (doesn't obstruct viewport)
        if (connState is ConnectionState.Connected) {
            GlassButton(
                onClick = { viewModel.disconnect() },
                variant = GlassButtonVariant.DESTRUCTIVE,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomClearance),
            ) {
                Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Disconnect", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
