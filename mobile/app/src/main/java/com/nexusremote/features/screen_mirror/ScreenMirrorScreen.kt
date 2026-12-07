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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.NexusTheme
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

    val colors = NexusTheme.colors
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
            .background(Color(0xFF07090F)),
    ) {
        // Remote Desktop Viewport (minimal overlays)
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (connState !is ConnectionState.Connected) {
                EmptyState(
                    title = "Mirror Disconnected",
                    subtitle = "Connect to a paired Windows host from Dashboard or Devices to stream the desktop.",
                    icon = Icons.Default.Cast,
                )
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
                                    color = colors.primaryAccent.copy(alpha = 0.45f),
                                    radius = 44f,
                                    center = tap,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Translucent Floating HUD Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.secondaryBackground.copy(alpha = 0.88f),
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text("Screen Mirror", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = frame?.let { "${it.width}x${it.height} • ${latencyMs}ms" } ?: viewModel.transportKind.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ConnectionStatusIndicator(state = connState)
                        IconButton(onClick = { viewModel.togglePause() }) {
                            Icon(if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "Pause/Resume")
                        }
                        IconButton(onClick = { showQualitySheet = !showQualitySheet }) {
                            Icon(Icons.Default.Tune, contentDescription = "Quality & FPS")
                        }
                        IconButton(onClick = { viewModel.saveScreenshotToGallery() }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Screenshot")
                        }
                        IconButton(onClick = { isLandscape = !isLandscape }) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Landscape Fullscreen")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showQualitySheet, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground.copy(alpha = 0.94f),
                    tonalElevation = 6.dp,
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Stream Quality & Resolution", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Triple("Low (480p)", 45, 854), Triple("Med (720p)", 70, 1280), Triple("High (1080p)", 85, 1920)).forEach { (lbl, q, w) ->
                                FilterChip(selected = quality == q, onClick = { viewModel.setQualityPreset(q, w) }, label = { Text(lbl) })
                            }
                        }
                        Text("Target Frame Rate ($frameRate FPS)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15).forEach { fps ->
                                FilterChip(selected = frameRate == fps, onClick = { viewModel.setTargetFrameRate(fps) }, label = { Text("${fps} FPS") })
                            }
                        }
                    }
                }
            }

            error?.let { ErrorState(message = it, onRetry = { viewModel.clearNotices() }) }
            notice?.let {
                Surface(shape = RoundedCornerShape(14.dp), color = colors.success.copy(alpha = 0.16f)) {
                    Text(it, color = colors.success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}
