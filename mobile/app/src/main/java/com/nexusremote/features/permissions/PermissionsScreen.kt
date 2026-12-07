package com.nexusremote.features.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    sessionRepo: RemoteSessionRepository,
) : ViewModel() {
    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState
}

@Composable
fun PermissionsScreen(
    viewModel: PermissionsViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val granted = (connState as? ConnectionState.Connected)?.grantedPermissions ?: emptySet()

    val allScopes = listOf(
        ProtocolConstants.SCOPE_SYSTEM to "System hardware telemetry (`system.get_metrics`)",
        ProtocolConstants.SCOPE_INPUT to "Remote mouse & keyboard injection (`input.*`)",
        ProtocolConstants.SCOPE_FILES to "Sandboxed folder browsing & file transfer (`file.*`)",
        ProtocolConstants.SCOPE_APPS to "Window management & approved launcher (`app.*`)",
        ProtocolConstants.SCOPE_POWER to "Lock, Sleep & challenge Shutdown/Restart (`power.*`)",
        ProtocolConstants.SCOPE_MEDIA to "Master volume & media keys (`media.*`)",
        ProtocolConstants.SCOPE_CLIPBOARD to "Explicit clipboard read/write (`clipboard.*`)",
        ProtocolConstants.SCOPE_SCREEN to "Live screen frame capture (`screen.capture_frame`)",
    )

    Scaffold(
        topBar = { NexusTopBar(title = "Host RBAC Permissions", onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                NexusCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (connState is ConnectionState.Connected) {
                            "Active permissions enforced by Windows Desktop Agent for ${(connState as ConnectionState.Connected).computerName}:"
                        } else {
                            "Connect to a Windows PC to inspect its active RBAC permission grants."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexusTheme.colors.secondaryText,
                    )
                }
            }

            items(allScopes) { (scope, desc) ->
                val isGranted = granted.contains(scope)
                NexusCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isGranted) NexusTheme.colors.success else NexusTheme.colors.secondaryText,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(scope.uppercase(), style = MaterialTheme.typography.titleMedium)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
                        }
                        Text(
                            text = if (isGranted) "GRANTED" else "LOCKED",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isGranted) NexusTheme.colors.success else NexusTheme.colors.secondaryText,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
