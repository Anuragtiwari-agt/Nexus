<div align="center">

<img src=".github/assets/nexus-hero.svg" alt="NEXUS Remote — Animated Hero Banner" width="100%" />

<br/><br/>

[![Latest Stable: v1.1.1](https://img.shields.io/badge/Latest%20Release-v1.1.1%20Stable-35C5F4?style=for-the-badge&logo=github)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.1)
[![Desktop: Windows 10 & 11](https://img.shields.io/badge/Desktop-Windows%2010%20%26%2011-0078D6?style=for-the-badge&logo=windows)](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Setup_v1.1.1.exe)
[![Mobile: Android 10+](https://img.shields.io/badge/Mobile-Android%2010%2B-4ED7A0?style=for-the-badge&logo=android)](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Android_v1.1.0.apk)
[![License: MIT](https://img.shields.io/badge/License-MIT-B69CFF?style=for-the-badge)](LICENSE)

<br/>

[![Desktop Tests: 46 Passed](https://img.shields.io/badge/Desktop%20Tests-46%20Passed-22C55E?style=flat-square&logo=pytest)](TEST_REPORT.md)
[![Mobile Tests: 14 Unit Passed](https://img.shields.io/badge/Mobile%20Tests-14%20Unit%20Passed-22C55E?style=flat-square&logo=kotlin)](mobile/documentation/MOBILE_TEST_REPORT.md)
[![Protocol: v1.0 Direct LAN](https://img.shields.io/badge/Protocol-v1.0%20Direct%20LAN-35C5F4?style=flat-square)](API_SPECIFICATION.md)
[![Security: TLS 1.3 + SHA--256 Pin](https://img.shields.io/badge/Security-TLS%201.3%20%2B%20Pinning-4ED7A0?style=flat-square)](SECURITY_DESIGN.md)

**Direct, encrypted PC-to-phone control over local Wi-Fi — with zero cloud relay in the middle.**

[Download Desktop & Android](#-downloads--releases) • [How It Works](#-direct-wi-fi-architecture) • [Platform Features](#-platform-capabilities) • [Promo Kit](#-sample-advertisement--promo-kit) • [Quick Start](#-quick-start-from-source) • [Documentation](#-documentation-index)

</div>

---

## 📦 Downloads & Releases

<img src=".github/assets/nexus-releases-banner.svg" alt="Official Releases v1.1.1 Stable" width="100%" />

> Browse all published builds on the [**GitHub Releases Page**](https://github.com/Anuragtiwari-agt/Nexus/releases). Integrity checksums for `v1.1.1`: [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/SHA256SUMS.txt).

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.1`** | **`Latest • Recommended`** | **Windows Setup Installer** | [`NEXUS_Remote_Desktop_Setup_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Setup_v1.1.1.exe) | Fixes frozen windowed server startup (`uvicorn` logging/streams on port `8443`), enables live 1Hz telemetry, and displays LAN IP. *(52.0 MB)* |
| **`v1.1.1`** | `Latest • Portable` | **Portable Executable** | [`NEXUS_Remote_Desktop_Portable_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Portable_v1.1.1.exe) | Single-file standalone `.exe` — run directly from any folder or USB drive with zero setup. *(71.5 MB)* |

<details>
<summary>Previous Desktop Releases & SmartScreen Verification Tip</summary>

| Version | Status | File | Notes |
| :---: | :---: | :--- | :--- |
| `v1.1.0` | `Previous` | [`NEXUS_Remote_Desktop_Setup_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Setup_v1.1.0.exe) | Previous Windows installer (`v1.1.0`). |
| `v1.1.0` | `Previous` | [`NEXUS_Remote_Desktop_Portable_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Portable_v1.1.0.exe) | Previous portable executable (`v1.1.0`). |
| `v1.0.0` | `Previous` | [`NEXUS_Remote_Setup_v1.0.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Setup_v1.0.0.exe) | Initial Windows installer release. |
| `v1.0.0` | `Previous` | [`NEXUSRemote_Portable.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUSRemote_Portable.exe) | Initial portable Windows binary. |

> **SmartScreen Notice:** Because this open-source build is not signed with a paid commercial Authenticode CA certificate, Windows may show `"Windows protected your PC"` on first run. Verify the download against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/SHA256SUMS.txt) (`Get-FileHash`) and click **More info → Run anyway**.

</details>

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Version | Status | Package | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Android_v1.1.0.apk) | Signed R8-minified APK (`versionCode 3`, APK Signature Scheme v2). Directly installable on Android 10+ phones. *(71.0 MB)* |

<details>
<summary>Previous Mobile Releases</summary>

| Version | Status | File | Notes |
| :---: | :---: | :--- | :--- |
| `v1.0.0` | `Previous` | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` installable debug-signed APK. |

</details>

---

## 🔗 Direct Wi-Fi Architecture

<img src=".github/assets/nexus-lan-flow.svg" alt="NEXUS Remote Direct LAN Encrypted Architecture" width="100%" />

**No external cloud proxy or middleman server.** The Windows Host Agent (`app/`) runs an embedded FastAPI HTTPS + WebSocket (`/ws/v1/control`) server with a self-signed X.509 certificate, broadcasts itself over local mDNS (`_nexus-remote._tcp.`), and pins its exact SHA-256 fingerprint directly inside the Android client (`mobile/`).

---

## ✨ Platform Capabilities

| Windows Desktop Host Agent (`app/`) | Android Mobile Companion (`mobile/`) |
| :--- | :--- |
| **PySide6 Dark Control Center & Tray** with live hardware metrics, server toggle, and emergency input cutoff | **Material 3 Expressive UI** (`#10121C` / `#35C5F4`), Light/Dark/System themes, Dynamic Color & 6-tab adaptive nav |
| **Main-Thread Visual Pairing (`v1.1.0`)** with QR payload + 6-digit PIN + queued Qt approval alerts & IP lockout | **2-Tap Quick Pairing (`v1.1.0`)** via CameraX QR scan or live mDNS host picker + 6-digit PIN + auto TLS probe |
| **ZeroConf LAN Advertiser** (`_nexus-remote._tcp.`) with automatic private LAN subnet fallback | **Smart DHCP Auto-Discovery** matches saved PCs by pinned TLS fingerprint if router IP changes |
| **Win32 Native Control Modules** (`SendInput` mouse/keyboard, JPEG screen capture, window/app launcher, media, clipboard) | **50 Hz Touchpad, Unicode Keyboard, Zoomable Screen Mirror**, sandboxed SAF file browser & 2-step Power Control |
| **Zero-Trust Defense** (per-device RBAC, 120 req/s token bucket, 60s replay guard, DPAPI secrets, SQLite audit trail) | **Hardware Keystore & `BiometricPrompt`** unlock gate, SHA-256 file checksum verification & foreground service |

---

## 📣 Sample Advertisement & Promo Kit

<div align="center">
  <a href=".github/assets/nexus-remote-promo.mp4">
    <img src=".github/assets/nexus-remote-promo-preview.gif" alt="NEXUS Remote v1.1.0 Sample Advertisement Video Preview" width="100%" />
  </a>
  <br/>
  <sub><strong>▶ <a href=".github/assets/nexus-remote-promo.mp4">Watch / Download Full 720p HD Promo Video (MP4 • 15.5s • 1.07 MB)</a></strong></sub>
</div>

<br/>

<details>
<summary>View Animated Promo Poster & Copy-Ready Social Launch Kit</summary>

<div align="center">
  <img src=".github/assets/nexus-ad-poster.svg" alt="NEXUS Remote Promotional Showcase Poster" width="100%" />
</div>

> Need ready-to-share launch posts for LinkedIn, X/Twitter, Reddit, Discord, or a 30-second demo video? See [**ADVERTISEMENT.md**](ADVERTISEMENT.md) for the full copy-ready **Sample Advertisement & Launch Promo Kit**.

</details>

---

## 🚀 Quick Start (From Source)

<details>
<summary>1. Windows Desktop Agent (Python 3.12 + PySide6)</summary>

```powershell
# Activate virtual environment & launch GUI agent
.\.venv\Scripts\Activate.ps1
python app\main.py

# Run all 46 desktop automated tests
$env:PYTHONPATH = "."
pytest -v --tb=short

# Build Windows Setup EXE & Portable EXE
powershell -ExecutionPolicy Bypass -File "scripts\build_windows.ps1"
.\.venv\Scripts\pyinstaller.exe --noconfirm nexus_remote_onefile.spec
```

</details>

<details>
<summary>2. Android Mobile Application (Kotlin + Jetpack Compose + Gradle)</summary>

```powershell
cd mobile
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run Android JVM unit, security & MockWebServer tests (14 tests)
.\gradlew.bat testDebugUnitTest

# Build signed R8-minified APK (NEXUS_Remote_Android_v1.1.0-release.apk)
.\gradlew.bat assembleRelease
```

</details>

<details>
<summary>3. Repository Structure</summary>

```text
Nexus/
├── .github/assets/              # Custom animated SVG banners & architecture diagrams
├── app/                         # Windows Desktop Host Agent (PySide6 + FastAPI + Win32)
├── tests/                       # 46 automated unit, integration, security & UI tests
├── installer/                   # Inno Setup 6 script & Windows PE version metadata
├── scripts/                     # Automated Windows test + build + packaging script
├── mobile/                      # Android Companion App (Kotlin + Jetpack Compose + Hilt)
├── Mobile application.md        # Mobile overview, release links & quick reference
├── nexus_remote.spec            # PyInstaller folder build spec (used by Setup installer)
├── nexus_remote_onefile.spec    # PyInstaller standalone Portable EXE build spec
└── *.md                         # Requirements, Architecture, API, Security & Release Docs
```

</details>

---

## 📚 Documentation Index

<details open>
<summary>Desktop & Shared Specifications</summary>

| Document | Topic |
| :--- | :--- |
| [SYSTEM_ARCHITECTURE.md](SYSTEM_ARCHITECTURE.md) | 7-layer architecture & data flow |
| [API_SPECIFICATION.md](API_SPECIFICATION.md) | Versioned `1.0` REST + WSS JSON-RPC protocol |
| [SECURITY_DESIGN.md](SECURITY_DESIGN.md) & [SECURITY_GUIDE.md](SECURITY_GUIDE.md) | TLS pinning, RBAC, DPAPI, replay & rate-limit defense |
| [DATABASE_DESIGN.md](DATABASE_DESIGN.md) | SQLite WAL schema & repositories |
| [INSTALLATION_GUIDE.md](INSTALLATION_GUIDE.md) & [USER_GUIDE.md](USER_GUIDE.md) | Installation, pairing & usage walkthrough |
| [TEST_REPORT.md](TEST_REPORT.md) & [RELEASE_NOTES.md](RELEASE_NOTES.md) | Automated verification & full changelog |
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) & [DEVELOPER_GUIDE.md](DEVELOPER_GUIDE.md) | Diagnostics & contributor guide |
| [ADVERTISEMENT.md](ADVERTISEMENT.md) | Sample project advertisement poster, launch posts & video demo script |

</details>

<details>
<summary>Android Mobile Specifications</summary>

| Document | Topic |
| :--- | :--- |
| [Mobile application.md](Mobile%20application.md) & [mobile/README.md](mobile/README.md) | Android companion overview & build commands |
| [DESIGN_REVIEW.md](mobile/documentation/DESIGN_REVIEW.md) | Android 17 / Material 3 Expressive design tokens & audit |
| [MOBILE_ARCHITECTURE.md](mobile/documentation/MOBILE_ARCHITECTURE.md) | Clean Architecture + MVVM + Hilt DI layout |
| [MOBILE_SECURITY_DESIGN.md](mobile/documentation/MOBILE_SECURITY_DESIGN.md) | TrustManager TLS pinning, Keystore & Biometric gate |
| [DESKTOP_INTEGRATION.md](mobile/documentation/DESKTOP_INTEGRATION.md) | Screen-to-API matrix & host compatibility |
| [MOBILE_TEST_REPORT.md](mobile/documentation/MOBILE_TEST_REPORT.md) & [DEVELOPMENT_STATUS.md](mobile/documentation/DEVELOPMENT_STATUS.md) | Android unit/instrumentation reports & milestones |

</details>
