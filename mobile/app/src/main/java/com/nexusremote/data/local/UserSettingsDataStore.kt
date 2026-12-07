package com.nexusremote.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexusremote.domain.models.AccentPreset
import com.nexusremote.domain.models.ThemeMode
import com.nexusremote.domain.models.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.nexusDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_preferences")

@Singleton
class UserSettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val DEFAULT_COMPUTER_ID = stringPreferencesKey("default_computer_id")
        val MOUSE_SENSITIVITY = floatPreferencesKey("mouse_sensitivity")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SCREEN_QUALITY = intPreferencesKey("screen_quality")
        val SCREEN_MAX_WIDTH = intPreferencesKey("screen_max_width")
        val SCREEN_FRAME_RATE = intPreferencesKey("screen_frame_rate")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val SESSION_TIMEOUT_MIN = intPreferencesKey("session_timeout_min")
        val KEEP_FOREGROUND_SESSION = booleanPreferencesKey("keep_foreground_session")
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexusDataStore.data.map { prefs ->
        val legacyDark = prefs[Keys.DARK_THEME] ?: true
        val mode = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: if (legacyDark) ThemeMode.DARK else ThemeMode.LIGHT

        val accent = prefs[Keys.ACCENT_PRESET]?.let {
            runCatching { AccentPreset.valueOf(it) }.getOrNull()
        } ?: AccentPreset.SKY

        UserPreferences(
            darkTheme = mode == ThemeMode.DARK,
            themeMode = mode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            accentPreset = accent,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            defaultComputerId = prefs[Keys.DEFAULT_COMPUTER_ID],
            mouseSensitivity = prefs[Keys.MOUSE_SENSITIVITY] ?: 1.5f,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            screenQuality = prefs[Keys.SCREEN_QUALITY] ?: 70,
            screenMaxWidth = prefs[Keys.SCREEN_MAX_WIDTH] ?: 1280,
            screenFrameRate = prefs[Keys.SCREEN_FRAME_RATE] ?: 10,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            sessionTimeoutMinutes = prefs[Keys.SESSION_TIMEOUT_MIN] ?: 30,
            keepForegroundSession = prefs[Keys.KEEP_FOREGROUND_SESSION] ?: true,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.nexusDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateDarkTheme(dark: Boolean) {
        updateThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.nexusDataStore.edit {
            it[Keys.THEME_MODE] = mode.name
            it[Keys.DARK_THEME] = mode == ThemeMode.DARK
        }
    }

    suspend fun updateDynamicColor(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun updateAccentPreset(preset: AccentPreset) {
        context.nexusDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun updateAutoReconnect(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun updateDefaultComputer(id: String?) {
        context.nexusDataStore.edit {
            if (id == null) it.remove(Keys.DEFAULT_COMPUTER_ID) else it[Keys.DEFAULT_COMPUTER_ID] = id
        }
    }

    suspend fun updateMouseSensitivity(sensitivity: Float) {
        context.nexusDataStore.edit { it[Keys.MOUSE_SENSITIVITY] = sensitivity.coerceIn(0.4f, 4.0f) }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun updateScreenQuality(quality: Int, maxWidth: Int) {
        context.nexusDataStore.edit {
            it[Keys.SCREEN_QUALITY] = quality.coerceIn(20, 95)
            it[Keys.SCREEN_MAX_WIDTH] = maxWidth.coerceIn(480, 1920)
        }
    }

    suspend fun updateScreenFrameRate(fps: Int) {
        context.nexusDataStore.edit { it[Keys.SCREEN_FRAME_RATE] = fps.coerceIn(2, 20) }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateBiometricLock(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun updateSessionTimeout(minutes: Int) {
        context.nexusDataStore.edit { it[Keys.SESSION_TIMEOUT_MIN] = minutes.coerceIn(5, 240) }
    }

    suspend fun updateKeepForegroundSession(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.KEEP_FOREGROUND_SESSION] = enabled }
    }

    suspend fun clearAllCachePreferences() {
        context.nexusDataStore.edit { prefs ->
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
        }
    }
}
