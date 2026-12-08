# NEXUS Remote Android — Test Execution Report
**Document:** `mobile/documentation/MOBILE_TEST_REPORT.md`  
**Execution Date:** 2026-12-07  
**App Version:** `1.1.0-beta.1` (`com.nexusremote`, `versionCode 2`)  
**Scope & Honesty Note:** This report strictly separates JVM mocked/local unit tests, Android Emulator instrumented Compose UI tests, and live Windows-to-Android physical device testing.

---

## 1. Executed Test Summary

| Suite / Environment | Command Executed | Passed | Failed | Skipped | Status |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **JVM Unit, Security & MockWebServer Tests** | `.\gradlew.bat testDebugUnitTest` | **14** | 0 | 0 | **PASS** |
| **Desktop Host Agent Test Suite (`pytest`)** | `pytest -v --tb=short` | **45** | 0 | 0 | **PASS** |
| **Compose UI Instrumented Tests** (`medium_phone(AVD) - 16`, `emulator-5554`) | `.\gradlew.bat connectedDebugAndroidTest` *(v1.0.0 UI baseline)* | **3** | 0 | 0 | **PASS** |
| **ADB Install & Launch Smoke Test** (`emulator-5554`) | `adb install -r app-debug.apk` + `am start` | **1** | 0 | 0 | **PASS** (Onboarding -> Devices -> Pairing verified) |
| **Live Physical Phone <-> Windows Host E2E** | Manual physical device QR scan | — | — | — | **Not Yet Executed** *(Requires physical smartphone on same Wi-Fi LAN)* |

---

## 2. JVM Unit, Security & MockWebServer Tests (`testDebugUnitTest`)

1. **`QrPayloadParserTest`** (`4 tests`, `0 failures`, `0 errors`):
   - `valid desktop QR payload parses cleanly`
   - `expired QR payload returns Expired`
   - `incompatible protocol version returns Invalid`
   - `malformed JSON returns Invalid`
2. **`ProtocolAndSecurityTest`** (`5 tests`, `0 failures`, `0 errors`):
   - `command and response envelopes serialize matching desktop schema`
   - `pinned trust manager accepts matching sha256 fingerprint`
   - `pinned trust manager rejects mismatched certificate fingerprint`
   - `pinned trust manager rejects empty certificate chain`
   - `rbac permission checker enforces runtime scopes files apps screen`
3. **`MockWebServerIntegrationTest`** (`1 test`, `0 failures`, `0 errors`):
   - `discovery and pairing endpoints parse desktop JSON contracts accurately` (`GET /api/v1/discovery/info`, `POST /api/v1/pairing/request` w/ QR token & PIN-only, `GET /api/v1/pairing/status/{approval_id}`)
4. **`ViewModelUnitTest`** (`4 tests`, `0 failures`, `0 errors`):
   - `keyboard keyNameToVk maps function, navigation, and alphanumeric keys accurately`
   - `format utils formats uptime and byte sizes cleanly`
   - `power view model executes lock and 2-step challenge shutdown`
   - `pairing view model auto-probes host and submits pin-only pairing cleanly`

---

## 3. Emulator Compose UI Instrumented Tests (`connectedDebugAndroidTest`)

Executed on **`medium_phone(AVD) - 16`** (`emulator-5554`, `x86_64`, API 36):

1. **`ComposeUiScreensTest.toolsHubScreen_displaysAllExpectedControlTools`** (`19.799s`) — **PASS**
2. **`ComposeUiScreensTest.expressiveComponents_renderHostStatusMetricsAndBottomNav`** (`8.954s`) — **PASS**
3. **`ComposeUiScreensTest.aboutScreen_displaysVersionAndProtocol`** (`13.893s`) — **PASS**

### Emulator APK Install & Launch Verification
- Installed `mobile\app\build\outputs\apk\debug\app-debug.apk` via `adb install -r` -> `Performing Streamed Install / Success`.
- Launched `com.nexusremote.debug/com.nexusremote.MainActivity` cleanly (`LaunchState: COLD`) and verified Onboarding -> Select Computer -> Pair Windows PC navigation with visual `screencap` inspection.

---

## 4. Build Verification Artifacts

| Output Artifact | Task | Size (Bytes) | Status |
| :--- | :--- | ---: | :--- |
| `mobile/app/build/outputs/apk/debug/NEXUS_Remote_Android_v1.1.0-beta.1-debug.apk` | `assembleDebug` | 143,143,573 | Built (`1.1.0-beta.1`) |
| `mobile/app/build/outputs/apk/release/NEXUS_Remote_Android_v1.1.0-beta.1-release-unsigned.apk` | `assembleRelease` (R8 Minified) | 70,984,787 | Built (`1.1.0-beta.1`, `lintVitalRelease` clean) |
| `mobile/app/build/outputs/bundle/release/NEXUS_Remote_Android_v1.1.0-beta.1-release.aab` | `bundleRelease` | 37,629,083 | Built (`1.1.0-beta.1`) |
| `installer_output/NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe` | `ISCC.exe nexus_setup.iss` | 51,986,160 | Built (`1.1.0-beta.1` Windows Desktop Setup) |
| `dist/NEXUS_Remote_Desktop_Portable_v1.1.0-beta.1.exe` | `pyinstaller nexus_remote_onefile.spec` | 71,482,593 | Built (`1.1.0-beta.1` Windows Desktop Portable) |
