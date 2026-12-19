package com.nexusremote

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.navigation.NexusNavHost
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.NexusGlassBackground
import com.nexusremote.core.theme.NexusRemoteTheme
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.security.authentication.BiometricAuthManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var settingsDataStore: UserSettingsDataStore

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialPrefs = runBlocking { settingsDataStore.preferencesFlow.first() }
        val requiresLock = initialPrefs.biometricLockEnabled && biometricAuthManager.canAuthenticate()

        setContent {
            val prefs by settingsDataStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = initialPrefs)
            var unlocked by remember { mutableStateOf(!requiresLock) }
            var authError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(requiresLock) {
                if (requiresLock && !unlocked) {
                    biometricAuthManager.promptUnlock(
                        activity = this@MainActivity,
                        onSuccess = { unlocked = true },
                        onError = { authError = it },
                    )
                }
            }

            NexusRemoteTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor,
                accentPreset = prefs.accentPreset,
                hapticEnabled = prefs.hapticFeedback,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                ) {
                    if (!unlocked) {
                        NexusGlassBackground {
                            val tokens = GlassTheme.tokens
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    tier = GlassTier.PRIMARY,
                                    accentGlow = tokens.primaryAccent,
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            tokens.primaryAccent.copy(alpha = 0.25f),
                                                            tokens.purpleAccent.copy(alpha = 0.16f),
                                                        ),
                                                    ),
                                                )
                                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Fingerprint,
                                                contentDescription = null,
                                                tint = tokens.primaryAccent,
                                                modifier = Modifier.size(40.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(18.dp))
                                        Text(
                                            text = "NEXUS Remote Locked",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.textPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = authError ?: "Authenticate to unlock mobile controller",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.textSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(22.dp))
                                        GlassButton(
                                            onClick = {
                                                authError = null
                                                biometricAuthManager.promptUnlock(
                                                    activity = this@MainActivity,
                                                    onSuccess = { unlocked = true },
                                                    onError = { authError = it },
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("Unlock with Biometrics", style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        NexusNavHost()
                    }
                }
            }
        }
    }
}
