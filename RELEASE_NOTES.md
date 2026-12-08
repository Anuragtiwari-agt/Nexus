# NEXUS Remote — Release Notes

---

## Version 1.1.0-beta.1 (Beta Pre-release — December 2026)

> Testing release for simplified connection establishment & naming across Windows Desktop (`1.1.0-beta.1`) and Android (`1.1.0-beta.1`, `versionCode 2`). Stable release remains **`v1.0.0`**.

### Downloads — Beta Pre-release (`v1.1.0-beta.1`)

#### 💻 Desktop Application (Windows 10 / 11 — 64-bit)
| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Beta` (Recommended for Testing)** | **Desktop Setup Installer (`v1.1.0-beta.1`)** | [`NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe) | Beta Windows installer (`NEXUS Remote Desktop`). |
| `Beta` (Portable) | **Desktop Portable Executable (`v1.1.0-beta.1`)** | [`NEXUS_Remote_Desktop_Portable_v1.1.0-beta.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Desktop_Portable_v1.1.0-beta.1.exe) | Single-file beta portable executable. |

#### 📱 Mobile Application (Android 10+ / API 29+)
| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Beta` (Recommended for Testing)** | **Android Companion APK (`v1.1.0-beta.1`)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk) | Direct phone installable beta APK (`versionCode 2`). |
| `Beta` (Unsigned Release) | **Android Release APK — R8 (`v1.1.0-beta.1`)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk) | R8-minified unsigned beta APK (requires keystore signing before device install). |
| `Beta` (Store Bundle) | **Android App Bundle (`v1.1.0-beta.1`)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release.aab) | Android App Bundle (`bundleRelease`). |

### Beta Highlights (`v1.1.0-beta.1`)
- **Fixed Qt Cross-Thread Approval Crash/Hang:** `PairingView` now marshals incoming mobile pairing approval requests safely onto the Qt GUI main thread (`QueuedConnection` Signal) and brings **Device Pairing** forward automatically.
- **2-Tap PIN Pairing & Brute-Force Protection:** `POST /api/v1/pairing/request` accepts PIN-only requests (token optional) with a 5-failure / 180s IP lockout, plus a **Copy Code** button on Desktop.
- **1-Tap LAN Discovery & Auto TLS Probe on Android:** **LAN / PIN** tab lists live Wi-Fi mDNS hosts, automatically probes TLS SHA-256 fingerprints on submit, and refreshes DHCP-reassigned LAN IPs automatically when reconnecting to paired PCs.
- **Stale Reconnect Cleanup & Offline LAN IP Fallback:** Desktop replaces lingering sockets for the same `device_id` on WebSocket handshake and prefers `192.168.*` / `10.*` interfaces offline.
- **Verification:** **45/45 Desktop `pytest` tests passing** + **14/14 Android JVM unit/security/`MockWebServer` tests passing**.

---

## Version 1.0.0 (Latest Stable)

### Downloads — Stable (`v1.0.0`)

#### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Windows Setup Installer (v1.0.0)** | [`NEXUS_Remote_Setup_v1.0.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Setup_v1.0.0.exe) | Latest official Windows installer wizard (`Recommended` for most users). Installs app, creates Start Menu & Desktop shortcuts, and registers Windows uninstaller. |
| `Portable` | **Standalone Portable Executable (v1.0.0)** | [`NEXUSRemote_Portable.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUSRemote_Portable.exe) | Single-file portable binary (`52–71 MB`, no installation required; run directly from any folder or USB drive). |

#### 📱 Mobile Application (Android 10+ / API 29+)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Android Companion APK (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Latest installable Android 10+ APK (`Recommended` for direct phone installation via sideload). |
| `Unsigned Release` | **Android Release APK — R8 Minified (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_release_unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_release_unsigned.apk) | R8-shrunk release APK (requires keystore signing before device installation). |
| `Store Bundle` | **Android App Bundle (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0.aab) | Android App Bundle (`bundleRelease`) for Google Play / signed distribution. |

### Desktop Host Agent — Release Highlights (v1.0.0)
* **Initial Release of NEXUS Remote Desktop Agent:** Secure, modular host agent for Windows 10 and Windows 11 built with PySide6.
* **Bi-Directional Encrypted Communication:** FastAPI & WebSocket server over local TLS 1.3 / 1.2 with custom certificate generation and ZeroConf mDNS (`_nexus-remote._tcp.local.`).
* **Ephemeral Device Pairing:** 6-digit numeric PIN, short-lived QR code tokens (180s TTL), and visual approval dialogs on the desktop.
* **Windows Integration Modules:** System monitoring, Win32 remote mouse/keyboard, screen capture, sandboxed file manager, power, app, media & clipboard controls.
* **Security & Verification:** Per-device RBAC, rate limiting, replay protection, DPAPI encryption, SQLite audit log, emergency cutoff switch, and **43/43 automated desktop tests passing**.

### Android Mobile Companion — Release Highlights (v1.0.0)
* **Native Kotlin & Jetpack Compose UI (`mobile/`):** 19-screen companion app styled with Android 17-inspired Material 3 Expressive (`#10121C` / `#181C29` / `#222B3A` / `#35C5F4`), Light/Dark/System themes, Android 12+ Dynamic Color, and 6-tab adaptive `NavigationBar` / `NavigationRail`.
* **Zero-Trust Pairing & TLS Pinning:** CameraX + ML Kit QR scanner, manual Host/PIN/Token pairing, `NsdManager` LAN discovery, SHA-256 certificate pinning, Android Keystore + `EncryptedSharedPreferences`, and optional `BiometricPrompt` lock.
* **Verification:** **13/13 JVM unit, security & `MockWebServer` tests passing** + **3/3 Android Emulator Compose UI instrumented tests passing**.
