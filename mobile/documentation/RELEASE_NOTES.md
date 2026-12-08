# NEXUS Remote Android — Release Notes

## Version 1.1.0 (Latest Stable — December 2026)

### Release Highlights
- **Signed Installable Release APK:** Properly signed with RSA-2048 (`APK Signature Scheme v2`, `versionCode 3`), fixing Android's `"package appears to be invalid"` error when installing directly from Downloads (`70,997,071` bytes; `.aab` omitted).
- **1-Tap LAN Discovery & 6-Digit PIN Pairing:** **LAN / PIN** tab lists live Wi-Fi mDNS hosts, automatically probes TLS SHA-256 fingerprints when pairing by IP + PIN, and removes mandatory manual token entry.
- **Automatic DHCP Re-Discovery:** Reconnecting to a saved workstation automatically refreshes its IP/port via live mDNS when its pinned TLS SHA-256 fingerprint matches, surfacing clear error banners on failure.

---

## Version 1.1.0-beta.1 (Superseded Pre-release — December 2026)

### Connection Establishment & Naming Updates
- **1-Tap LAN Discovery & 6-Digit PIN Pairing:** **LAN / PIN** tab shows live mDNS hosts on Wi-Fi, automatically probes TLS SHA-256 fingerprints when pairing by IP + PIN, and removes mandatory manual token entry.
- **Automatic DHCP Re-Discovery:** Reconnecting to a saved workstation automatically refreshes its IP/port via live mDNS when its pinned TLS SHA-256 fingerprint matches, surfacing clear error banners on failure.
- **Standardized Beta Packaging (`versionCode 2`, `1.1.0-beta.1`):**
  - `NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk` — Direct phone installable beta APK (`143,143,573` bytes)
  - `NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk` — R8-minified unsigned beta APK (`70,984,787` bytes)
  - `NEXUS_Remote_Android_v1.1.0-beta.1-release.aab` — Beta Android App Bundle (`37,629,083` bytes)

---

## Version 1.0.0 (Initial Android Release — December 2026)

### Highlights
- **Jetpack Compose + Material 3 Expressive UI:** Implements the Android 17-inspired tonal palette (`#10121C`, `#181C29`, `#222B3A`, `#293447`, `#35C5F4` accent), Light/Dark/System themes, Android 12+ Dynamic Color, tabular numerals, and adaptive 6-tab `NavigationBar` / `NavigationRail` across 19 screens.
- **Secure QR & Manual Device Pairing:** CameraX + ML Kit barcode scanner parsing desktop ephemeral pairing QR codes (180s TTL), plus manual Host/PIN/Token entry and desktop approval polling.
- **TLS 1.3 Certificate Pinning & Android Keystore:** Enforces exact leaf X.509 SHA-256 fingerprint pinning via `PinnedFingerprintTrustManager`, stores secrets in `EncryptedSharedPreferences`, and supports optional `BiometricPrompt` app unlock.
- **Real-Time Desktop Control:**
  - 50 Hz coalesced multi-touch remote mouse touchpad & scroll
  - Virtual Unicode keyboard with sticky modifiers, Windows shortcuts, and F1–F12
  - Adaptive JPEG WSS screen viewer (`screen.capture_frame`) with zoom/pan, aspect-preserved touch mapping, landscape mode, and gallery screenshot capture
  - Sandboxed file browser with SAF upload/download, SHA-256 checksum verification, search, sort, and cancelable transfers
  - Live system telemetry dashboard & System Monitor charts
  - 2-step challenge-verified Shutdown & Restart, Lock, and Sleep
  - Running window controller & approved Windows app launcher
  - Media transport & volume controls + explicit clipboard sync

### Release Artifacts (`v1.0.0`)
- `NEXUS_Remote_Android_v1.0.0_debug.apk` — Debug-signed installable APK (`143,221,333` bytes)
- `NEXUS_Remote_Android_v1.0.0_release_unsigned.apk` — R8-minified unsigned APK (`70,968,399` bytes)
- `NEXUS_Remote_Android_v1.0.0.aab` — Android App Bundle (`37,612,562` bytes)

### Known Limitations (Aligned With Desktop Agent v1.0.0)
- **WebRTC Video Streaming & Cloud Relay:** Isolated behind clean `ScreenStreamTransport` / `RemoteInternetSignaling` interfaces for Phase B once WebRTC signaling and STUN/TURN infrastructure are added to the Windows agent.
- **Host Audit Log Sync & Power Log Off:** Local command history and RBAC scopes are tracked accurately; desktop `audit.list` and `power.logoff` await Desktop API v1.1.
