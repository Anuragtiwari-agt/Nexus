package com.nexusremote.features.media_control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.theme.NexusTheme

@Composable
fun MediaControlScreen(
    viewModel: MediaControlViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Media Controller",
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            error?.let { NexusErrorBanner(message = it) }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("PLAYBACK TRANSPORT", style = MaterialTheme.typography.labelMedium, color = NexusTheme.colors.secondaryText)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_PREV_TRACK) },
                        modifier = Modifier.size(60.dp),
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", modifier = Modifier.size(30.dp))
                    }
                    Button(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_PLAY_PAUSE) },
                        modifier = Modifier.size(76.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play / Pause", modifier = Modifier.size(36.dp))
                    }
                    FilledTonalIconButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_NEXT_TRACK) },
                        modifier = Modifier.size(60.dp),
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next Track", modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_STOP) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Text("  Stop Playback")
                }
            }

            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Text("SYSTEM AUDIO VOLUME", style = MaterialTheme.typography.labelMedium, color = NexusTheme.colors.secondaryText)
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_DOWN, steps = 2) },
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down")
                        Text("  -Vol")
                    }
                    OutlinedButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_MUTE) },
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute / Unmute")
                        Text("  Mute")
                    }
                    Button(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_UP, steps = 2) },
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up")
                        Text("  +Vol")
                    }
                }
            }
        }
    }
}
