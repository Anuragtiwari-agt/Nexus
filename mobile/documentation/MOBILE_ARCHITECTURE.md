# NEXUS Remote — Android Clean Architecture & Package Design
**Document:** `mobile/documentation/MOBILE_ARCHITECTURE.md`  
**Version:** 1.0.0  
**Pattern:** Clean Architecture + MVVM + Unidirectional Data Flow (UDF)

---

## 1. Six-Layer Architectural Model

```text
+------------------------------------------------------------------------------+
| 1. PRESENTATION LAYER (Jetpack Compose + Material 3 + ViewModels)            |
|    - Screens & Feature Composables (19 screens in features/*)                |
|    - Stateful ViewModels exposing StateFlow<UiState> & SharedFlow<UiEffect>  |
|    - Navigation Compose (Bottom Bar + Nested Tool Routes)                    |
|    - Reusable Design System Components (core/theme, core/components)         |
+------------------------------------------------------------------------------+
                                      | Invokes Use Cases
+------------------------------------------------------------------------------+
| 2. DOMAIN LAYER (Pure Kotlin — Zero Android Framework Imports)               |
|    - Domain Models (PairedComputer, TelemetryMetrics, RemoteFile, etc.)      |
|    - Repository Interfaces (PairingRepository, RemoteControlRepository...)   |
|    - Use Cases (PairDeviceUseCase, SendMouseDeltaUseCase, CaptureFrame...)   |
+------------------------------------------------------------------------------+
                                      | Implemented By
+------------------------------------------------------------------------------+
| 3. DATA LAYER (Repositories & Mappers)                                       |
|    - Repository Implementations coordinating Network, Security, & Local DB     |
|    - DTO <-> Domain Mappers & Client-side File Transfer Coordinator          |
+------------------------------------------------------------------------------+
         |                               |                               |
         v                               v                               v
+-------------------+         +---------------------+         +------------------+
| 4. NETWORK LAYER  |         | 5. SECURITY LAYER   |         | 6. PERSISTENCE   |
| - OkHttp Client   |         | - PinningTrustMgr   |         | - Room Database  |
|   w/ Cert Pinning |         | - EncryptedPrefs    |         |   (Devices, Logs)|
| - Retrofit REST   |         | - Android Keystore  |         | - DataStore Prefs|
| - WSS Session Mgr |         | - EcKeyPairManager  |         |   (UI Settings)  |
| - Protocol Envelopes        | - BiometricLockMgr  |         +------------------+
| - NsdManager mDNS |         +---------------------+
| - WebRTC Abstract.|
+-------------------+
```

---

## 2. Module & Package Structure (`mobile/`)

