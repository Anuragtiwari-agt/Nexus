# NEXUS Remote — Android Testing Strategy
**Document:** `mobile/documentation/MOBILE_TESTING_STRATEGY.md`  
**Version:** 1.0.0

---

## 1. Test Pyramid & Frameworks

| Layer | Tools | Execution Target | Focus Areas |
| :--- | :--- | :--- | :--- |
| **Unit Tests** (`src/test/`) | JUnit 4, MockK, `kotlinx-coroutines-test`, Turbine, OkHttp `MockWebServer` | JVM (Local Host) | Envelope serialization, QR payload parser, TLS SHA-256 pinning verifier, coordinate mapper, pointer throttle, RBAC checker, Repositories, ViewModels. |
| **Security Tests** (`src/test/` & `src/androidTest/`) | JUnit 4 + MockK + `MockWebServer` w/ self-signed test certs | JVM / Emulator | Mismatched TLS fingerprint rejection, `4401` unauthenticated disconnect, `DEVICE_REVOKED` handling, `DUPLICATE_REQUEST_ID`, malformed JSON handling, 2-step shutdown token flow. |
| **UI Tests** (`src/androidTest/`) | Jetpack Compose UI Test (`createComposeRule`), Hilt Testing, Espresso | Android Emulator (`android-35` / `android-36`) | Onboarding navigation, manual pairing validation, dashboard state transitions (Loading/Connected/Error/Empty), touchpad/keyboard buttons, power confirm dialog, settings toggles. |
| **Live Integration Testing** | Emulator / Physical Device <-> Live Windows Host Agent (`NEXUSRemote.exe`) | Windows 11 + Android Emulator (`10.0.2.2:8443` / LAN IP) | Real REST discovery, real QR/manual pairing approval, WSS handshake, live telemetry, real `input.*` & `screen.capture_frame` verification, file upload/download SHA-256 check. |

---

## 2. Reporting Integrity Rules

1. **Zero Fabricated Results:** `MOBILE_TEST_REPORT.md` will strictly separate:
   - Executed JVM Unit & MockWebServer Security Tests
   - Executed Emulator Compose UI Tests
   - Live Desktop-to-Android Integration Verification (emulator `10.0.2.2` or physical device over Wi-Fi)
2. Every reported test suite must be executed directly via Gradle (`./gradlew testDebugUnitTest`, `./gradlew connectedDebugAndroidTest`) after the final code edit.
