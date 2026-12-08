# NEXUS Remote Android — Test Execution Report
**Document:** `mobile/documentation/MOBILE_TEST_REPORT.md`  
**Execution Date:** 2026-12-08  
**App Version:** `1.1.0` (`com.nexusremote`, `versionCode 3`)  
**Scope & Honesty Note:** This report strictly separates JVM mocked/local unit tests, Android Emulator instrumented Compose UI tests, and live Windows-to-Android physical device testing.

---

## 1. Executed Test Summary

| Suite / Environment | Command Executed | Passed | Failed | Skipped | Status |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **JVM Unit, Security & MockWebServer Tests** | `.\gradlew.bat testDebugUnitTest` | **14** | 0 | 0 | **PASS** |
| **Desktop Host Agent Test Suite (`pytest`)** | `pytest -v --tb=short` | **45** | 0 | 0 | **PASS** |
| **Compose UI Instrumented Tests** (`medium_phone(AVD) - 16`, `emulator-5554`) | `.\gradlew.bat connectedDebugAndroidTest` *(v1.0.0 UI baseline)* | **3** | 0 | 0 | **PASS** |
| **ADB Install & Launch Smoke Test (`v1.1.0` Signed Release APK)** (`emulator-5554`) | `adb install -r NEXUS_Remote_Android_v1.1.0-release.apk` + `am start` | **1** | 0 | 0 | **PASS** (`PID 2233`, `v2` sig verified via `apksigner`) |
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
- Verified `mobile\app\build\outputs\apk\release\NEXUS_Remote_Android_v1.1.0-release.apk` with `apksigner verify` (`APK Signature Scheme v2: true`, RSA-2048).
- Installed signed release APK via `adb install -r` -> `Performing Streamed Install / Success`.
- Launched `com.nexusremote/.MainActivity` cleanly (`LaunchState: COLD`, `PID 2233`, zero `AndroidRuntime` crashes).

---

## 4. Build Verification Artifacts

| Output Artifact | Task | Size (Bytes) | Status |
| :--- | :--- | ---: | :--- |
| `mobile/app/build/outputs/apk/release/NEXUS_Remote_Android_v1.1.0-release.apk` | `assembleRelease` (R8 Minified, Signed v2) | 70,997,071 | Built & Emulator-Verified *(also published as `NEXUS_Remote_Android_v1.1.0.apk`)* |
| `installer_output/NEXUS_Remote_Desktop_Setup_v1.1.0.exe` | `ISCC.exe nexus_setup.iss` | 51,982,346 | Built (`v1.1.0` Windows Desktop Setup) |
| `dist/NEXUS_Remote_Desktop_Portable_v1.1.0.exe` | `pyinstaller nexus_remote_onefile.spec` | 71,483,351 | Built (`v1.1.0` Windows Desktop Portable) |
