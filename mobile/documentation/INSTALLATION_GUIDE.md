# NEXUS Remote Android — Installation & Build Guide
**Document:** `mobile/documentation/INSTALLATION_GUIDE.md`

---

## 1. Installing Pre-Built APKs

### Option A: Using ADB (Emulator or USB-Debugging Device)
```powershell
adb install -r mobile\app\build\outputs\apk\debug\app-debug.apk
```
For release builds (after signing with a release keystore):
```powershell
adb install -r mobile\app\build\outputs\apk\release\app-release.apk
```

### Option B: Direct APK Sideload on Physical Phone
1. Copy `app-debug.apk` (or signed `app-release.apk`) to your Android 10+ smartphone.
2. Tap the APK in **Files** and allow **"Install unknown apps"** if prompted.
3. Launch **NEXUS Remote**.

---

## 2. Building from Source (Android Studio / Gradle CLI)

### Configure SDK & JDK
- `mobile/local.properties` sets `sdk.dir=C:\\Users\\ANURAG TIWARI\\AppData\\Local\\Android\\Sdk`.
- Set `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`.

### Build Commands
```powershell
cd mobile
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Debug APK
.\gradlew.bat assembleDebug

# Release APK (R8 minified)
.\gradlew.bat assembleRelease

# Android App Bundle (Google Play format)
.\gradlew.bat bundleRelease
```

### Signing Release Artifacts Safely
Never commit `.jks` keystores or passwords into Git (`.gitignore` excludes `*.jks`, `*.keystore`, `keystore.properties`). Pass release signing parameters through environment variables:
```powershell
$env:NEXUS_KEYSTORE_PATH = "C:\secure\nexus-release.jks"
$env:NEXUS_KEYSTORE_PASSWORD = "<store-pass>"
$env:NEXUS_KEY_ALIAS = "nexus"
$env:NEXUS_KEY_PASSWORD = "<key-pass>"
.\gradlew.bat assembleRelease bundleRelease
```
