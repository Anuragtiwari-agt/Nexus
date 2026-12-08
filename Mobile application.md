# NEXUS Remote — Android Mobile Application

[![Release: v1.0.0 (Stable)](https://img.shields.io/badge/Release-v1.0.0%20Stable-blueviolet.svg)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.0.0)
[![Beta: v1.1.0-beta.1](https://img.shields.io/badge/Beta-v1.1.0--beta.1-orange.svg)](https://github.com/Anuragtiwari-agt/Nexus/releases/tag/v1.1.0-beta.1)
[![Platform: Android 10+](https://img.shields.io/badge/Platform-Android%2010%2B%20(API%2029%2B)-3DDC84.svg)](mobile/)
[![Kotlin: 2.2.10](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg)](https://kotlinlang.org)
[![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3%20Expressive-4285F4.svg)](mobile/documentation/DESIGN_REVIEW.md)
[![Tests: 14 Unit + 3 UI](https://img.shields.io/badge/Tests-14%20Unit%20%2B%203%20UI-22C55E.svg)](mobile/documentation/MOBILE_TEST_REPORT.md)

The **NEXUS Remote Mobile Application** is a native Kotlin & Jetpack Compose Android controller inside [`mobile/`](mobile/) built to securely pair with and control the **NEXUS Remote Windows Desktop Host Agent** (`app/`).

---

## Downloads (GitHub Releases)

| Status | Artifact | File | Notes |
| :--- | :--- | :--- | :--- |
| **`Recommended` (Stable)** | **Android Companion APK (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_debug.apk) | Stable installable build (`Recommended` for direct sideload installation on Android 10+ phones). |
| `Beta` (Testing) | **Android Companion APK (v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk) | Beta testing APK with 1-tap mDNS host selection, PIN-only pairing, auto TLS probe, and DHCP IP auto-refresh. |
| `Beta` (Unsigned Release) | **Android Release APK (R8, v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk) | R8-shrunk unsigned beta binary (requires keystore signing before device installation). |
| `Beta` (Store Bundle) | **Android App Bundle (v1.1.0-beta.1)** | [`NEXUS_Remote_Android_v1.1.0-beta.1-release.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.1.0-beta.1/NEXUS_Remote_Android_v1.1.0-beta.1-release.aab) | Beta release Android App Bundle (`bundleRelease`). |
| `Unsigned Release` (Stable) | **Android Release APK (R8, v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0_release_unsigned.apk`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0_release_unsigned.apk) | Stable R8-shrunk unsigned release binary. |
| `Store Bundle` (Stable) | **Android App Bundle (v1.0.0)** | [`NEXUS_Remote_Android_v1.0.0.aab`](https://github.com/Anuragtiwari-agt/Nexus/releases/download/v1.0.0/NEXUS_Remote_Android_v1.0.0.aab) | Stable release bundle format. |

---

## Key Capabilities

- **Android 17 / Material 3 Expressive UI:** Dark (`#10121C` / `#181C29` / `#222B3A` / `#293447`), Light, System themes, Android 12+ Dynamic Color, custom accent presets (`SKY`, `MINT`, `VIOLET`), tabular numerals (`tnum`), and adaptive 6-tab `NavigationBar` / `NavigationRail`.
- **Zero-Trust Security & Pairing:** CameraX + ML Kit QR code scanner & manual Host/PIN/Token pairing, TLS 1.3/1.2 with SHA-256 certificate pinning (`PinnedFingerprintTrustManager`), Android Keystore + `EncryptedSharedPreferences`, optional `BiometricPrompt` lock, and RBAC permission guards.
- **Full Remote Control:** 50 Hz coalesced touchpad, Unicode virtual keyboard with sticky modifiers & Windows shortcuts, adaptive JPEG WSS screen viewer (`screen.capture_frame`) with zoom/pan & screenshot save, sandboxed file manager with SHA-256 verification, live hardware charts, running window/app control, media transport, privacy-gated clipboard sync, and 2-step challenge power management.

---

## Source Location & Documentation

- **Android Studio Project Root:** [`mobile/`](mobile/)
- **Mobile README & Build Commands:** [`mobile/README.md`](mobile/README.md)
- **UI/UX Redesign & Component Spec:** [`mobile/documentation/DESIGN_REVIEW.md`](mobile/documentation/DESIGN_REVIEW.md)
- **Architecture & Security:** [`mobile/documentation/MOBILE_ARCHITECTURE.md`](mobile/documentation/MOBILE_ARCHITECTURE.md) • [`mobile/documentation/MOBILE_SECURITY_DESIGN.md`](mobile/documentation/MOBILE_SECURITY_DESIGN.md)
- **Test Report & Status:** [`mobile/documentation/MOBILE_TEST_REPORT.md`](mobile/documentation/MOBILE_TEST_REPORT.md) • [`mobile/documentation/DEVELOPMENT_STATUS.md`](mobile/documentation/DEVELOPMENT_STATUS.md)
