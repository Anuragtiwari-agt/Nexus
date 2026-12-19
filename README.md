<a id="top"></a>

<div align="center">

<img src=".github/assets/nexus-hero.svg" alt="NEXUS Remote — Animated Liquid Glass Hero Banner" width="100%" />

<br/><br/>

[![Latest Release: v2.0.2](https://img.shields.io/badge/Latest%20Release-v2.0.2%20Liquid%20Glass-43C8FF?style=for-the-badge&logo=github)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v2.0.2)
[![Desktop: Windows 10 & 11](https://img.shields.io/badge/Desktop-v2.0.2%20Windows%20Installer-0078D6?style=for-the-badge&logo=windows)](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Desktop_Setup_v2.0.2.exe)
[![Mobile: Android 10+](https://img.shields.io/badge/Mobile-v2.0.0%20Android%20APK-56E5C0?style=for-the-badge&logo=android)](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Android_v2.0.0-release.apk)
[![License: MIT](https://img.shields.io/badge/License-MIT-A78BFA?style=for-the-badge)](LICENSE)

<br/>

[![Desktop Tests: 45 Passed](https://img.shields.io/badge/Desktop%20Tests-45%20Passed-32D583?style=flat-square&logo=pytest)](DESKTOP_UI_TEST_REPORT.md)
[![Mobile Tests: 14 Unit Passed](https://img.shields.io/badge/Mobile%20Tests-14%20Unit%20Passed-32D583?style=flat-square&logo=kotlin)](mobile/documentation/MOBILE_TEST_REPORT.md)
[![Protocol: v1.0 Direct LAN](https://img.shields.io/badge/Protocol-v1.0%20Direct%20LAN-43C8FF?style=flat-square)](API_SPECIFICATION.md)
[![Security: TLS 1.3 + SHA-256 Pin](https://img.shields.io/badge/Security-TLS%201.3%20%2B%20Pinning-56E5C0?style=flat-square)](SECURITY_DESIGN.md)

**Direct, zero-trust Windows PC control from your Android phone over local Wi-Fi — frosted Liquid Glass UI with zero cloud proxy.**

[Mobile Screen Video](#-mobile-screen-demo--liquid-glass-ui) • [Downloads & Releases](#-downloads--releases) • [Architecture](#-direct-wi-fi-architecture) • [Capabilities](#-platform-capabilities) • [Quick Start](#-quick-start-from-source) • [Documentation](#-documentation-index)

</div>

---

## 📱 Mobile & 💻 Desktop Application Showcase (GIFs & Video)

> Interactive walkthrough of the **Android Companion (`v2.0.0`)** Liquid Glass interface paired live with the **Windows Desktop Agent (`v2.0.2`)** — showcasing the frosted Telemetry Dashboard, 50 Hz Glass Touchpad, Live Desktop Screen Mirroring, and Sandboxed File Transfer Center.

| 1. Android Application (`v2.0.0` Liquid Glass) | 2. Windows Desktop Application (`v2.0.2` Liquid Glass) |
| :---: | :---: |
| <img src=".github/assets/nexus-android-app.gif" alt="NEXUS Remote Android v2.0.0 Application GIF" width="100%" /> | <img src=".github/assets/nexus-desktop-app.gif" alt="NEXUS Remote Desktop v2.0.2 Application GIF" width="100%" /> |
| **Android 10+ Companion (`APK`):** Dashboard telemetry, 50 Hz touchpad, desktop screen mirror, file manager & security toggles | **Windows 10/11 Host (`PySide6`):** Live sparklines, System Analytics, QR/PIN pairing, Remote Control, Security & Light/Dark glass |

<br/>

### ▶ Full Sample Mobile Screen Video

<div align="center">
  <a href=".github/assets/nexus-mobile-demo.mp4">
    <img src=".github/assets/nexus-mobile-demo-preview.gif" alt="NEXUS Remote Android v2.0.0 Liquid Glass Mobile Screen Walkthrough" width="100%" />
  </a>
  <br/>
  <sub><strong>▶ <a href="https://github.com/Anuragtiwari-agt/Nexus/raw/main/.github/assets/nexus-mobile-demo.mp4">Watch / Download HD Mobile Screen Sample Video (H.264 MP4 • 1280x720 • 14s • 1.64 MB)</a></strong></sub>
</div>

<br/>

<details>
<summary>Inspect Windows Desktop v2.0.2 Screenshot & Project Commercial Video</summary>

<br/>

#### Windows Desktop Host Agent (`v2.0.2` Liquid Glass)
<div align="center">
  <img src=".github/assets/nexus-desktop-v2.png" alt="NEXUS Remote Desktop v2.0.2 Liquid Glass Dashboard" width="100%" />
</div>

<br/>

#### Sample Advertisement Video & Poster
<div align="center">
  <a href=".github/assets/nexus-remote-promo.mp4">
    <img src=".github/assets/nexus-remote-promo-preview.gif" alt="NEXUS Remote Promotional Video Preview" width="100%" />
  </a>
  <br/>
  <sub><strong>▶ <a href="https://github.com/Anuragtiwari-agt/Nexus/raw/main/.github/assets/nexus-remote-promo.mp4">Download Promo Commercial (MP4 • 1.07 MB)</a> • <a href="ADVERTISEMENT.md">Full Copy-Ready Promo Kit</a></strong></sub>
</div>

<br/>

<div align="center">
  <img src=".github/assets/nexus-ad-poster.svg" alt="NEXUS Remote Showcase Poster" width="100%" />
</div>

</details>

---

## 📦 Downloads & Releases

<img src=".github/assets/nexus-releases-banner.svg" alt="Official Releases — Desktop v2.0.2 & Mobile v2.0.0 Liquid Glass" width="100%" />

> Browse all releases on the [**GitHub Releases Page**](https://github.com/Anuragtiwari-agt/Nexus/releases) or go directly to [**Release `v2.0.2` (Latest)**](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v2.0.2). Integrity hashes: [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/SHA256SUMS.txt).

### 💻 Desktop Application (Windows 10 / 11 — 64-bit)

| Version | Status | Package | Download | Highlights |
| :---: | :---: | :--- | :--- | :--- |
| **`v2.0.2`** | **`Latest • Recommended`** | **Windows Setup Installer** | [`NEXUS_Remote_Desktop_Setup_v2.0.2.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Desktop_Setup_v2.0.2.exe) | **Liquid Glass Edition**: 13-view PySide6 desktop shell (`#080C18`, live dark/light modes, cyan/mint/purple accents), real Win32/psutil CPU, GPU, RAM, storage & battery telemetry, Remote Control, Screen Mirroring, Security & Network centers, Transfer Center, and 7 persistent settings sections. *(52.1 MB)* |
| **`v2.0.2`** | `Latest • Portable` | **Portable Executable** | [`NEXUS_Remote_Desktop_Portable_v2.0.2.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Desktop_Portable_v2.0.2.exe) | Single-file standalone `.exe` — run from any folder or USB drive with zero setup. *(71.6 MB)* |

<details>
<summary>Previous Desktop Releases & Windows SmartScreen Verification</summary>

| Version | Status | File | Notes |
| :---: | :---: | :--- | :--- |
| `v1.1.1` | `Previous` | [`NEXUS_Remote_Desktop_Setup_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Setup_v1.1.1.exe) | `v1.1.1` Windows installer. |
| `v1.1.1` | `Previous` | [`NEXUS_Remote_Desktop_Portable_v1.1.1.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Desktop_Portable_v1.1.1.exe) | `v1.1.1` portable executable. |
| `v1.1.0` | `Previous` | [`NEXUS_Remote_Desktop_Setup_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Setup_v1.1.0.exe) | `v1.1.0` Windows installer. |
| `v1.1.0` | `Previous` | [`NEXUS_Remote_Desktop_Portable_v1.1.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Desktop_Portable_v1.1.0.exe) | `v1.1.0` portable executable. |
| `v1.0.0` | `Previous` | [`NEXUS_Remote_Setup_v1.0.0.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Setup_v1.0.0.exe) | Initial Windows installer. |
| `v1.0.0` | `Previous` | [`NEXUSRemote_Portable.exe`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUSRemote_Portable.exe) | Initial portable Windows binary. |

> **SmartScreen Notice:** Because this open-source build is not signed with a commercial Authenticode CA certificate, Windows may show `"Windows protected your PC"` on first run. Verify your file against [`SHA256SUMS.txt`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/SHA256SUMS.txt) (`Get-FileHash`) and choose **More info → Run anyway**.

</details>

---

### 📱 Mobile Application (Android 10+ / API 29+)

| Version | Status | Package | Download | Highlights |
| :---: | :---: | :--- | :--- | :--- |
| **`v2.0.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v2.0.0-release.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v2.0.2/NEXUS_Remote_Android_v2.0.0-release.apk) | **Liquid Glass Jetpack Compose Edition**: Signed release APK (`versionCode 4`) with frosted glass panels (`#080C18`), Android 12+ `RenderEffect` blur & Android 10+ surface fallbacks, floating pill navigation, hardware telemetry gauges, touchpad, and immersive fullscreen mirror viewer. *(70.9 MB)* |

<details>
<summary>Previous Mobile Releases</summary>

| Version | Status | File | Notes |
| :---: | :---: | :--- | :--- |
| `v1.1.0` | `Previous` | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.1/NEXUS_Remote_Android_v1.1.0.apk) | Previous Material 3 APK release (`v1.1.0`). |
| `v1.0.0` | `Previous` | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` installable APK. |

</details>

---

## 🔗 Direct Wi-Fi Architecture

<img src=".github/assets/nexus-lan-flow.svg" alt="NEXUS Remote Direct LAN Encrypted Architecture" width="100%" />

**Zero cloud middleman.** Your Windows workstation (`app/`) hosts a self-signed X.509 HTTPS + WebSocket (`/ws/v1/control`) server on port `8443`, broadcasts `_nexus-remote._tcp.` over mDNS, and pins its SHA-256 fingerprint inside the paired Android client (`mobile/`).

---

## ✨ Platform Capabilities

| Windows Desktop Host Agent (`app/`) | Android Mobile Companion (`mobile/`) |
| :--- | :--- |
| **PySide6 Liquid Glass Control Center (`v2.0.2`)** across 13 views, Dark/Light themes, Contextual Inspector & Windows System Tray | **Jetpack Compose Liquid Glass UI (`v2.0.0`)** (`#080C18` / `#43C8FF`), API 31+ `RenderEffect` blur & floating pill bottom bar |
| **Real Win32 & `psutil` Telemetry** reading actual CPU/GPU registry models, RAM, storage volumes, network throughput & battery state | **Live Hardware Gauges & Media Deck** showing desktop CPU, RAM, storage, throughput & media transport controls |
| **Main-Thread QR & PIN Pairing** with dynamic 180s QR payload, 6-digit PIN, multi-NIC LAN list & explicit Windows approval queue | **2-Tap QR Scan & mDNS Discovery** via CameraX QR scanner or LAN host picker + automatic pinned TLS validation |
| **Dedicated Control & Mirror Centers** for disconnecting sessions, toggling Emergency Input Cutoff & tuning stream FPS/quality | **50 Hz Touchpad, Unicode Keyboard & Fullscreen Mirror** with edge-to-edge desktop view and floating glass capsules |
| **Zero-Trust Security Defense** with per-device capability scopes, 120 req/s rate limit, 60s replay protection, DPAPI secrets & audit log | **Hardware Keystore & `BiometricPrompt` Gate** protecting paired tokens + SHA-256 file integrity verification |

---

## 🚀 Quick Start (From Source)

<details>
<summary>1. Windows Desktop Agent (Python 3.12 + PySide6 + FastAPI)</summary>

```powershell
# Activate virtual environment and start Desktop GUI agent
.\.venv\Scripts\Activate.ps1
python -m app.main

# Run all 45 desktop unit, integration, security & UI tests
$env:PYTHONPATH = "."
.\.venv\Scripts\python.exe -m pytest -v --tb=short

# Build Windows Setup EXE & Portable EXE
powershell -ExecutionPolicy Bypass -File "scripts\build_windows.ps1"
.\.venv\Scripts\pyinstaller.exe --noconfirm nexus_remote_onefile.spec
```

</details>

<details>
<summary>2. Android Mobile Application (Kotlin + Jetpack Compose + Gradle)</summary>

```powershell
cd mobile
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-21"

# Run Android JVM tests (14 tests)
.\gradlew.bat testDebugUnitTest

# Build signed R8-minified APK (NEXUS_Remote_Android_v2.0.0-release.apk)
.\gradlew.bat assembleRelease
```

</details>

<details>
<summary>3. Repository Structure</summary>

```text
Nexus/
├── .github/assets/              # Animated SVG banners, Desktop v2.0.2 screenshot & Mobile video demo
├── app/                         # Windows Desktop Host Agent (PySide6 Liquid Glass + FastAPI + Win32)
├── tests/                       # 45 automated unit, integration, security & Liquid Glass UI tests
├── installer/                   # Inno Setup 6 script & Windows PE version metadata
├── scripts/                     # Automated Windows test + PyInstaller + installer build script
├── mobile/                      # Android Companion App (Kotlin + Jetpack Compose Liquid Glass + Hilt)
├── nexus_remote.spec            # PyInstaller folder build spec (packaged into Setup installer)
├── nexus_remote_onefile.spec    # PyInstaller single-file Portable EXE build spec
└── *.md                         # Architecture, Design System, UI Test, Performance & Release Docs
```

</details>

---

## 📚 Documentation Index

<details open>
<summary>Desktop & Shared Specifications</summary>

| Document | Topic |
| :--- | :--- |
| [DESKTOP_DESIGN_SYSTEM.md](DESKTOP_DESIGN_SYSTEM.md) & [DESKTOP_COMPONENTS.md](DESKTOP_COMPONENTS.md) | Liquid Glass tokens, 4 elevation levels & 13 PySide6 widgets |
| [DESKTOP_UI_ARCHITECTURE.md](DESKTOP_UI_ARCHITECTURE.md) & [DESKTOP_UI_IMPLEMENTATION_PLAN.md](DESKTOP_UI_IMPLEMENTATION_PLAN.md) | 3-region Desktop shell architecture & phased execution |
| [DESKTOP_UI_TEST_REPORT.md](DESKTOP_UI_TEST_REPORT.md) & [DESKTOP_PERFORMANCE_REPORT.md](DESKTOP_PERFORMANCE_REPORT.md) | Desktop `v2.0.2` automated UI/functional tests & benchmarks |
| [SYSTEM_ARCHITECTURE.md](SYSTEM_ARCHITECTURE.md) | 7-layer architecture & data flow |
| [API_SPECIFICATION.md](API_SPECIFICATION.md) | Versioned `1.0` REST + WSS JSON-RPC protocol |
| [SECURITY_DESIGN.md](SECURITY_DESIGN.md) & [SECURITY_GUIDE.md](SECURITY_GUIDE.md) | TLS pinning, RBAC, DPAPI, replay & rate-limit defense |
| [DATABASE_DESIGN.md](DATABASE_DESIGN.md) | SQLite WAL schema & repositories |
| [INSTALLATION_GUIDE.md](INSTALLATION_GUIDE.md) & [USER_GUIDE.md](USER_GUIDE.md) | Installation, pairing & usage walkthrough |
| [RELEASE_NOTES.md](RELEASE_NOTES.md) & [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) | Official release notes & project milestones |
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) & [DEVELOPER_GUIDE.md](DEVELOPER_GUIDE.md) | Diagnostics & contributor guide |
| [ADVERTISEMENT.md](ADVERTISEMENT.md) | Promotional poster, social posts & demo script |

</details>

<details>
<summary>Android Mobile Specifications</summary>

| Document | Topic |
| :--- | :--- |
| [Mobile application.md](Mobile%20application.md) & [mobile/README.md](mobile/README.md) | Android companion overview & build commands |
| [DESIGN_REVIEW.md](mobile/documentation/DESIGN_REVIEW.md) | Android Liquid Glass / Material 3 design tokens |
| [MOBILE_ARCHITECTURE.md](mobile/documentation/MOBILE_ARCHITECTURE.md) | Clean Architecture + MVVM + Hilt DI layout |
| [MOBILE_SECURITY_DESIGN.md](mobile/documentation/MOBILE_SECURITY_DESIGN.md) | TrustManager TLS pinning, Keystore & Biometric gate |
| [DESKTOP_INTEGRATION.md](mobile/documentation/DESKTOP_INTEGRATION.md) | Screen-to-API matrix & host compatibility |
| [MOBILE_TEST_REPORT.md](mobile/documentation/MOBILE_TEST_REPORT.md) | Android unit & instrumentation test report |

</details>

---

<div align="center">

<img src=".github/assets/nexus-footer.svg" alt="NEXUS Remote Footer Banner" width="100%" />

<br/><br/>

[**⬆ Back to Top**](#top) • [**Latest Release (`v2.0.2`)**](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v2.0.2) • [**Releases**](https://github.com/Anuragtiwari-agt/Nexus/releases) • [**Issues**](https://github.com/Anuragtiwari-agt/Nexus/issues) • [**License (MIT)**](LICENSE)

<sub>Maintained by [**Anuragtiwari-agt**](https://github.com/Anuragtiwari-agt) • Built with Python, PySide6, FastAPI, Kotlin & Jetpack Compose • Zero cloud relay</sub>

</div>
