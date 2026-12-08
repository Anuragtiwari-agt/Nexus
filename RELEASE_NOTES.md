# NEXUS Remote v1.1.0 — Official Release (Latest)

> Direct encrypted PC-to-Android control over local Wi-Fi LAN (`v1.1.0` Stable). Always download the latest builds at the top of each platform section below.

---

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.0`** | **`Latest • Recommended`** | **Desktop Setup Installer** | [`NEXUS_Remote_Desktop_Setup_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Setup_v1.1.0.exe) | Official Windows installer (`NEXUS Remote Desktop`). Installs app, shortcuts, autostart option, and uninstaller. *(52.0 MB)* |
| **`v1.1.0`** | `Latest • Portable` | **Desktop Portable Executable** | [`NEXUS_Remote_Desktop_Portable_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Portable_v1.1.0.exe) | Single-file portable `.exe` (no installation required; run from any folder or USB drive). *(71.5 MB)* |
| `v1.0.0` | `Previous` | Setup & Portable Archive | [`v1.0.0 Desktop Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0) | Initial `v1.0.0` release. |

> **Windows SmartScreen Notice:** Because this open-source release is not signed with a paid commercial Authenticode CA certificate, Microsoft Defender SmartScreen may display `"Windows protected your PC"` on first run. Verify the file hash against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/SHA256SUMS.txt) and click **More info → Run anyway**.

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Android_v1.1.0.apk) | Signed R8-minified APK (`versionCode 3`, APK Signature Scheme v2). Ready for direct installation on Android 10+ phones. *(71.0 MB)* |
| `v1.0.0` | `Previous` | Initial Android APK | [`v1.0.0 Android APK`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` debug-signed APK. |

---

## Highlights in `v1.1.0`
- **Signed Release APK (Phone Fix):** Properly signed with APK Signature Scheme v2 (`apksigner` verified) — resolving `"App not installed as package appears to be invalid"`.
- **Qt Main-Thread Pairing Alerts (Desktop Fix):** Safely marshals incoming mobile pairing approvals onto the Qt GUI main thread via `QueuedConnection` `Signal` and brings **Device Pairing** into focus automatically.
- **2-Tap LAN + PIN Pairing:** `POST /api/v1/pairing/request` accepts 6-digit PIN-only lookup (token optional) with a 5-failure / 180s IP lockout and **Copy Code** button on Desktop, plus 1-tap mDNS host discovery & auto TLS probe on Android.
- **Seamless Reconnection:** Auto-updates saved LAN IP/port via live mDNS fingerprint match after DHCP changes and replaces lingering duplicate-device WebSockets on handshake.
- **Offline LAN Detection & Metadata:** Prioritizes private `192.168.*` / `10.*` interfaces when offline and embeds full Windows PE `VSVersionInfo` (`1.1.0.0`).
- **Verification:** **45/45 Desktop `pytest` tests passing**, **14/14 Android JVM unit, security & `MockWebServer` tests passing**, and live `adb install` verified on Android 16 (`PID 2233`).
