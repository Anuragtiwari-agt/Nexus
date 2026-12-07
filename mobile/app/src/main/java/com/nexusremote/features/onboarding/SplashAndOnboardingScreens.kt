package com.nexusremote.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.theme.NexusTheme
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

    LaunchedEffect(dest) {
        when (dest) {
            SplashDestination.Onboarding -> onNavigateOnboarding()
            SplashDestination.DeviceSelection -> onNavigateDeviceSelection()
            SplashDestination.Pending -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Devices,
                    contentDescription = "NEXUS Remote",
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NEXUS REMOTE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Encrypted Windows Host Controller",
                style = MaterialTheme.typography.bodyMedium,
                color = NexusTheme.colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary,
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
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "NEXUS REMOTE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Control Your Windows PC Safely",
                style = MaterialTheme.typography.headlineLarge,
            )
        }

        NexusCard(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = current.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = current.title, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = current.description,
                style = MaterialTheme.typography.bodyLarge,
                color = NexusTheme.colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .width(if (idx == pageIndex) 24.dp else 8.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == pageIndex) MaterialTheme.colorScheme.primary
                                else NexusTheme.colors.subtleDivider,
                            ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pageIndex < pages.lastIndex) {
                Button(
                    onClick = { pageIndex++ },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Next (${pageIndex + 1}/${pages.size})")
                }
            } else {
                Button(
                    onClick = { viewModel.markOnboardingDone(onPairComputer) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Scan QR / Add Computer")
                }
            }
            OutlinedButton(
                onClick = { viewModel.markOnboardingDone(onConnectExisting) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Connect Existing Computer")
            }
        }
    }
}
