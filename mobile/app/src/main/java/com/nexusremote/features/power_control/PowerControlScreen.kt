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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.ConnectionStatusPill
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusConfirmDialog
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.domain.models.ConnectionState

@Composable
fun PowerControlScreen(
    viewModel: PowerControlViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val targetPcName = (connState as? ConnectionState.Connected)?.computerName ?: "No PC Connected"
    val isConnected = connState is ConnectionState.Connected

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Power Management",
                onBack = onBack,
                actions = { ConnectionStatusPill(state = connState, modifier = Modifier.padding(end = 12.dp)) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("TARGET WORKSTATION", style = MaterialTheme.typography.labelMedium, color = NexusTheme.colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text(targetPcName, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Destructive commands use a 15-second single-use challenge handshake verified by the host.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexusTheme.colors.secondaryText,
                )
            }

            when (val s = uiState) {
                is PowerUiState.Executing -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(s.action, style = MaterialTheme.typography.bodyMedium)
                }
                is PowerUiState.ResultMessage -> {
                    if (s.isError) {
                        NexusErrorBanner(message = s.message, onRetry = { viewModel.dismissDialog() })
                    } else {
                        NexusCard(modifier = Modifier.fillMaxWidth()) {
                            Text(s.message, color = NexusTheme.colors.success, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.lockWorkstation() },
                    enabled = isConnected,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Text("  Lock PC")
                }
                OutlinedButton(
                    onClick = { viewModel.sleepWorkstation() },
                    enabled = isConnected,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Default.Bedtime, contentDescription = null)
                    Text("  Sleep")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.requestDestructivePower("restart") },
                    enabled = isConnected,
                    colors = ButtonDefaults.buttonColors(containerColor = NexusTheme.colors.warning),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Text("  Restart")
                }
                Button(
                    onClick = { viewModel.requestDestructivePower("shutdown") },
                    enabled = isConnected,
                    colors = ButtonDefaults.buttonColors(containerColor = NexusTheme.colors.danger),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                    Text("  Shutdown")
                }
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = NexusTheme.colors.secondaryText)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Log Off Windows User", style = MaterialTheme.typography.titleMedium, color = NexusTheme.colors.secondaryText)
                        Text(
                            "Unsupported by Desktop Agent v1.0.0 (`power.logoff` is not exposed in bootstrap.py).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NexusTheme.colors.secondaryText,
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
