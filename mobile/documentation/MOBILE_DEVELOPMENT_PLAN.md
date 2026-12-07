# NEXUS Remote — Android Development Plan & Roadmap
**Document:** `mobile/documentation/MOBILE_DEVELOPMENT_PLAN.md`  
**Version:** 1.0.0

---

## 1. Incremental Milestones & Acceptance Gates

| Milestone | Scope | Key Deliverables | Verification Gate |
| :--- | :--- | :--- | :--- |
| **M1: Phase 1 Analysis & Planning** | Inspect desktop codebase, validate API contracts, document gaps, architecture, security, test strategy. | 6 markdown specification docs in `mobile/documentation/`. | Architecture & gap review approved by user. |
| **M2: Project Scaffolding & Design System** | Gradle Kotlin DSL (`libs.versions.toml`), Hilt DI, Material 3 Theme (`#101722`, `#1B2735`, `#202D3D`, `#38BDF8`), Room + DataStore + Keystore storage, Navigation skeleton (19 routes). | Buildable Gradle project, reusable UI components, Splash/About/Settings base. | `./gradlew assembleDebug` succeeds with zero errors. |
| **M3: Networking, TLS Pinning & Device Pairing** | Custom `X509TrustManager` SHA-256 certificate pinning, Retrofit REST endpoints, mDNS `NsdManager`, CameraX + ML Kit QR scanner, Onboarding & Manual pairing, `DeviceSelectionScreen`. | End-to-end QR/Manual pairing against Windows host, persisted credentials. | Unit tests for pinning/QR parser + `./gradlew testDebugUnitTest`. |
| **M4: WebSocket Engine, Foreground Service & System Monitor** | OkHttp WSS client, `auth.handshake`, UUID correlator, heartbeat/reconnect, `RemoteSessionForegroundService`, `DashboardScreen`, `SystemMonitorScreen`. | Live PC telemetry displayed on Dashboard & System Monitor. | Protocol serialization & WebSocket lifecycle MockWebServer tests pass. |
| **M5: Input & Power Control** | `RemoteMouseScreen` (50 Hz coalesced pointer/scroll/buttons), `KeyboardScreen` (Unicode + modifiers + Windows shortcuts), `PowerControlScreen` (2-step challenge modal). | Responsive remote pointer, typing, lock/sleep/challenge shutdown/restart. | Unit tests for coordinate/delta throttling, VK codes & power challenge flow. |
| **M6: File Manager, App Manager, Media & Clipboard** | SAF upload/download w/ SHA-256 & cancellation, folder CRUD, `AppManagerScreen`, `MediaControlScreen`, privacy-gated `ClipboardScreen`. | Complete productivity & media control modules. | Unit tests for SAF stream checksum & RBAC guard checks. |
| **M7: Screen Viewing & Remote Connectivity Abstraction** | Adaptive `screen.capture_frame` live viewer w/ zoom/pan/aspect-preserved touch coordinates + `WebRtcScreenStream` & `RemoteRelay` Phase B interfaces. | Live Windows frame streaming with touch mouse interaction + clear Phase B boundaries. | Coordinate transformation unit tests + live frame integration test. |
| **M8: Devices, Permissions, Activity History & Biometric Lock** | `ConnectedDevicesScreen`, `PermissionsScreen`, `ActivityHistoryScreen`, `BiometricPrompt` app unlock, full Settings wiring. | Complete 19-screen feature set without stub buttons. | Compose UI tests + ViewModel test coverage. |
| **M9: Security Audit, Optimization & APK Packaging** | Release R8/ProGuard verification, certificate failure tests, emulator/device verification, `MOBILE_TEST_REPORT.md`, `INSTALLATION_GUIDE.md`, Debug/Release APKs + AAB. | Verified `app-debug.apk`, unsigned/signed release APK, AAB, final docs. | Full unit + UI test pass; valid APK verified via `aapt2`/`adb`. |

---

## 2. Risk Register & Mitigations

| Risk | Severity | Impact | Mitigation |
| :--- | :--- | :--- | :--- |
| **Self-Signed TLS Rejected by Android Network Security** | High | Connection fails silently or forces insecure `TrustAllCerts`. | Build dedicated `PinnedCertificateTrustManager` verifying SHA-256 leaf fingerprint extracted from QR/discovery against `MessageDigest.getInstance("SHA-256")` of peer cert; never disable verification globally. |
| **Android Keystore / EncryptedSharedPreferences Corrupted After Backup/Restore** | Medium | App crashes on launch reading invalid ciphertext. | Set `android:allowBackup="false"` in `AndroidManifest.xml` (or `fullBackupContent` exclusions) and wrap Keystore reads with clean recovery. |
| **Pointer Events Trigger Desktop Rate Limit (120/s)** | Medium | Desktop drops mouse moves with `RATE_LIMIT_EXCEEDED`. | Coalesce Compose `detectDragGestures` deltas and flush at fixed 20 ms (50 Hz) intervals when non-zero. |
| **Desktop Screen Capture Bandwidth Spikes** | Medium | Frame lag on high-DPI monitors over Wi-Fi. | Dynamically adjust `max_width` (720p/1080p) and JPEG `quality` (45–80) based on frame round-trip latency; pipeline single in-flight frame request. |
| **Google WebRTC / ML Kit Dependency Bloat or SDK Mismatch** | Medium | Build failures or oversized APK. | Use ML Kit bundled barcode model (`barcode-scanning`) and isolate WebRTC adapter cleanly behind `ScreenStreamTransport` verified with Gradle Version Catalog against Compile SDK 35. |
| **Gradle / Java 25 Compatibility Issue** | High | Notice bundled Android Studio JBR is OpenJDK 25.0.4! Older Gradle (< 8.13/9.x) or AGP may reject Java 25 bytecode/toolchain. | Detect exact Gradle compatibility during M2 scaffolding; configure Gradle 8.13+/8.14+ or install/use JDK 17/21 toolchain if AGP requires it so builds run reliably. |
