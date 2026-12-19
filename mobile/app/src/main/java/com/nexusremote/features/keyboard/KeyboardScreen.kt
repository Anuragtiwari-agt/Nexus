package com.nexusremote.features.keyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.rememberHapticTrigger
import com.nexusremote.core.theme.GlassTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardScreen(
    viewModel: KeyboardViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val modifiers by viewModel.activeModifiers.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens

    var inputBuffer by remember { mutableStateOf("") }
    var customKey by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Virtual Keyboard",
            subtitle = "Unicode & Windows Shortcuts",
            onBack = onBack,
            actions = { GlassStatusIndicator(state = connState) },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            feedback?.let { ErrorState(message = it, onRetry = { viewModel.clearFeedback() }) }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.purpleAccent,
            ) {
                Text("WINDOWS SHORTCUTS", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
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

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.PRIMARY,
                accentGlow = tokens.primaryAccent,
            ) {
                Text("TEXT INPUT", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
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
                    GlassButton(
                        onClick = {
                            viewModel.sendTypedText(inputBuffer, sendEnter = false)
                            inputBuffer = ""
                        },
                        enabled = inputBuffer.isNotEmpty(),
                        variant = GlassButtonVariant.OUTLINE,
                        modifier = Modifier.weight(1f),
                    ) { Text("Send Text") }
                    GlassButton(
                        onClick = {
                            viewModel.sendTypedText(inputBuffer, sendEnter = true)
                            inputBuffer = ""
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Send + Enter") }
                }
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
            ) {
                Text("MODIFIERS & CUSTOM KEY", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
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
                    GlassButton(
                        onClick = {
                            if (customKey.isNotBlank()) {
                                viewModel.sendNamedKey(customKey.trim())
                                customKey = ""
                            }
                        },
                    ) { Text("Send") }
                }
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
            ) {
                Text("KEYS & NAVIGATION", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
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
    val tokens = GlassTheme.tokens
    val haptics = rememberHapticTrigger()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !tokens.reduceMotion) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "keycap_scale",
    )

    val bgTarget = when {
        selected -> tokens.primaryAccent.copy(alpha = 0.34f)
        isDanger -> tokens.error.copy(alpha = 0.20f)
        accent -> tokens.purpleAccent.copy(alpha = 0.22f)
        pressed -> tokens.glassHighlight
        else -> tokens.subtleGlass
    }
    val borderColor = when {
        selected -> tokens.primaryAccent.copy(alpha = 0.72f)
        isDanger -> tokens.error.copy(alpha = 0.45f)
        accent -> tokens.purpleAccent.copy(alpha = 0.45f)
        else -> tokens.borderSubtle
    }
    val bgColor by animateColorAsState(bgTarget, label = "keycap_bg")
    val fgColor = when {
        selected -> tokens.textPrimary
        isDanger -> tokens.error
        accent -> tokens.purpleAccent
        else -> tokens.textPrimary
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
