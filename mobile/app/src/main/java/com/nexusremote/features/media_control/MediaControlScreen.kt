package com.nexusremote.features.media_control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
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
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassStatusIndicator
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.theme.GlassTheme

@Composable
fun MediaControlScreen(
    viewModel: MediaControlViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Media Controller",
            subtitle = "Windows Transport & Audio",
            onBack = onBack,
            actions = { GlassStatusIndicator(state = connState) },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            error?.let { NexusErrorBanner(message = it) }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.PRIMARY,
                accentGlow = tokens.purpleAccent,
            ) {
                Text("PLAYBACK TRANSPORT", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconCapsule(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_PREV_TRACK) },
                        modifier = Modifier.size(58.dp),
                    )
                    GlassButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_PLAY_PAUSE) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(76.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play / Pause", modifier = Modifier.size(36.dp), tint = tokens.primaryAccent)
                    }
                    GlassIconCapsule(
                        icon = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_NEXT_TRACK) },
                        modifier = Modifier.size(58.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                GlassButton(
                    onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_STOP) },
                    variant = GlassButtonVariant.OUTLINE,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Text("  Stop Playback")
                }
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.primaryAccent,
            ) {
                Text("SYSTEM AUDIO VOLUME", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_DOWN, steps = 2) },
                        variant = GlassButtonVariant.OUTLINE,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down")
                        Text("  -Vol")
                    }
                    GlassButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_MUTE) },
                        variant = GlassButtonVariant.OUTLINE,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute / Unmute")
                        Text("  Mute")
                    }
                    GlassButton(
                        onClick = { viewModel.sendMedia(ProtocolConstants.ACTION_MEDIA_VOLUME_UP, steps = 2) },
                        variant = GlassButtonVariant.PRIMARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up")
                        Text("  +Vol")
                    }
                }
            }
        }
    }
}
