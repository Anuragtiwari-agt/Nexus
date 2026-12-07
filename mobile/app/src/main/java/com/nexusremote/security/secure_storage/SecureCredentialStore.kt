package com.nexusremote.security.secure_storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureCredentialStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "nexus_secure_credentials",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun saveDeviceSecret(computerId: String, secret: String) {
        prefs.edit().putString("secret_$computerId", secret).apply()
    }

    fun getDeviceSecret(computerId: String): String? {
        return prefs.getString("secret_$computerId", null)
    }

    fun savePinnedFingerprint(computerId: String, fingerprintSha256: String) {
        prefs.edit().putString("fps_$computerId", fingerprintSha256).apply()
    }

    fun getPinnedFingerprint(computerId: String): String? {
        return prefs.getString("fps_$computerId", null)
    }

    fun saveClientId(clientId: String) {
        prefs.edit().putString("mobile_client_id", clientId).apply()
    }

    fun getClientId(): String? {
        return prefs.getString("mobile_client_id", null)
    }

    fun removeComputerCredentials(computerId: String) {
        prefs.edit()
            .remove("secret_$computerId")
            .remove("fps_$computerId")
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