```text
mobile/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/
│       │   └── java/com/nexusremote/
│       │       ├── NexusRemoteApp.kt                  # @HiltAndroidApp
│       │       ├── MainActivity.kt                    # Single-Activity Compose host + Biometric gate
│       │       ├── core/
│       │       │   ├── components/                    # NexusCard, StatusBadge, MetricGauge, ConfirmDialog
│       │       │   ├── constants/                     # ProtocolConstants, AppConstants
│       │       │   ├── navigation/                    # Screen routes, BottomNav, AppNavHost
│       │       │   ├── service/                       # RemoteSessionForegroundService
│       │       │   ├── theme/                         # Color (#101722, #1B2735, #202D3D, #38BDF8), Type
│       │       │   └── utils/                         # Formatting, Throttle, Sha256Utils
│       │       ├── data/
│       │       │   ├── local/                         # Room DB, DAOs, Entities, DataStore
│       │       │   ├── models/                        # Mappers
│       │       │   ├── remote/                        # RemoteDataSource adapters
│       │       │   └── repositories/                  # Repository implementations
│       │       ├── domain/
│       │       │   ├── models/                        # Pure Kotlin domain entities
│       │       │   ├── repositories/                  # Repository interfaces
│       │       │   └── usecases/                      # Business use cases
│       │       ├── network/
│       │       │   ├── api/                           # Retrofit interfaces + TrustManager factory
│       │       │   ├── discovery/                     # Android NsdManager LAN discovery
│       │       │   ├── protocol/                      # Exact Desktop JSON Envelopes & Action DTOs
│       │       │   ├── webrtc/                        # ScreenStreamTransport + AdaptiveJpeg / WebRtc stub
│       │       │   └── websocket/                     # OkHttp WebSocket Session Manager & Correlator
│       │       ├── security/
│       │       │   ├── authentication/                # Handshake & BiometricPrompt manager
│       │       │   ├── device_identity/               # Client ECDSA/UUID identity generator
│       │       │   ├── permissions/                   # RBAC scope checker matching desktop rbac.py
│       │       │   └── secure_storage/                # Android Keystore + EncryptedSharedPreferences
│       │       ├── features/
│       │       │   ├── splash/
│       │       │   ├── onboarding/
│       │       │   ├── pairing/                       # QR Scanner (CameraX+MLKit) & Manual entry
│       │       │   ├── devices/                       # Device Selection & Connected Devices
│       │       │   ├── dashboard/
│       │       │   ├── remote_mouse/
│       │       │   ├── keyboard/
│       │       │   ├── screen_mirror/
│       │       │   ├── file_manager/
│       │       │   ├── system_monitor/
│       │       │   ├── power_control/
│       │       │   ├── app_manager/
│       │       │   ├── media_control/
│       │       │   ├── clipboard/
│       │       │   ├── activity_logs/
│       │       │   ├── permissions/
│       │       │   ├── settings/
│       │       │   └── about/
│       │       └── di/                                # Hilt Modules (Network, Storage, Repo)
│       ├── test/                                      # JUnit 4 + MockK + Coroutines Test
│       └── androidTest/                               # Compose UI Test + Hilt + Room instrumented tests
├── documentation/
├── gradle/
│   └── libs.versions.toml                             # Gradle Version Catalog
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

---

## 3. Concurrency, Threading & State Model

1. **Dispatchers:**
   - `Dispatchers.IO`: OkHttp REST/WebSocket frames, Room queries, SAF file streaming, SHA-256 hashing.
   - `Dispatchers.Default`: Telemetry chart transformations, touch-to-desktop coordinate mapping, JPEG bitmap decoding.
   - `Dispatchers.Main`: Compose state collection (`collectAsStateWithLifecycle`) and UI rendering.
2. **WebSocket Request-Response Correlator:**
   - Outgoing `CommandRequestEnvelope` generates a unique UUIDv4 `request_id` and stores a `CompletableDeferred<CommandResponseEnvelope>` in a `ConcurrentHashMap`.
   - Incoming `CommandResponseEnvelope` completes the matching deferred; configurable timeout (default 10s, 30s for `file.get_metadata` / `screen.capture_frame`) cancels stale waiters cleanly.
   - Incoming `ProtocolEventEnvelope` (`event_type = "telemetry.update"`) is emitted to a `SharedFlow<TelemetryMetrics>` (`extraBufferCapacity = 16`, `DROP_OLDEST`).
3. **Mouse Event Coalescing:**
   - Touchpad pointer deltas accumulate in an atomic `(dx, dy)` buffer and flush at a fixed 50 Hz cadence (20 ms ticks) to keep packet overhead low and prevent hitting desktop's 120/sec rate limiter.
4. **Foreground Service Lifecycle:**
   - `RemoteSessionForegroundService` starts **only** when an active desktop control session connects and the user enables persistent background session or enters remote control; stops immediately on explicit user Disconnect or Notification action button click.

---

## 4. Navigation Architecture (19 Screens)

### Pre-Session Routes
1. `SplashScreen` -> checks biometric lock & paired devices -> routes to `OnboardingScreen` (if first launch), `DeviceSelectionScreen` (if paired devices exist), or `DashboardScreen` (if auto-reconnect enabled).
2. `OnboardingScreen` -> Welcome & local encrypted setup -> navigates to `DevicePairingScreen`.
3. `DevicePairingScreen` -> CameraX + ML Kit QR scanner + Manual entry tab + Desktop approval polling.
4. `DeviceSelectionScreen` -> List paired computers + mDNS LAN discovery scanner.

### Active Session Shell (Bottom Navigation Bar)
- **Tab 1 — `DashboardScreen`**: Host status, metrics summary, quick-action grid, connection pill, reconnect/disconnect.
- **Tab 2 — `RemoteMouseScreen`** (with top switch/shortcut to **`KeyboardScreen`** & **`ScreenMirrorScreen`**).
- **Tab 3 — `FileManagerScreen`**: Sandboxed root browser, upload/download progress, search/sort.
- **Tab 4 — `ToolsHub` / Secondary Navigation** providing structured cards to:
  - `SystemMonitorScreen`
  - `PowerControlScreen`
  - `AppManagerScreen`
  - `MediaControlScreen`
  - `ClipboardScreen`
  - `ConnectedDevicesScreen`
  - `ActivityHistoryScreen`
  - `PermissionsScreen`
  - `SettingsScreen`
  - `AboutScreen`
