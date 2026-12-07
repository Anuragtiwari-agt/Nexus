# NEXUS Remote — Release Notes

## Version 1.0.0 (Initial Release — November 2026)

### Highlights
* **Initial Release of NEXUS Remote Desktop Agent:** A modern, secure, and extensible host agent for Windows 10 and Windows 11.
* **Modern Dark UI:** Clean SaaS dark desktop application built with PySide6, featuring sidebar navigation, real-time stat cards, and system tray minimization.
* **Bi-Directional Communication:** Encrypted FastAPI & WebSocket server running over local TLS 1.3 / 1.2 with custom certificate generation.
* **ZeroConf LAN Discovery:** Advertises `_nexus-remote._tcp.local.` on the local Wi-Fi subnet for automatic detection by future mobile clients.
* **Ephemeral Device Pairing:** 6-digit numeric PIN, short-lived QR code tokens (180s TTL), and desktop visual approval dialogs.
* **Comprehensive Windows Integration Modules:**
  - System Monitoring (1Hz telemetry polling for CPU, RAM, Disk, Network, Battery, Uptime)
  - Remote Input (Synthetic mouse move, click, scroll, and keyboard text typing via Win32 `SendInput`)
  - Screen Capture (High-efficiency JPEG frame snapshots)
  - Sandboxed File Manager (Whitelist-only directory containment and SHA-256 integrity verification)
  - Power Management (Lock workstation, sleep, and 2-step challenge shutdown/restart)
  - Application Management (Window enumeration, minimize/maximize/close, and approved application launcher)
  - Media Controls (Volume adjustment and media transport simulation)
  - Clipboard Synchronization (Sanitized text synchronization)
* **Security & Defense:**
  - Granular Role-Based Access Control (RBAC) per paired device
  - Token-bucket rate limiting (120 events/sec)
  - Replay attack protection with 60-second sliding window cache
  - Windows DPAPI credential encryption
  - Immutable SQLite audit logging
  - Emergency input cutoff toggle
* **Quality Assurance & Verification:**
  - 43 automated unit, integration, and security penetration tests passing with 100% pass rate.
* **Production Packaging:**
  - Standalone executable build configuration via PyInstaller (`nexus_remote.spec`)
  - Windows installer generation via Inno Setup (`installer/nexus_setup.iss`)

### Android Mobile Companion (`mobile/` — Material 3 Expressive)
* **Native Kotlin & Jetpack Compose Client (Android 10+):** Complete 19-screen companion app with Android 17-inspired Material 3 Expressive dark/light/system themes, Android 12+ Dynamic Color, and 6-tab adaptive `NavigationBar` / `NavigationRail`.
* **Zero-Trust Pairing & TLS Pinning:** CameraX + ML Kit QR scanner, manual Host/PIN/Token pairing, `NsdManager` LAN discovery (`_nexus-remote._tcp.`), exact SHA-256 certificate pinning (`PinnedFingerprintTrustManager`), Android Keystore + `EncryptedSharedPreferences`, and optional `BiometricPrompt` app unlock.
* **Remote Controls & Telemetry:** 50 Hz coalesced touchpad, Unicode virtual keyboard, adaptive JPEG WSS screen viewer with zoom/pan and screenshot save, sandboxed file manager with SHA-256 checks, live hardware telemetry & analytics charts, window/app management, media controls, clipboard sync, and 2-step challenge power actions.
* **Verification:** 13/13 JVM unit, security & `MockWebServer` tests passing + 3/3 Android Emulator Compose UI instrumented tests passing.
* **Mobile Release Artifacts:**
  - `NEXUS_Remote_Android_v1.0.0_debug.apk` *(Debug-signed, directly installable on Android 10+ devices)*
  - `NEXUS_Remote_Android_v1.0.0_release_unsigned.apk` *(R8 minified, unsigned)*
  - `NEXUS_Remote_Android_v1.0.0.aab` *(Android App Bundle)*
