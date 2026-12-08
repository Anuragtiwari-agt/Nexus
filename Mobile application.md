# NEXUS Remote — Android Mobile Application

[![Latest Release: v1.1.0](https://img.shields.io/badge/Latest%20Release-v1.1.0%20Stable-35C5F4.svg)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0)
[![Platform: Android 10+](https://img.shields.io/badge/Platform-Android%2010%2B%20(API%2029%2B)-3DDC84.svg)](mobile/)
[![Kotlin: 2.2.10](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg)](https://kotlinlang.org)
[![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3%20Expressive-4285F4.svg)](mobile/documentation/DESIGN_REVIEW.md)
[![Tests: 14 Unit Passed](https://img.shields.io/badge/Tests-14%20Unit%20Passed-22C55E.svg)](mobile/documentation/MOBILE_TEST_REPORT.md)

The **NEXUS Remote Mobile Application** is a native Kotlin & Jetpack Compose Android controller inside [`mobile/`](mobile/) built to securely pair with and control the **NEXUS Remote Windows Desktop Host Agent** (`app/`).

---

## 📱 Mobile Downloads (Latest First)

| Version | Status | Artifact | Download | Notes |
| :---: | :---: | :--- | :--- | :--- |
| **`v1.1.0`** | **`Latest • Recommended`** | **Android Companion APK** | [`NEXUS_Remote_Android_v1.1.0.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0/NEXUS_Remote_Android_v1.1.0.apk) | Signed R8-minified APK (`versionCode 3`, APK Signature Scheme v2). Directly installable on Android 10+ phones. *(71.0 MB)* |
| `v1.0.0` | `Previous` | Initial Android APK | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Initial `v1.0.0` debug-signed APK. |

---

## Key Capabilities

- **Android 17 / Material 3 Expressive UI:** Dark (`#10121C` / `#181C29` / `#222B3A` / `#293447`), Light, System themes, Android 12+ Dynamic Color, custom accent presets (`SKY`, `MINT`, `VIOLET`), tabular numerals (`tnum`), and adaptive 6-tab `NavigationBar` / `NavigationRail`.
- **Zero-Trust Security & Easy Pairing:** CameraX + ML Kit QR scanner, 1-tap mDNS host selection + 6-digit PIN pairing with automatic TLS probe, SHA-256 certificate pinning (`PinnedFingerprintTrustManager`), Android Keystore + `EncryptedSharedPreferences`, optional `BiometricPrompt` lock, and RBAC permission guards.
- **Full Remote Control:** 50 Hz coalesced touchpad, Unicode virtual keyboard with sticky modifiers & Windows shortcuts, adaptive JPEG WSS screen viewer (`screen.capture_frame`) with zoom/pan & screenshot save, sandboxed file manager with SHA-256 verification, live hardware charts, running window/app control, media transport, privacy-gated clipboard sync, and 2-step challenge power management.

---

## Source Location & Documentation

- **Android Studio Project Root:** [`mobile/`](mobile/)
- **Mobile README & Build Commands:** [`mobile/README.md`](mobile/README.md)
- **UI/UX Redesign & Component Spec:** [`mobile/documentation/DESIGN_REVIEW.md`](mobile/documentation/DESIGN_REVIEW.md)
- **Architecture & Security:** [`mobile/documentation/MOBILE_ARCHITECTURE.md`](mobile/documentation/MOBILE_ARCHITECTURE.md) • [`mobile/documentation/MOBILE_SECURITY_DESIGN.md`](mobile/documentation/MOBILE_SECURITY_DESIGN.md)
- **Test Report & Status:** [`mobile/documentation/MOBILE_TEST_REPORT.md`](mobile/documentation/MOBILE_TEST_REPORT.md) • [`mobile/documentation/DEVELOPMENT_STATUS.md`](mobile/documentation/DEVELOPMENT_STATUS.md)
