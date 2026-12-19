package com.nexusremote.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.repositories.PairingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SplashDestination {
    data object Pending : SplashDestination()
    data object Onboarding : SplashDestination()
    data object DeviceSelection : SplashDestination()
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val settingsDataStore: UserSettingsDataStore,
    private val pairingRepository: PairingRepository,
) : ViewModel() {
    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Pending)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            delay(500)
            val prefs = settingsDataStore.preferencesFlow.first()
            val computers = pairingRepository.getPairedComputers()
            _destination.value = if (!prefs.onboardingCompleted && computers.isEmpty()) {
                SplashDestination.Onboarding
            } else {
                SplashDestination.DeviceSelection
            }
        }
    }

    fun markOnboardingDone(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsDataStore.setOnboardingCompleted(true)
            onDone()
        }
    }
}

@Composable
fun SplashScreen(
    viewModel: SplashViewModel = hiltViewModel(),
    onNavigateOnboarding: () -> Unit,
    onNavigateDeviceSelection: () -> Unit,
) {
    val dest by viewModel.destination.collectAsState()
    val tokens = GlassTheme.tokens

    LaunchedEffect(dest) {
        when (dest) {
            SplashDestination.Onboarding -> onNavigateOnboarding()
            SplashDestination.DeviceSelection -> onNavigateDeviceSelection()
            SplashDestination.Pending -> Unit
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tokens.primaryAccent.copy(alpha = 0.36f), Color.Transparent),
                            ),
                            radius = size.maxDimension * 0.9f,
                        )
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                tokens.primaryAccent.copy(alpha = 0.28f),
                                tokens.purpleAccent.copy(alpha = 0.20f),
                            ),
                        ),
                    )
                    .border(1.dp, tokens.primaryAccent.copy(alpha = 0.50f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Devices,
                    contentDescription = "NEXUS Remote",
                    modifier = Modifier.size(44.dp),
                    tint = tokens.primaryAccent,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "NEXUS REMOTE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Encrypted Windows Host Controller",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = tokens.primaryAccent,
            )
        }
    }
}

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String,
)

@Composable
fun OnboardingScreen(
    viewModel: SplashViewModel = hiltViewModel(),
    onPairComputer: () -> Unit,
    onConnectExisting: () -> Unit,
) {
    val tokens = GlassTheme.tokens
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Default.Lock,
                title = "Zero-Trust Local Security",
                description = "Every connection uses TLS 1.3 with SHA-256 certificate pinning, hardware Keystore credentials, and explicit desktop approval.",
            ),
            OnboardingPage(
                icon = Icons.Default.QrCodeScanner,
                title = "Instant QR & PIN Pairing",
                description = "Open NEXUS Remote on your Windows PC, navigate to Device Pairing, and scan the temporary QR code to authorize this phone.",
            ),
            OnboardingPage(
                icon = Icons.Default.Speed,
                title = "Full Remote Workstation Control",
                description = "Touchpad mouse, Unicode keyboard, live screen view, sandboxed file transfers, app launcher, media, and safe power actions.",
            ),
        )
    }
    var pageIndex by remember { mutableIntStateOf(0) }
    val current = pages[pageIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NEXUS REMOTE",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.primaryAccent,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Control Your Windows PC Safely",
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.textPrimary,
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = GlassTier.PRIMARY,
            accentGlow = tokens.primaryAccent,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(tokens.primaryAccent.copy(alpha = 0.18f))
                    .border(1.dp, tokens.primaryAccent.copy(alpha = 0.42f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = current.icon,
                    contentDescription = null,
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = current.title, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = current.description,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .width(if (idx == pageIndex) 26.dp else 8.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == pageIndex) tokens.primaryAccent
                                else tokens.borderSubtle,
                            ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pageIndex < pages.lastIndex) {
                GlassButton(
                    onClick = { pageIndex++ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("Next (${pageIndex + 1}/${pages.size})", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                GlassButton(
                    onClick = { viewModel.markOnboardingDone(onPairComputer) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("Scan QR / Add Computer", style = MaterialTheme.typography.titleMedium)
                }
            }
            GlassButton(
                onClick = { viewModel.markOnboardingDone(onConnectExisting) },
                variant = GlassButtonVariant.OUTLINE,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Connect Existing Computer", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
