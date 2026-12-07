# NEXUS Remote Android — Security Guide
**Document:** `mobile/documentation/SECURITY_GUIDE.md`

---

## 1. TLS Pinning & Network Protection
- **No Cleartext Traffic:** `android:usesCleartextTraffic="false"` is enforced in `AndroidManifest.xml`.
- **TLS Versions:** OkHttp restricts connections to `TLSv1.3` and `TLSv1.2`.
- **Certificate Fingerprint Pinning:** Every paired host binds its exact leaf X.509 SHA-256 digest into `PinnedFingerprintTrustManager`. Mismatched certificates throw `CertificateException` immediately and block connection.
- **TOFU Discovery:** When manually probing an un-paired host, Android captures the certificate SHA-256 fingerprint and shows it to the user so it can be visually matched against the NEXUS Desktop UI before storing.

## 2. Credential & Key Storage
- **Android Keystore Identity:** An ECDSA P-256 keypair (`nexus_remote_mobile_identity_ec`) is created in hardware-backed Android Keystore; `client_id` is the SHA-256 hex digest of its exported X.509 public key PEM.
- **Secret Tokens:** `device_secret` and pinned host fingerprints are stored strictly in `EncryptedSharedPreferences` encrypted via `MasterKey.KeyScheme.AES256_GCM`.
- **Backup Hardening:** `android:allowBackup="false"` prevents ADB/cloud backups of app data.

## 3. App Access Control & Safe Operations
- **Biometric App Unlock:** Optional `BiometricPrompt` gates entry to `MainActivity` separately from PC WebSocket authentication.
- **2-Step Destructive Power Flow:** `Shutdown` and `Restart` require a 15s single-use `challenge_token` and explicit modal confirmation displaying the target PC hostname.
- **Explicit Clipboard Sync:** Never syncs automatically in the background; requires explicit button taps with visible privacy notice.
- **Log Redaction:** `HttpLoggingInterceptor` explicitly redacts `X-Auth-Token` and `Authorization` headers in Debug builds and is set to `NONE` in Release builds.
