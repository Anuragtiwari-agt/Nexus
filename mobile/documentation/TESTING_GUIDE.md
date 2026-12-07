# NEXUS Remote Android — Testing Guide
**Document:** `mobile/documentation/TESTING_GUIDE.md`

---

## 1. Prerequisites
- Android Studio JBR / JDK 17+ (`JAVA_HOME`)
- Android SDK (`ANDROID_HOME` configured in `mobile/local.properties`)

## 2. Running JVM Unit, Security & MockWebServer Tests
```powershell
cd mobile
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest --info
```
Covers:
- `QrPayloadParserTest`: QR schema validation, TTL expiry, version rejection, malformed payload handling.
- `ProtocolAndSecurityTest`: Envelope serialization, SHA-256 `PinnedFingerprintTrustManager` pass/reject/empty chain checks, `RbacPermissionChecker`.
- `MockWebServerIntegrationTest`: REST discovery/pairing contract tests against local `MockWebServer`.
- `ViewModelUnitTest`: Keyboard VK mappings and `PowerControlViewModel` 2-step challenge flows.

## 3. Running Compose UI Instrumented Tests (Emulator / Device)
Ensure an Android emulator (e.g. `android-35` / `android-36`) or physical phone is connected (`adb devices`):
```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## 4. End-to-End Integration Testing With Windows Desktop Host
1. Launch `NEXUSRemote.exe` on Windows (`https://0.0.0.0:8443`).
2. From Android Emulator, use host loopback alias `10.0.2.2:8443`; from a physical Android phone on the same Wi-Fi, use mDNS auto-discovery or scan the QR code displayed on Windows -> **Device Pairing**.
3. Click **Approve** on the Windows Desktop UI.
4. Verify live CPU/RAM metrics, mouse touchpad movement, keyboard text typing, screen frame streaming, and sandboxed file download/upload.
