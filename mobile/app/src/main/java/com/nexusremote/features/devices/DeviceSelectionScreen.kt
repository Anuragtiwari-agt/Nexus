package com.nexusremote.features.devices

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassDeviceCard
import com.nexusremote.core.components.GlassDialog
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.PairedComputer

@Composable
fun DeviceSelectionScreen(
    title: String = "Devices",
    onBack: (() -> Unit)? = null,
    viewModel: DevicesViewModel = hiltViewModel(),
    onAddComputer: () -> Unit,
    onOpenDashboard: () -> Unit,
) {
    val computers by viewModel.pairedComputers.collectAsStateWithLifecycle()
    val discovered by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val connError by viewModel.connectionError.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current

    var renamingComputer by remember { mutableStateOf<PairedComputer?>(null) }
    var forgettingComputer by remember { mutableStateOf<PairedComputer?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassFloatingToolbar(
                title = title,
                subtitle = "${computers.size} paired • LAN Discovery active",
                onBack = onBack,
                actions = { GlassStatusIndicator(state = connState) },
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(modifier = Modifier.height(2.dp)) }

                if (connError != null) {
                    item {
                        NexusErrorBanner(
                            message = connError!!,
                            onRetry = { viewModel.clearError() },
                        )
                    }
                }

                item {
                    Text(
                        text = "PAIRED WORKSTATIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                    )
                }

                if (computers.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.PRIMARY,
                            accentGlow = tokens.primaryAccent,
                        ) {
                            EmptyState(
                                title = "No Paired Computers",
                                subtitle = "Open NEXUS Remote Desktop -> Device Pairing and tap 'Pair PC' to scan QR code.",
                                icon = Icons.Default.Computer,
                                actionLabel = "Pair New Device",
                                onAction = onAddComputer,
                            )
                        }
                    }
                } else {
                    items(computers, key = { it.id }) { pc ->
                        val isThisConnected = connState is ConnectionState.Connected &&
                            (connState as ConnectionState.Connected).computerId == pc.id
                        GlassDeviceCard(
                            computer = pc,
                            isConnected = isThisConnected,
                            onConnect = { viewModel.connect(pc.id, onSuccess = onOpenDashboard) },
                            onDisconnect = { viewModel.disconnect() },
                            onRename = { renamingComputer = pc },
                            onForget = { forgettingComputer = pc },
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WifiFind, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DISCOVERED ON LOCAL WI-FI (mDNS)",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                        )
                    }
                }

                if (discovered.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.SUBTLE,
                        ) {
                            Text(
                                "Browsing _nexus-remote._tcp. on local subnet. Keep both devices on the same Wi-Fi network.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                            )
                        }
                    }
                } else {
                    items(discovered, key = { "${it.hostIp}:${it.port}" }) { host ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.SECONDARY,
                            accentGlow = tokens.secondaryAccent,
                            onClick = { viewModel.pairDiscoveredHost(host, onAddComputer) },
                        ) {
                            Text(host.hostname, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            Text(
                                "${host.hostIp}:${host.port} • Agent v${host.agentVersion}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Tap to pair immediately with 6-digit PIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.primaryAccent,
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(bottomClearance + 72.dp)) }
            }
        }

        // Floating Liquid Glass Add / Pair FAB
        GlassButton(
            onClick = onAddComputer,
            variant = GlassButtonVariant.PRIMARY,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomClearance),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Pair New Computer", modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pair PC", style = MaterialTheme.typography.labelMedium)
        }
    }

    renamingComputer?.let { pc ->
        var newName by remember(pc.id) { mutableStateOf(pc.displayName) }
        GlassDialog(
            onDismissRequest = { renamingComputer = null },
            title = "Rename Computer",
            content = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Display Name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                GlassButton(onClick = {
                    viewModel.rename(pc.id, newName)
                    renamingComputer = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingComputer = null }) { Text("Cancel", color = tokens.textSecondary) }
            },
        )
    }

    forgettingComputer?.let { pc ->
        PowerConfirmationDialog(
            title = "Forget ${pc.displayName}?",
            message = "Removes stored credentials from Android Keystore. To revoke host-side trust too, revoke the device in NEXUS Desktop.",
            confirmLabel = "Forget",
            isDestructive = true,
            onConfirm = {
                viewModel.forget(pc.id)
                forgettingComputer = null
            },
            onDismiss = { forgettingComputer = null },
        )
    }
}
