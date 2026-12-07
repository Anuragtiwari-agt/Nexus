# NEXUS Remote — Release v1.0.0 (Latest)

## Downloads — Desktop & Mobile

---

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Windows Setup Installer (v1.0.0)** | [`NEXUS_Remote_Setup_v1.0.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Setup_v1.0.0.exe) | Latest official Windows installer wizard (`Recommended` for most users). Installs app, creates Start Menu & Desktop shortcuts, and registers Windows uninstaller. |
| `Portable` | **Standalone Portable Executable (v1.0.0)** | [`NEXUSRemote_Portable.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUSRemote_Portable.exe) | Single-file portable binary (`52–71 MB`, no installation required; run directly from any folder or USB drive). |

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Android Companion APK (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Latest installable Android 10+ APK (`Recommended` for direct phone installation via sideload). |
| `Unsigned Release` | **Android Release APK — R8 Minified (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_release_unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_release_unsigned.apk) | R8-shrunk release APK (requires keystore signing before device installation). |
| `Store Bundle` | **Android App Bundle (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0.aab) | Android App Bundle (`bundleRelease`) for Google Play / signed distribution. |

---

## Desktop Host Agent — Release Highlights (v1.0.0)
* **Initial Release of NEXUS Remote Desktop Agent:** Secure, modular host agent for Windows 10 and Windows 11 built with PySide6.
* **Bi-Directional Encrypted Communication:** FastAPI & WebSocket server over local TLS 1.3 / 1.2 with custom certificate generation and ZeroConf mDNS (`_nexus-remote._tcp.local.`).
* **Ephemeral Device Pairing:** 6-digit numeric PIN, short-lived QR code tokens (180s TTL), and visual approval dialogs on the desktop.
* **Windows Integration Modules:**
  - System Monitoring (1Hz CPU, RAM, Disk, Network, Battery, Uptime)
  - Remote Input (Mouse movement, clicks, scroll, and keyboard input via Win32 `SendInput`)
  - Screen Capture (Configurable JPEG frame snapshots)
  - Sandboxed File Manager (Whitelist-only containment + SHA-256 verification)
  - Power, App, Media & Clipboard controls
* **Security & Verification:** Per-device RBAC, token-bucket rate limiting (120 events/sec), 60s replay protection, DPAPI encryption, SQLite audit log, emergency cutoff switch, and **43/43 automated desktop tests passing**.

---

## Android Mobile Companion — Release Highlights (v1.0.0)
* **Native Kotlin & Jetpack Compose UI (`mobile/`):** 19-screen companion app styled with Android 17-inspired Material 3 Expressive (`#10121C` / `#181C29` / `#222B3A` / `#35C5F4`), Light/Dark/System themes, Android 12+ Dynamic Color, and 6-tab adaptive `NavigationBar` / `NavigationRail`.
* **Zero-Trust Pairing & TLS Pinning:** CameraX + ML Kit QR scanner, manual Host/PIN/Token pairing, `NsdManager` LAN discovery, SHA-256 certificate pinning (`PinnedFingerprintTrustManager`), Android Keystore + `EncryptedSharedPreferences`, and optional `BiometricPrompt` lock.
* **Remote Controls & Telemetry:** 50 Hz coalesced touchpad, Unicode virtual keyboard, adaptive JPEG WSS screen viewer with zoom/pan & screenshot capture, sandboxed file transfers with SHA-256 checks, live hardware charts, app/window controls, media transport, clipboard sync, and 2-step challenge power actions.
* **Verification:** **13/13 JVM unit, security & `MockWebServer` tests passing** + **3/3 Android Emulator Compose UI instrumented tests passing**.
