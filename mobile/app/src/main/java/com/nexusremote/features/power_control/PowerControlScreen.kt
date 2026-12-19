package com.nexusremote.features.power_control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusConfirmDialog
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.domain.models.ConnectionState

@Composable
fun PowerControlScreen(
    viewModel: PowerControlViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens
    val targetPcName = (connState as? ConnectionState.Connected)?.computerName ?: "No PC Connected"
    val isConnected = connState is ConnectionState.Connected

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Power Management",
            subtitle = "Challenge-Verified Workstation Power",
            onBack = onBack,
            actions = { GlassStatusIndicator(state = connState) },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.PRIMARY,
                accentGlow = tokens.primaryAccent,
            ) {
                Text("TARGET WORKSTATION", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(targetPcName, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Destructive commands use a 15-second single-use challenge handshake verified by the host.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }

            when (val s = uiState) {
                is PowerUiState.Executing -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = tokens.primaryAccent)
                    Text(s.action, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                }
                is PowerUiState.ResultMessage -> {
                    if (s.isError) {
                        NexusErrorBanner(message = s.message, onRetry = { viewModel.dismissDialog() })
                    } else {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.SECONDARY,
                            accentGlow = tokens.success,
                        ) {
                            Text(s.message, color = tokens.success, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton(
                    onClick = { viewModel.lockWorkstation() },
                    enabled = isConnected,
                    variant = GlassButtonVariant.PRIMARY,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Text("  Lock PC")
                }
                GlassButton(
                    onClick = { viewModel.sleepWorkstation() },
                    enabled = isConnected,
                    variant = GlassButtonVariant.OUTLINE,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Default.Bedtime, contentDescription = null)
                    Text("  Sleep")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton(
                    onClick = { viewModel.requestDestructivePower("restart") },
                    enabled = isConnected,
                    variant = GlassButtonVariant.PRIMARY,
                    accentColor = tokens.warning,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Text("  Restart")
                }
                GlassButton(
                    onClick = { viewModel.requestDestructivePower("shutdown") },
                    enabled = isConnected,
                    variant = GlassButtonVariant.DESTRUCTIVE,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                    Text("  Shutdown")
                }
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SUBTLE,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = tokens.textMuted)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Log Off Windows User", style = MaterialTheme.typography.titleMedium, color = tokens.textSecondary)
                        Text(
                            "Unsupported by Desktop Agent v1.0.0 (`power.logoff` is not exposed in bootstrap.py).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textMuted,
                        )
                    }
                }
            }
        }
    }

    val challenge = uiState as? PowerUiState.ChallengePending
    if (challenge != null) {
        NexusConfirmDialog(
            title = "Confirm ${challenge.operation.uppercase()} on ${challenge.pcName}",
            message = "This will immediately ${challenge.operation} '${challenge.pcName}'.\n\nChallenge expires in ${challenge.remainingSeconds}s.",
            confirmLabel = "Confirm ${challenge.operation.replaceFirstChar { it.uppercase() }}",
            isDestructive = true,
            onConfirm = { viewModel.confirmChallenge(challenge.operation, challenge.token) },
            onDismiss = { viewModel.dismissDialog() },
        )
    }
}
