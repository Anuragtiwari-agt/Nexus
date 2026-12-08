# NEXUS Remote — Android Mobile Application

Modern Jetpack Compose remote computer controller for the **NEXUS Remote Windows Desktop Host Agent** (`../app/`).

## Overview

- **Minimum OS:** Android 10 (API 29) • **Target / Compile SDK:** API 35
- **Language & UI:** Kotlin, Jetpack Compose, Material 3 Expressive (`#10121C` / `#181C29` / `#222B3A` / `#35C5F4` accent), Dark / Light / System themes, Android 12+ Dynamic Color, and 6-tab adaptive `NavigationBar` / `NavigationRail`
- **Architecture:** Clean Architecture + MVVM + Hilt DI (`app/src/main/java/com/nexusremote/`)
- **Networking:** OkHttp 4 + Retrofit 2 + Kotlinx Serialization + Android `NsdManager` (`_nexus-remote._tcp.`) + Adaptive WSS Screen Stream & WebRTC abstraction
- **Security:** TLS 1.3/1.2 with SHA-256 certificate pinning, Android Keystore ECDSA identity & `EncryptedSharedPreferences`, optional `BiometricPrompt` app unlock, RBAC scope guards

## Implemented Screens (19 Total)

1. Splash Screen
2. Onboarding
3. Device Pairing (CameraX + ML Kit QR scanner & Manual Host/PIN/Token)
4. Device Selection (Paired PCs + mDNS LAN scanner)
5. Dashboard (Live hardware metrics, session status, quick actions)
6. Remote Mouse (50 Hz coalesced multi-touch touchpad)
7. Virtual Keyboard (Unicode input, sticky modifiers, Windows shortcuts, F1–F12)
8. Screen Mirroring (Adaptive JPEG WSS streaming, zoom/pan, touch-to-desktop mapping, screenshot capture)
9. Sandboxed File Manager (Browse permitted roots, SAF upload/download w/ SHA-256 & cancellation)
10. System Monitor (Live CPU & RAM charts, disk, network I/O, battery, uptime)
11. Power Management (Lock, Sleep, 15s Challenge Shutdown/Restart; Log Off marked unsupported on host v1.0.0)
12. Application Manager (Running windows + Minimize/Maximize/Restore/Close + Approved launcher)
13. Media Controller (Play/Pause, Track nav, Stop, Volume +/-/Mute)
14. Clipboard Sync (Explicit Pull/Push with 64 KB limit & privacy banner)
15. Connected Devices (Rename, Connect, Disconnect, Forget)
16. Activity History (Filterable local command audit trail)
17. Permissions (Active desktop RBAC grants inspection)
18. Settings & Security (Theme, sensitivity, stream quality, auto-reconnect, biometric lock, session timeout, cache clear)
19. About (App version, protocol compatibility, Phase B roadmap)

## Quick Build & Test

```powershell
# From mobile/
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest            # 14 JVM unit/security/integration tests
.\gradlew.bat connectedDebugAndroidTest    # Compose UI instrumented tests (requires emulator/device)
.\gradlew.bat assembleRelease              # Builds signed R8-minified NEXUS_Remote_Android_v1.1.0-release.apk
```

## Documentation Index

- [DESIGN_REVIEW.md](documentation/DESIGN_REVIEW.md)
- [MOBILE_REQUIREMENTS.md](documentation/MOBILE_REQUIREMENTS.md)
- [MOBILE_ARCHITECTURE.md](documentation/MOBILE_ARCHITECTURE.md)
- [DESKTOP_INTEGRATION.md](documentation/DESKTOP_INTEGRATION.md)
- [MOBILE_DEVELOPMENT_PLAN.md](documentation/MOBILE_DEVELOPMENT_PLAN.md)
- [MOBILE_SECURITY_DESIGN.md](documentation/MOBILE_SECURITY_DESIGN.md)
- [MOBILE_TESTING_STRATEGY.md](documentation/MOBILE_TESTING_STRATEGY.md)
- [API_SPECIFICATION.md](documentation/API_SPECIFICATION.md)
- [SECURITY_GUIDE.md](documentation/SECURITY_GUIDE.md)
- [TESTING_GUIDE.md](documentation/TESTING_GUIDE.md)
- [MOBILE_TEST_REPORT.md](documentation/MOBILE_TEST_REPORT.md)
- [INSTALLATION_GUIDE.md](documentation/INSTALLATION_GUIDE.md)
- [RELEASE_NOTES.md](documentation/RELEASE_NOTES.md)
- [DEVELOPMENT_STATUS.md](documentation/DEVELOPMENT_STATUS.md)
