package com.nexusremote.features.keyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.NexusTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardScreen(
    viewModel: KeyboardViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val modifiers by viewModel.activeModifiers.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val colors = NexusTheme.colors

    var inputBuffer by remember { mutableStateOf("") }
    var customKey by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Virtual Keyboard",
                onBack = onBack,
                actions = { ConnectionStatusIndicator(state = connState, modifier = Modifier.padding(end = 12.dp)) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            feedback?.let { ErrorState(message = it, onRetry = { viewModel.clearFeedback() }) }

            // One-hand quick Windows Shortcuts Panel
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("WINDOWS SHORTCUTS", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KeycapButton("Alt + Tab", accent = true) { viewModel.sendVirtualKey(0x09, listOf("alt")) }
                    KeycapButton("Win + D", accent = true) { viewModel.sendVirtualKey(0x44, listOf("win")) }
                    KeycapButton("Ctrl + C") { viewModel.sendVirtualKey(0x43, listOf("ctrl")) }
                    KeycapButton("Ctrl + V") { viewModel.sendVirtualKey(0x56, listOf("ctrl")) }
                    KeycapButton("Ctrl + Z") { viewModel.sendVirtualKey(0x5A, listOf("ctrl")) }
                    KeycapButton("Win + L", isDanger = true) { viewModel.sendVirtualKey(0x4C, listOf("win")) }
                }
            }

            // Unicode Text Input Box
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("TEXT INPUT", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = inputBuffer,
                    onValueChange = { inputBuffer = it },
                    label = { Text("Type text to send to Windows") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.sendTypedText(inputBuffer, sendEnter = false)
                            inputBuffer = ""
                        },
                        enabled = inputBuffer.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Send Text") }
                    Button(
                        onClick = {
                            viewModel.sendTypedText(inputBuffer, sendEnter = true)
                            inputBuffer = ""
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Send + Enter") }
                }
            }

            // Sticky Modifiers + Custom Key
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("MODIFIERS & CUSTOM KEY", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ctrl" to "Ctrl", "alt" to "Alt", "shift" to "Shift", "win" to "Win").forEach { (key, label) ->
                        KeycapButton(
                            label = label,
                            selected = modifiers.contains(key),
                            modifier = Modifier.weight(1f),
                        ) { viewModel.toggleModifier(key) }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customKey,
                        onValueChange = { if (it.length <= 8) customKey = it },
                        label = { Text("Custom key (e.g. A, F5)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            if (customKey.isNotBlank()) {
                                viewModel.sendNamedKey(customKey.trim())
                                customKey = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Send") }
                }
            }

            // Navigation & Ergonomic Arrow D-Pad
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("KEYS & NAVIGATION", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Esc", "Tab", "Backspace", "Enter", "Home", "End", "PageUp", "PageDown", "Delete").forEach { k ->
                        KeycapButton(label = k) { viewModel.sendNamedKey(k) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeycapButton("←", modifier = Modifier.weight(1f)) { viewModel.sendNamedKey("left") }
                    KeycapButton("↑", modifier = Modifier.weight(1f)) { viewModel.sendNamedKey("up") }
                    KeycapButton("↓", modifier = Modifier.weight(1f)) { viewModel.sendNamedKey("down") }
                    KeycapButton("→", modifier = Modifier.weight(1f)) { viewModel.sendNamedKey("right") }
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (1..12).forEach { num ->
                        KeycapButton("F$num") { viewModel.sendNamedKey("f$num") }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun KeycapButton(
    label: String,
    selected: Boolean = false,
    accent: Boolean = false,
    isDanger: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = NexusTheme.colors
    val haptics = rememberHapticTrigger()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "keycap_scale",
    )

    val bgTarget = when {
        selected -> colors.primaryAccent
        isDanger -> colors.danger.copy(alpha = 0.20f)
        accent -> colors.tertiaryAccent.copy(alpha = 0.20f)
        pressed -> colors.primaryAccent.copy(alpha = 0.25f)
        else -> colors.elevatedSurface
    }
    val bgColor by animateColorAsState(bgTarget, label = "keycap_bg")
    val fgColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        isDanger -> colors.danger
        accent -> colors.tertiaryAccent
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics()
                onClick()
            },
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
            )
        }
    }
}
