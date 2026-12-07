package com.nexusremote.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.models.AccentPreset
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.models.ThemeMode
import com.nexusremote.domain.models.UserPreferences
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.network.webrtc.RemoteInternetSignaling
import com.nexusremote.security.authentication.BiometricAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: UserSettingsDataStore,
    private val pairingRepo: PairingRepository,
    private val sessionRepo: RemoteSessionRepository,
    private val biometricAuthManager: BiometricAuthManager,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val pairedComputers: StateFlow<List<PairedComputer>> = pairingRepo.observePairedComputers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val biometricSupported: Boolean get() = biometricAuthManager.canAuthenticate()

    val remoteInternetNotice: String = object : RemoteInternetSignaling {}.connectionCapabilityNotice()

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateDynamicColor(enabled) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { settingsDataStore.updateAccentPreset(preset) }
    fun setAutoReconnect(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateAutoReconnect(enabled) }
    fun setDefaultComputer(id: String?) = viewModelScope.launch { settingsDataStore.updateDefaultComputer(id) }
    fun setMouseSensitivity(v: Float) = viewModelScope.launch { settingsDataStore.updateMouseSensitivity(v) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateHapticFeedback(enabled) }
    fun setScreenQuality(q: Int, maxW: Int) = viewModelScope.launch { settingsDataStore.updateScreenQuality(q, maxW) }
    fun setScreenFrameRate(fps: Int) = viewModelScope.launch { settingsDataStore.updateScreenFrameRate(fps) }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateNotificationsEnabled(enabled) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateBiometricLock(enabled) }
    fun setSessionTimeout(min: Int) = viewModelScope.launch { settingsDataStore.updateSessionTimeout(min) }
    fun setKeepForeground(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateKeepForegroundSession(enabled) }

    fun clearLocalCache() = viewModelScope.launch {
        sessionRepo.clearActivityLogs()
        settingsDataStore.clearAllCachePreferences()
    }
}
