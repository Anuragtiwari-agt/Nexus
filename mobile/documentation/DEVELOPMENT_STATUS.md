# NEXUS Remote Android — Development Status
**Document:** `mobile/documentation/DEVELOPMENT_STATUS.md`  
**Last Updated:** 2026-12-08  
**Current Phase:** Stable Release `v1.1.0` Ready (`NEXUS_Remote_Desktop_Setup_v1.1.0.exe` + signed `NEXUS_Remote_Android_v1.1.0.apk`, `.aab` omitted)

---

## 1. Summary

- **Android Project Root:** `mobile/`
- **Compile / Target SDK:** API 35 (Min SDK 29 / Android 10+)
- **Toolchain:** Gradle `9.6.0`, AGP `9.5.1`, Kotlin `2.2.10`, KSP `2.3.6`, Hilt `2.59.2`, Room `2.7.0`, Compose BOM `2026.02.01`
- **Tests:** 45/45 Desktop `pytest` tests passed; 14/14 Android JVM Unit/Security/`MockWebServer` tests passed; 3/3 Compose UI instrumentation tests passed on `v1.0.0` UI baseline.

---

## 2. Completed Milestones

- [x] **M1:** Desktop codebase & API audit, Gap Report (`G-01`–`G-10`), 19-screen Feature Matrix, and 6 planning specifications (`mobile/documentation/`).
- [x] **M2:** Gradle Kotlin DSL Version Catalog (`libs.versions.toml`), Hilt DI, Material 3 Dark/Light Theme (`#101722`, `#1B2735`, `#202D3D`, `#38BDF8`), Room Database, DataStore Preferences, Keystore-backed `EncryptedSharedPreferences`, 19-screen Navigation graph.
- [x] **M3:** `PinnedFingerprintTrustManager`, Retrofit `NexusHostApi`, Android `NsdManager` LAN discovery, CameraX + ML Kit QR Scanner, Manual Host/PIN/Token pairing, `DeviceSelectionScreen`.
- [x] **M4:** OkHttp WSS Client (`auth.handshake`, UUID correlator, reconnect), `RemoteSessionForegroundService`, `DashboardScreen`, `SystemMonitorScreen` (w/ Canvas charts & adaptive Gap G-01 telemetry polling).
- [x] **M5:** `RemoteMouseScreen` (50 Hz coalesced pointer & multi-touch scroll), `KeyboardScreen` (Unicode, sticky modifiers, Windows shortcuts, F1–F12), `PowerControlScreen` (Lock, Sleep, 15s 2-step challenge Shutdown/Restart).
- [x] **M6:** `FileManagerScreen` (permitted roots, SAF upload/download w/ SHA-256 & cancellation, search/sort), `AppManagerScreen`, `MediaControlScreen`, privacy-gated `ClipboardScreen`.
- [x] **M7:** `ScreenMirrorScreen` (adaptive JPEG WSS stream, zoom/pan, aspect-preserved touch mapping, gallery save) + `ScreenStreamTransport` & `RemoteInternetSignaling` Phase B abstractions.
- [x] **M8:** `ConnectedDevicesScreen`, `PermissionsScreen`, `ActivityHistoryScreen`, `BiometricPrompt` app unlock gate, `SettingsScreen`, `AboutScreen`.
- [x] **M9:** Security/Unit/UI tests executed (`MOBILE_TEST_REPORT.md`), Release R8 APK, Debug APK, and AAB built, complete documentation published (`mobile/documentation/`).
- [x] **M10:** Android 17 / Material 3 Expressive UI/UX Redesign (`DESIGN_REVIEW.md`) — Dark/Light/System + Android 12+ Dynamic Color + Accent presets, tabular typography, reusable expressive components (`NexusComponents.kt`, `NavigationComponents.kt`), 6-tab adaptive `NavigationBar`/`NavigationRail`, redesigned Dashboard/Touchpad/Keyboard/Mirror/Files/Devices/Analytics/Settings screens, verified on emulator + updated APKs/AAB.
- [x] **M11 (`1.1.0` Stable):** Connection establishment hardening, release APK signing (`APK Signature Scheme v2` via RSA-2048 keystore), Windows PE version metadata (`VSVersionInfo`), Qt main-thread `Signal` marshaling for pairing approval, PIN-only pairing + brute-force lockout, improved multi-adapter LAN IP detection, stale WebSocket duplicate-device cleanup, 1-tap mDNS PC selection + auto TLS fingerprint probe on Android, automatic DHCP IP re-discovery on reconnect, and `.aab` omitted.

---

## 3. Deferred / Phase B Dependencies (Requires Desktop Host Extensions)
1. **WebRTC Video Streaming (`WebRtcTransport`):** Awaits Desktop Phase B `aiortc` / SDP/ICE signaling handlers (`screen.capture_frame` JPEG streaming is active in v1.0.0).
2. **Remote Internet Access (`RemoteInternetSignaling`):** Awaits cloud signaling relay and STUN/TURN infrastructure.
3. **Host Audit Log Sync & Power Log Off:** Awaits `audit.list` and `power.logoff` RPC additions on Windows Host Agent.
*(Resolved in v1.1.0: PIN-only manual lookup on `/api/v1/pairing/request` now works cleanly without requiring a manual token.)*
