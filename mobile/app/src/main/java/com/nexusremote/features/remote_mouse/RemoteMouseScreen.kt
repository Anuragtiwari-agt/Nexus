package com.nexusremote.features.remote_mouse

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.NexusTheme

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

    val colors = NexusTheme.colors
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

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Remote Controls",
                actions = {
                    ConnectionStatusIndicator(state = connState)
                    IconButton(onClick = onOpenKeyboard) {
                        Icon(Icons.Default.Keyboard, contentDescription = "Virtual Keyboard")
                    }
                    IconButton(onClick = onOpenScreenMirror) {
                        Icon(Icons.Default.Cast, contentDescription = "Screen Mirror")
                    }
                    IconButton(onClick = { showSensitivity = !showSensitivity }) {
                        Icon(Icons.Default.Tune, contentDescription = "Pointer Sensitivity")
                    }
                    IconButton(onClick = { isLandscape = !isLandscape }) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "Toggle Landscape")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            statusMsg?.let { ErrorState(message = it, onRetry = { viewModel.clearStatus() }) }

            if (showSensitivity) {
                NexusCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pointer Sensitivity", style = MaterialTheme.typography.titleMedium)
                        Text(
                            String.format("%.1fx", sensitivity),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryAccent,
                        )
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { viewModel.updateSensitivity(it) },
                        valueRange = 0.4f..4.0f,
                    )
                }
            }

            // Large elevated Touchpad surface (occupies primary screen space)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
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
                shape = RoundedCornerShape(28.dp),
                color = if (dragLocked) colors.elevatedSurface else colors.cardBackground,
                tonalElevation = 4.dp,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Fluid touch gesture halo
                    val finger = activeFingerPos
                    if (finger != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = colors.primaryAccent.copy(alpha = 0.22f),
                                radius = 72f,
                                center = finger,
                            )
                            drawCircle(
                                color = colors.primaryAccent.copy(alpha = 0.65f),
                                radius = 16f,
                                center = finger,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = if (dragLocked) colors.primaryAccent else colors.mutedText,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (dragLocked) "Drag Hold Active" else "Touchpad Surface",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (dragLocked) colors.primaryAccent else colors.secondaryText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap click • 2-finger tap right-click • 2-finger slide scroll",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                        )
                    }
                }
            }

            // Minimal hardware mouse buttons strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        haptics()
                        viewModel.click("left")
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                ) { Text("Left") }

                OutlinedButton(
                    onClick = {
                        haptics()
                        viewModel.toggleDragLock()
                    },
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = if (dragLocked) {
                        ButtonDefaults.outlinedButtonColors(containerColor = colors.primaryAccent.copy(alpha = 0.18f))
                    } else {
                        ButtonDefaults.outlinedButtonColors()
                    },
                ) { Text(if (dragLocked) "Drop" else "Drag") }

                Button(
                    onClick = {
                        haptics()
                        viewModel.click("right")
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.elevatedSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text("Right") }
            }
        }
    }
}
