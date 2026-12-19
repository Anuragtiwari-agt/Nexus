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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.theme.GlassTheme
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
    val tokens = GlassTheme.tokens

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

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Host RBAC Permissions",
            subtitle = "Zero-Trust Device Scopes",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassTier.PRIMARY) {
                    Text(
                        if (connState is ConnectionState.Connected) {
                            "Active permissions enforced by Windows Desktop Agent for ${(connState as ConnectionState.Connected).computerName}:"
                        } else {
                            "Connect to a Windows PC to inspect its active RBAC permission grants."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                    )
                }
            }

            items(allScopes) { (scope, desc) ->
                val isGranted = granted.contains(scope)
                val tint = if (isGranted) tokens.success else tokens.textMuted
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = GlassTier.SECONDARY,
                    accentGlow = if (isGranted) tokens.success else null,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = tint,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(scope.uppercase(), style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                        }
                        Text(
                            text = if (isGranted) "GRANTED" else "LOCKED",
                            style = MaterialTheme.typography.labelMedium,
                            color = tint,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
