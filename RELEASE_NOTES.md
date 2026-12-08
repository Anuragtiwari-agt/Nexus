# NEXUS Remote — Release v1.1.0 (Latest Stable)

## Downloads — Desktop & Mobile

---

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Desktop Setup Installer (`v1.1.0`)** | [`NEXUS_Remote_Desktop_Setup_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Setup_v1.1.0.exe) | Official Windows installer (`NEXUS Remote Desktop`). Installs app, creates Start Menu & Desktop shortcuts, and registers Windows uninstaller. |
| `Portable` | **Desktop Portable Executable (`v1.1.0`)** | [`NEXUS_Remote_Desktop_Portable_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Portable_v1.1.0.exe) | Single-file portable executable (no installation required; run directly from any folder or USB drive). |

> **Windows SmartScreen Notice:** Because this open-source build is not signed with a paid commercial Authenticode CA certificate, Windows Defender SmartScreen may display `"Windows protected your PC"` on first launch. Click **More info -> Run anyway** after verifying the file hash against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/SHA256SUMS.txt).

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Android Companion APK (`v1.1.0`)** | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Android_v1.1.0.apk) | Signed R8-minified APK (`versionCode 3`, directly installable on Android 10+ phones). |

---

## What's New in `v1.1.0`
- **Installable Signed Release APK (Phone Fix):** Release APK is now properly signed with APK Signature Scheme v2 (`apksigner` verified) — fixing Android's `"App not installed as package appears to be invalid"` error.
- **Qt Main-Thread Pairing Approval (Desktop Fix):** `PairingView` marshals incoming pairing requests safely onto the Qt GUI main thread via a `QueuedConnection` `Signal` and focuses **Device Pairing** automatically.
- **2-Tap Quick PIN Pairing (Desktop + Android):** `POST /api/v1/pairing/request` accepts 6-digit PIN-only pairing (token optional) with a 5-failure / 180s IP lockout and **Copy Code** button on Desktop.
- **1-Tap LAN Discovery & Auto TLS Probe (Android):** **LAN / PIN** tab displays live Wi-Fi mDNS hosts, automatically probes TLS SHA-256 fingerprints when pairing by IP + PIN, and updates DHCP-reassigned LAN IPs automatically on reconnect.
- **Stale Reconnect Cleanup & Offline LAN IP Fallback:** Desktop cleans up lingering duplicate-device WebSocket sessions on handshake, prioritizes private `192.168.*` / `10.*` interfaces when offline, and embeds full Windows PE version metadata.
- **Verification:** **45/45 Desktop `pytest` tests passing**, **14/14 Android JVM unit, security & `MockWebServer` tests passing**, and `NEXUS_Remote_Android_v1.1.0.apk` verified with `apksigner` + live `adb install`.
