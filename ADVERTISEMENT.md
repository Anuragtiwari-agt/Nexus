# NEXUS Remote — Sample Advertisements & Launch Promo Kit (`v1.1.0`)

Ready-to-use promotional posters, social posts, and demo scripts for sharing **NEXUS Remote** across GitHub, LinkedIn, X/Twitter, Discord, Reddit, and short-form video reels.

---

## 🎬 Sample Advertisement Video (`720p HD • 15.5s`)

<div align="center">
  <a href=".github/assets/nexus-remote-promo.mp4">
    <img src=".github/assets/nexus-remote-promo-preview.gif" alt="NEXUS Remote v1.1.0 Promotional Video" width="100%" />
  </a>
  <br/>
  <strong>▶ <a href=".github/assets/nexus-remote-promo.mp4">Download / Play HD Promo Video (`nexus-remote-promo.mp4`, 1280×720, 30 fps)</a></strong>
</div>

---

## 🎨 Animated Promotional Poster

<div align="center">
  <img src=".github/assets/nexus-ad-poster.svg" alt="NEXUS Remote — Your Windows PC. Right In Your Pocket." width="100%" />
</div>

---

## 1. Short Hero Taglines & One-Liners

- **Primary:** *Your Windows PC, right in your pocket — encrypted direct Wi-Fi control with zero cloud relay.*
- **Developer Pitch:** *Open-source Windows Desktop Host Agent (PySide6 + FastAPI/WSS) & Android Companion (Kotlin + Jetpack Compose) with TLS 1.3 SHA-256 certificate pinning.*
- **Privacy Hook:** *No middleman servers. No subscriptions. Your mouse, keyboard, screen stream, and files stay strictly on your own Wi-Fi.*

---

## 2. LinkedIn / Portfolio Launch Post

> **Introducing NEXUS Remote v1.1.0 — Direct, Zero-Trust Windows PC Control from Android (No Cloud Server in the Middle)**
>
> Tired of remote desktop tools routing your inputs and screen frames through third-party cloud relays?
>
> I built **NEXUS Remote**, a cross-platform Windows + Android remote controller engineered from the ground up with local-first security and a Material 3 Expressive mobile experience:
>
> 💻 **Windows Desktop Host Agent (`Python 3.12 + PySide6 + FastAPI`):**
> - Real-time 1 Hz hardware telemetry (CPU, RAM, Disk, Network, Battery)
> - Win32 native mouse, keyboard, window manager, media & 2-step challenge power controls
> - Whitelist-sandboxed file browser with SHA-256 verification & immutable SQLite audit log
>
> 📱 **Android Companion App (`Kotlin + Jetpack Compose + Hilt`):**
> - Android 17-inspired Material 3 Expressive dark/light UI + Dynamic Color
> - 2-tap LAN pairing via CameraX QR scan or mDNS auto-discovery + 6-digit PIN
> - 50 Hz precision touchpad, Unicode virtual keyboard, zoomable screen mirror, and SAF file transfers
>
> 🔒 **Security by Design:**
> - Embedded local HTTPS/WSS server over TLS 1.3 / 1.2 with exact SHA-256 certificate pinning
> - Per-device RBAC scopes, token-bucket rate limiting, Windows DPAPI + Android Keystore + Biometric lock
> - Verified with 45 Desktop `pytest` tests and 14 Android JVM unit/security/`MockWebServer` tests
>
> Grab the **Windows Installer / Portable EXE** and **Signed Android APK (`v1.1.0`)** free under MIT License:
> 👉 https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0
>
> `#AndroidDev` `#JetpackCompose` `#Python` `#CyberSecurity` `#OpenSource` `#Windows` `#RemoteControl`

---

## 3. X (Twitter) / Short Promo Post

> 🚀 Just shipped **NEXUS Remote v1.1.0** — control your Windows PC from your Android phone straight over local Wi-Fi!
>
> ✅ Zero cloud relay / zero subscriptions
> ✅ 2-tap pairing (QR or mDNS + 6-digit PIN)
> ✅ TLS 1.3 SHA-256 certificate pinning
> ✅ 50Hz touchpad, Unicode keyboard, live screen viewer, sandboxed file transfer & 2-step power lock
>
> Open-source (MIT) • Windows Setup/Portable + Signed Android APK 👇
> https://github.com/Anuragtiwari-agt/Nexus

---

## 4. Reddit / Discord Community Showcase (`r/selfhosted`, `r/androidapps`, `r/opensource`)

**Title:** `NEXUS Remote v1.1.0 — Open-source, zero-cloud Windows remote controller built with PySide6/FastAPI + Jetpack Compose (TLS pinned over local Wi-Fi)`

**Body:**
> Hey everyone! I built **NEXUS Remote** because I wanted a self-contained phone-to-Windows controller that never touches external servers or requires creating an account.
>
> **How it works:**
> - Run **NEXUS Remote Desktop** on Windows 10/11 — it starts a local TLS 1.3 FastAPI + WebSocket server and broadcasts via mDNS (`_nexus-remote._tcp.`).
> - Open **NEXUS Remote** on Android 10+ — tap your PC on Wi-Fi, enter the 6-digit PIN (or scan the QR code), and hit **Approve** on your desktop.
> - Control mouse (`50 Hz`), keyboard + Windows shortcuts, live screen viewer, media playback, running apps, sandboxed files, and lock/sleep/shutdown directly over your LAN.
>
> Both **Windows Installer / Portable EXE** and the **Signed Android APK (`v1.1.0`)** are live here:
> 🔗 Repo: https://github.com/Anuragtiwari-agt/Nexus
> 📦 Downloads: https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0
>
> Feedback and PRs are welcome!

---

## 5. 30-Second Video / Reel Promo Script

- **[0:00–0:05 | Hook]:** *(Show laptop across the room + phone in hand)*
  *"Want to control your Windows PC from bed — without sending a single packet through a cloud server?"*
- **[0:05–0:13 | Pairing]:** *(Show Desktop Device Pairing QR/PIN + Android tapping PC -> entering 6-digit PIN -> Approve)*
  *"Open NEXUS Remote on Windows and Android. Tap your PC on Wi-Fi, type the 6-digit PIN, hit Approve — locked with TLS 1.3 certificate pinning in seconds."*
- **[0:13–0:24 | Action Demo]:** *(Quick cuts: swiping touchpad, viewing live PC screen on phone, skipping media track, transferring a file, checking CPU chart)*
  *"Smooth 50 Hz touchpad, full keyboard shortcuts, live screen viewer, sandboxed file transfers, and real-time PC stats — all running straight over your own Wi-Fi."*
- **[0:24–0:30 | CTA]:** *(End card showing `NEXUS Remote v1.1.0` + GitHub link)*
  *"100% open-source under MIT. Download NEXUS Remote v1.1.0 for Windows and Android on GitHub now!"*
