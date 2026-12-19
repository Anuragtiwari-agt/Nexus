# NEXUS Remote v2.0.2 — Official Release (Latest)

> Direct encrypted PC-to-Android control over local Wi-Fi LAN (`Desktop v2.0.2 Liquid Glass` • `Mobile v2.0.0 Liquid Glass`). Always download the latest builds at the top of each platform section below.

---

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v2.0.2`** | **`Latest • Recommended`** | **Desktop Setup Installer** | [`NEXUS_Remote_Desktop_Setup_v2.0.2.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Desktop_Setup_v2.0.2.exe) | **Liquid Glass Edition**: 13-view PySide6 shell (`#080C18` + translucent frosted cards + live dark/light themes & cyan/mint/purple accents), real Windows Win32 CPU/GPU/RAM/Disk/Network/Battery sparklines, Remote Control/Screen Mirror/Network/Security centers, Transfer Center, and 7 persistent settings panels. *(52,099,211 bytes)* |
| **`v2.0.2`** | `Latest • Portable` | **Desktop Portable Executable** | [`NEXUS_Remote_Desktop_Portable_v2.0.2.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Desktop_Portable_v2.0.2.exe) | Single-file standalone `.exe` (zero installation required; run from any folder or USB drive). *(71,588,388 bytes)* |
| `v1.1.1` | `Previous` | Previous Setup & Portable | [`v1.1.1 Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.1) | Previous `v1.1.1` Desktop builds. |
| `v1.1.0` | `Previous` | Previous Setup & Portable | [`v1.1.0 Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0) | Previous `v1.1.0` Desktop builds. |
| `v1.0.0` | `Previous` | Setup & Portable Archive | [`v1.0.0 Desktop Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0) | Initial `v1.0.0` release. |

> **Windows SmartScreen Notice:** Because this open-source release is not signed with a paid commercial Authenticode CA certificate, Microsoft Defender SmartScreen may display `"Windows protected your PC"` on first run. Verify the local SHA-256 hash against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/SHA256SUMS.txt) (`Get-FileHash`) and click **More info → Run anyway**.

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v2.0.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v2.0.0-release.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Android_v2.0.0-release.apk) | **Liquid Glass Jetpack Compose Edition**: Frosted translucent surfaces, API 31+ RenderEffect blur with Android 10+ fallbacks, floating pill navigation, hardware telemetry meters, touchpad, and immersive fullscreen viewer. *(70,928,203 bytes)* |
| `v1.1.0` | `Previous` | Previous Android APK | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Android_v1.1.0.apk) | Previous Material 3 release. |
| `v1.0.0` | `Previous` | Initial Android APK | [`v1.0.0 Android APK`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` debug-signed APK. |

---

## Highlights in `v2.0.2` (Desktop Liquid Glass UI/UX Redesign)
- **Complete Liquid Glass Component Library (`app/ui/styles/glass_theme.py`, `app/ui/widgets/glass_components.py`, `glass_chrome.py`):** Implemented 4-tier glass elevation levels (`BACKGROUND`, `STANDARD`, `ELEVATED`, `INTERACTIVE`), ambient radial backdrop caching (`GlassBackdropWidget`), and 13 reusable widgets (`GlassMainWindow`, `GlassSidebar`, `GlassTopBar`, `GlassCard`, `GlassMetricCard`, `GlassButton`, `GlassDialog`, `GlassToggle`, `GlassStatusIndicator`, `GlassChart`, `GlassSessionCard`, `GlassNotification`, `GlassNavigationItem`).
- **Expanded 13-View Control Center & Collapsible Inspector:** Added dedicated **Remote Control**, **Screen Mirroring**, **Network**, and **Security** views alongside redesigned **Dashboard**, **File Manager + Transfer Center**, **System Analytics**, **Applications**, **Device Pairing**, **Connected Devices**, **Activity Logs**, **Settings**, and **About**, plus a toggleable right Contextual Inspector panel and floating notification banners.
- **Real Windows Hardware Sensors & Zero-Breakage Backend Hooks:** Reads CPU/GPU models via `winreg`, CPU clock/utilization/RAM/disk/battery via `psutil`, non-blocking LAN/internet reachability, and surfaces live WebSocket sessions + file uploads/downloads cleanly in the Desktop UI.
- **Live Dark / Light Theme & Accent Switching:** Instant runtime switching across Dark (`#080C18`) and Light modes, Cyan (`#43C8FF`) / Mint (`#56E5C0`) / Purple (`#A78BFA`) accents, glass/blur intensity, animations, and reduced-effects mode persisted in SQLite (`SettingsRepository`).
- **Verification:** **45/45 Desktop `pytest` tests passing**, verified offscreen GUI renders at `1360x860`, and live frozen `NEXUSRemote.exe --minimized` verified serving `https://127.0.0.1:8443/api/v1/discovery/info` (`HTTP 200`, `"version": "2.0.2"`).

---

## Highlights in `v1.1.1` (Desktop Connection & Telemetry Hotfix)
- **Fixed Frozen Windowed Server Startup (`SERVER STOPPED` / Port `8443` Closed):** PyInstaller builds compiled with `console=False` set `sys.stdout` and `sys.stderr` to `None`. Added `_ensure_std_streams()` in `app/main.py` and `log_config=None` in `uvicorn.Config()`.
- **Persistent Rotating File Logging:** Writes logs to `%LOCALAPPDATA%\NEXUSRemote\logs\nexus_agent.log`.
