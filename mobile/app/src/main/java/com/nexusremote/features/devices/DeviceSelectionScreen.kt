package com.nexusremote.features.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.DeviceCard
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.theme.NexusTheme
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
    val colors = NexusTheme.colors

    var renamingComputer by remember { mutableStateOf<PairedComputer?>(null) }
    var forgettingComputer by remember { mutableStateOf<PairedComputer?>(null) }

    Scaffold(
        topBar = {
            NexusTopBar(
                title = title,
                subtitle = "${computers.size} paired • LAN Discovery active",
                onBack = onBack,
                actions = { ConnectionStatusIndicator(state = connState, modifier = Modifier.padding(end = 12.dp)) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddComputer,
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Pair New Computer")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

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
                    color = colors.secondaryText,
                )
            }

            if (computers.isEmpty()) {
                item {
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyState(
                            title = "No Paired Computers",
                            subtitle = "Open NEXUS Remote Desktop -> Device Pairing and tap '+' to scan QR code.",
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
                    DeviceCard(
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
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WifiFind, contentDescription = null, tint = colors.primaryAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DISCOVERED ON LOCAL WI-FI (mDNS)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                    )
                }
            }

            if (discovered.isEmpty()) {
                item {
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Browsing _nexus-remote._tcp. on local subnet. Keep both devices on the same Wi-Fi network.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                items(discovered, key = { "${it.hostIp}:${it.port}" }) { host ->
                    NexusCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.pairDiscoveredHost(host, onAddComputer) },
                    ) {
                        Text(host.hostname, style = MaterialTheme.typography.titleMedium)
                        Text("${host.hostIp}:${host.port} • Agent v${host.agentVersion}", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                        Text("Tap to pair immediately with 6-digit PIN", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }

    renamingComputer?.let { pc ->
        var newName by remember(pc.id) { mutableStateOf(pc.displayName) }
        AlertDialog(
            onDismissRequest = { renamingComputer = null },
            containerColor = colors.elevatedSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Rename Computer") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true, label = { Text("Display Name") })
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.rename(pc.id, newName)
                    renamingComputer = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingComputer = null }) { Text("Cancel") } },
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
