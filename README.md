# NEXUS Remote — Windows Desktop Host Agent & Android Companion

[![Release: v1.0.0 (Stable)](https://img.shields.io/badge/Release-v1.0.0%20Stable-blueviolet.svg)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0)
[![Beta: v1.1.0-beta.1](https://img.shields.io/badge/Beta-v1.1.0--beta.1-orange.svg)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0-beta.1)
[![Platform: Windows 10 & 11](https://img.shields.io/badge/Platform-Windows%2010%20%7C%2011-0078D6.svg)](https://microsoft.com/windows)
[![Platform: Android 10+](https://img.shields.io/badge/Platform-Android%2010%2B-3DDC84.svg)](mobile/)
[![Python: 3.12](https://img.shields.io/badge/Python-3.12-3776AB.svg)](https://python.org)
[![Kotlin: Jetpack Compose](https://img.shields.io/badge/Android-Jetpack%20Compose-7F52FF.svg)](mobile/)
[![API: FastAPI & WebSockets](https://img.shields.io/badge/API-FastAPI%20%7C%20WSS-009688.svg)](https://fastapi.tiangolo.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Tests: 45 Desktop + 14 Unit + 3 UI](https://img.shields.io/badge/Tests-45%20Desktop%20%2B%2017%20Mobile-22C55E.svg)](TEST_REPORT.md)

**NEXUS Remote** is a complete cross-platform remote PC management suite pairing a **Windows Desktop Host Agent** (`app/`) with a native **Android Companion Application** (`mobile/`) over TLS-pinned Wi-Fi LAN connections.

---

## Key Features

* **Real-Time System Telemetry:** Live 1Hz hardware polling for CPU load, RAM utilization, Disk capacity, Network speeds, and system uptime.
* **Bi-Directional Encrypted Communication:** REST and WebSocket connections enforced over local TLS 1.3 / 1.2 with custom certificate fingerprint verification.
* **Ephemeral Device Pairing:** 6-digit numeric PIN, short-lived QR code tokens (180s TTL), and desktop visual approval dialogs.
* **Remote Mouse & Keyboard Input:** Synthetic pointer movement, button clicks, scrolling, text typing, and keyboard shortcuts via Windows native `SendInput` and `mouse_event`.
* **Desktop Screen Capture:** On-demand frame snapshots with configurable JPEG compression and downscaled resolutions.
* **Sandboxed File Manager:** Whitelist-enforced directory containment (`os.path.commonpath`) preventing path traversal attacks (`../`), with SHA-256 integrity validation.
* **Safe Power Management:** Instant workstation lock (`LockWorkStation`), sleep, and 2-step challenge-token confirmation handshakes for destructive shutdowns and restarts.
* **Application Control:** Active window enumeration, minimize/maximize/close operations, and an approved application launcher.
* **System Media Transport:** Master audio volume control and media playback toggles (`VK_VOLUME_*`, `VK_MEDIA_*`).
* **Clipboard Synchronization:** Thread-safe sanitized text synchronization with size caps (64 KB).
* **Immutable Security & Audit Trail:** SQLite-backed audit log recording all connections, commands, and security alerts, protected by Windows DPAPI.
* **Emergency Cutoff Switch:** Instant suspension of remote input from the desktop dashboard or system tray.

---

## Downloads & Installation

Pre-compiled binaries are available on GitHub Releases: [**Stable Release (`v1.0.0`)**](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0) and [**Beta Testing Pre-release (`v1.1.0-beta.1`)**](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0-beta.1):

### Desktop Application (Windows 10 / 11 — 64-bit)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended` (Stable)** | **Windows Setup Installer (v1.0.0)** | [`NEXUS_Remote_Setup_v1.0.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Setup_v1.0.0.exe) | Official stable Windows installer wizard. Installs app, creates shortcuts, and registers uninstaller. |
| `Portable` (Stable) | **Standalone Portable Binary (v1.0.0)** | [`NEXUSRemote_Portable.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUSRemote_Portable.exe) | Single-file stable portable executable. No installation required. |
| `Beta` (Testing) | **Desktop Setup Installer (v1.1.0-beta.1)** | [`NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe) | Beta installer with main-thread pairing fixes, PIN-only lookup, offline LAN IP fallback, and reconnect cleanup. |
| `Beta` (Testing) | **Desktop Portable Binary (v1.1.0-beta.1)** | [`NEXUS_Remote_Desktop_Portable_v1.1.0-beta.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Desktop_Portable_v1.1.0-beta.1.exe) | Single-file beta portable executable (`v1.1.0-beta.1`). |

### Mobile Application (Android 10+ / API 29+)

| Status | Package | File | Description |
| :--- | :--- | :--- | :--- |
| **`Recommended` (Stable)** | **Android Companion APK (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Official stable Android 10+ APK (`Recommended` for direct phone installation). |
| `Beta` (Testing) | **Android Companion APK (v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk) | Beta Android APK with 1-tap mDNS PC selection, quick 6-digit PIN pairing, auto TLS probe, and DHCP IP auto-refresh. |
| `Beta` (Unsigned Release) | **Android Release APK — R8 (v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk) | R8-minified unsigned beta release APK (`v1.1.0-beta.1`). |
| `Beta` (Store Bundle) | **Android App Bundle (v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release.aab) | Release Android App Bundle (`v1.1.0-beta.1`). |
| `Unsigned Release` (Stable) | **Android Release APK — R8 (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_release_unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_release_unsigned.apk) | R8-minified stable release binary (`v1.0.0`, unsigned). |
| `Store Bundle` (Stable) | **Android App Bundle (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0.aab) | Stable Android App Bundle (`v1.0.0`). |

---

## Repository Structure

This repository houses both the Windows Desktop Host Agent (`app/`) and the Android Companion Application (`mobile/`):

```text
Nexus/
├── app/                         # Windows Desktop Host Agent (PySide6 + FastAPI + Win32)
├── tests/                       # Automated desktop unit, integration, security, and UI test suite
├── installer/                   # Inno Setup 6 Windows installer script (nexus_setup.iss)
├── scripts/                     # Automated Windows build & packaging scripts
├── mobile/                      # Android Companion Application (Kotlin + Jetpack Compose + Hilt)
├── Mobile application.md        # Mobile application overview, download links, and doc index
├── nexus_remote.spec            # PyInstaller folder build spec
├── nexus_remote_onefile.spec    # PyInstaller single-file portable build spec
└── *.md                         # Architecture, API, Database, Security & User Documentation
```

---

## Architecture & Technology Stack

* **GUI:** PySide6 (Qt for Python) with custom SaaS dark theme (`#101722`, `#1B2735`, `#38BDF8` accent).
* **Communication Server:** FastAPI + Uvicorn ASGI server running over local TLS.
* **Discovery:** mDNS / ZeroConf advertising `_nexus-remote._tcp.local.`.
* **Database:** SQLite 3 (WAL mode) with SQLAlchemy 2.0 ORM.
* **Credential Protection:** Windows Data Protection API (DPAPI).
* **Packaging:** PyInstaller standalone compilation & Inno Setup installer.

---

## Quick Start (Running from Source)

### Prerequisites
* Windows 10 (Build 19041+) or Windows 11 (64-bit)
* Python 3.12.x installed and added to PATH

### Installation & Execution
```powershell
# 1. Clone repository or navigate to project directory
cd "NEXUS Remote"

# 2. Activate virtual environment
.\.venv\Scripts\Activate.ps1

# 3. Launch application
python app\main.py
```

### Running Automated Tests
```powershell
$env:PYTHONPATH = "."
pytest -v --tb=short
```

---

## Documentation

* [PROJECT_REQUIREMENTS.md](PROJECT_REQUIREMENTS.md) — Requirement Analysis
* [TECHNICAL_FEASIBILITY.md](TECHNICAL_FEASIBILITY.md) — Technical Feasibility Matrix
* [SYSTEM_ARCHITECTURE.md](SYSTEM_ARCHITECTURE.md) — 7-Layer Clean Architecture Model
* [DEVELOPMENT_ROADMAP.md](DEVELOPMENT_ROADMAP.md) — Milestone Breakdown
* [DATABASE_DESIGN.md](DATABASE_DESIGN.md) — SQLite Schema & SQLAlchemy Models
* [API_SPECIFICATION.md](API_SPECIFICATION.md) — REST & WebSocket JSON Protocol Spec
* [SECURITY_DESIGN.md](SECURITY_DESIGN.md) — Threat Model & Defense Mechanisms
* [TEST_REPORT.md](TEST_REPORT.md) — Automated Test Suite Execution Results
* [INSTALLATION_GUIDE.md](INSTALLATION_GUIDE.md) — Installation & Build Instructions
* [USER_GUIDE.md](USER_GUIDE.md) — User Manual & Pairing Guide
* [DEVELOPER_GUIDE.md](DEVELOPER_GUIDE.md) — Developer & Android Integration Guide
* [SECURITY_GUIDE.md](SECURITY_GUIDE.md) — Security Architecture & Hardening Guide
* [TROUBLESHOOTING.md](TROUBLESHOOTING.md) — Diagnostic & Troubleshooting Reference
* [RELEASE_NOTES.md](RELEASE_NOTES.md) — Version 1.0.0 Release Notes
* [Mobile application.md](Mobile%20application.md) — Android Companion Overview, Builds & Links
* [mobile/README.md](mobile/README.md) — Android Project Source & Build Guide
