# NEXUS Remote v1.1.1 — Official Release (Latest)

> Direct encrypted PC-to-Android control over local Wi-Fi LAN (`Desktop v1.1.1` • `Mobile v1.1.0` Stable). Always download the latest builds at the top of each platform section below.

---

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.1`** | **`Latest • Recommended`** | **Desktop Setup Installer** | [`NEXUS_Remote_Desktop_Setup_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Setup_v1.1.1.exe) | Official Windows installer (`NEXUS Remote Desktop`). Fixes windowed `.exe` `uvicorn` server crash, starts 1Hz hardware telemetry, and shows live LAN IP. *(52.0 MB)* |
| **`v1.1.1`** | `Latest • Portable` | **Desktop Portable Executable** | [`NEXUS_Remote_Desktop_Portable_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Portable_v1.1.1.exe) | Single-file portable `.exe` (no installation required; run from any folder or USB drive). *(71.5 MB)* |
| `v1.1.0` | `Previous` | Previous Setup & Portable | [`v1.1.0 Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0) | Previous `v1.1.0` Desktop builds. |
| `v1.0.0` | `Previous` | Setup & Portable Archive | [`v1.0.0 Desktop Release`](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0) | Initial `v1.0.0` release. |

> **Windows SmartScreen Notice:** Because this open-source release is not signed with a paid commercial Authenticode CA certificate, Microsoft Defender SmartScreen may display `"Windows protected your PC"` on first run. Verify the file hash against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/SHA256SUMS.txt) and click **More info → Run anyway**.

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Android_v1.1.0.apk) | Signed R8-minified APK (`versionCode 3`, APK Signature Scheme v2). Ready for direct installation on Android 10+ phones. *(71.0 MB)* |
| `v1.0.0` | `Previous` | Initial Android APK | [`v1.0.0 Android APK`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` debug-signed APK. |

---

## Highlights in `v1.1.1` (Desktop Connection & Telemetry Hotfix)
- **Fixed Frozen Windowed Server Startup (`SERVER STOPPED` / Port `8443` Closed):** PyInstaller builds compiled with `console=False` set `sys.stdout` and `sys.stderr` to `None`, causing Uvicorn's default `DefaultFormatter` (`sys.stderr.isatty()`) to crash inside the server worker thread. Added `_ensure_std_streams()` in `app/main.py`, passed `log_config=None` to `uvicorn.Config()`, and added structured exception capture in `ServerRunner._run_server()`.
- **Persistent Rotating File Logging:** Configured `bootstrap_application()` to write agent and Uvicorn logs to `%LOCALAPPDATA%\NEXUSRemote\logs\nexus_agent.log`.
- **Live 1Hz Hardware Telemetry & Dashboard Info:** Started `system_monitor_service.start_telemetry_loop()` inside FastAPI `lifespan` startup, warmed initial snapshot during bootstrap, displayed `Host: <hostname> (<lan_ip>:8443)` on System Dashboard, and refreshed `paired_devices_count` live on pairing approval.
- **Isolated `pytest` Database State:** Updated `tests/conftest.py` to isolate `settings.data_dir` and SQLite in a temporary session directory instead of modifying the user's live `%LOCALAPPDATA%\NEXUSRemote\nexus_remote.db`.
- **Verification:** **46/46 Desktop `pytest` tests passing**, live frozen `NEXUSRemote.exe` (`v1.1.1`) verified serving `https://192.168.1.45:8443/api/v1/discovery/info` (`HTTP 200`) and advertising `_nexus-remote._tcp.local.` over mDNS, plus **14/14 Android JVM tests passing**.
