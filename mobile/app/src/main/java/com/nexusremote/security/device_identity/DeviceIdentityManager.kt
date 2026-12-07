package com.nexusremote.security.device_identity

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.nexusremote.core.utils.Sha256Utils
import com.nexusremote.security.secure_storage.SecureCredentialStore
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceIdentityManager @Inject constructor(
    private val credentialStore: SecureCredentialStore,
) {
    private val keyAlias = "nexus_remote_mobile_identity_ec"

    @Synchronized
    fun getOrCreatePublicKeyPem(): String {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.PrivateKeyEntry
        val publicKeyBytes = if (entry != null) {
            entry.certificate.publicKey.encoded
        } else {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair().public.encoded
        }
        val base64 = Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP)
        val chunked = base64.chunked(64).joinToString("\n")
        return "-----BEGIN PUBLIC KEY-----\n$chunked\n-----END PUBLIC KEY-----"
    }

    @Synchronized
    fun getOrCreateClientId(): String {
        credentialStore.getClientId()?.let { return it }
        val pem = getOrCreatePublicKeyPem()
        val id = Sha256Utils.sha256Hex(pem.toByteArray(Charsets.UTF_8))
        credentialStore.saveClientId(id)
        return id
    }

    fun getDeviceDisplayName(): String {
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
    }
}
