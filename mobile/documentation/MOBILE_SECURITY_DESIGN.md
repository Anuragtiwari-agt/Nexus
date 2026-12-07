# NEXUS Remote — Android Mobile Security Design
**Document:** `mobile/documentation/MOBILE_SECURITY_DESIGN.md`  
**Version:** 1.0.0

---

## 1. Security Architecture Summary

The Android client mirrors the Zero-Implicit-Trust philosophy of the Windows Host Agent across transport, identity, storage, app access, and runtime execution.

---

## 2. Controls by Layer

### 2.1 Transport Security & Certificate Pinning
- **TLS Version:** Enforce TLS 1.2+ (prefer TLS 1.3) on OkHttp `ConnectionSpec`.
- **Certificate Fingerprint Pinning:** Self-signed desktop certificates cannot rely on public CAs. Therefore:
  1. During QR pairing, Android receives `fps` (SHA-256 colon-hex certificate fingerprint) directly out-of-band.
  2. Our custom `PinnedFingerprintTrustManager` computes `SHA-256` over the peer `X509Certificate.encoded` bytes and checks constant-time equality against the pinned fingerprint.
  3. **Strict Host Rejection:** Any certificate mismatch aborts the TLS handshake immediately with a clear **"Untrusted Certificate / Fingerprint Changed"** modal—never bypassing TLS verification (`HostnameVerifier` verifies fingerprint identity rather than unsafe `true`).
  4. For initial manual un-pinned discovery (`GET /api/v1/discovery/info`), display a visual TOFU (Trust-On-First-Use) confirmation sheet displaying the SHA-256 fingerprint for the user to match against their Windows desktop screen before storing it.

### 2.2 Credential & Key Storage
- **Android Keystore + EncryptedSharedPreferences (`MasterKey` AES256_GCM):** Stores `device_secret`, per-host pinned TLS SHA-256 fingerprints, and client private key material.
- **Room Database (`nexus_mobile.db`):** Stores non-secret device metadata (`device_id`, `display_name`, `host`, `port`, `permissions_json`, `last_connected_at`, `connection_type`) and local `activity_logs`. Zero secret tokens are written to Room or plain `DataStore`.
- **Backup Disabled:** `android:allowBackup="false"` in `AndroidManifest.xml` prevents cloud backup extraction of encrypted key metadata.

### 2.3 Device Identity & Authentication Separation
- **Client Identity:** On first setup, generates a unique `client_id` (UUID/SHA-256 hex) and ECDSA P-256 keypair in Android Keystore, exporting the Base64 X.509 PEM public key during `POST /api/v1/pairing/request`.
- **Biometric App Unlock vs. PC Session Auth:**
  - `BiometricPrompt` (Class 3 Strong Biometric / Device Credential) protects local access to open the NEXUS Remote mobile app.
  - PC authentication relies strictly on cryptographic `auth.handshake` with `device_secret` over pinned TLS WSS.

### 2.4 Protocol Integrity, RBAC & Safety Guards
- **Replay Protection:** Every `CommandRequestEnvelope` uses a newly generated `UUID.randomUUID().toString()`.
- **Permission-Aware UI:** After `auth.handshake`, the mobile app reads `data.permissions` and enforces local gating (`files`, `apps`, `system`, `input`, `power`, `media`, `clipboard`, `screen`) before dispatching commands, displaying clear RBAC notices if a permission is revoked on Windows.
- **2-Step Destructive Action Confirmation:** `Shutdown` and `Restart` require requesting a fresh `challenge_token`, displaying the target PC hostname & warning countdown in an explicit confirmation dialog, and submitting `power.confirm_shutdown` / `power.confirm_restart`.
- **Clipboard Privacy:** No background polling or silent clipboard exfiltration; transfers happen only on explicit user button tap with a live visual indicator.
- **Log Redaction:** Custom OkHttp logging interceptor (enabled in Debug only) masks `X-Auth-Token`, `auth_token`, `device_secret`, and `token` fields.
