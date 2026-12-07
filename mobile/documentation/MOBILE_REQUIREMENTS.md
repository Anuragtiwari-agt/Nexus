# NEXUS Remote — Android Mobile Application Requirements
**Document:** `mobile/documentation/MOBILE_REQUIREMENTS.md`  
**Version:** 1.0.0  
**Target Platform:** Android 10 (API Level 29) and above (Target SDK 35 / Compile SDK 35)  
**Companion Host:** NEXUS Remote Desktop Agent v1.0.0 (Windows 10/11)

---

## 1. Purpose & Scope

**NEXUS Remote (Android)** is the mobile client controller for the **NEXUS Remote Desktop Agent** (`app/`). It enables an authorized Android smartphone to discover, pair with, monitor, and remotely control one or more Windows 10/11 computers over local Wi-Fi (and is architected for future Phase B remote internet connectivity).

The mobile application is completely decoupled from desktop internals and communicates strictly through the versioned HTTPS REST and WSS JSON-RPC (`protocol_version = "1.0"`) contracts implemented by the Windows agent.

---

## 2. Functional Requirements

### FR-01: Onboarding & Device Pairing
- **FR-01.1:** Provide a first-launch splash screen and concise multi-page onboarding flow introducing local encrypted pairing and permissions.
- **FR-01.2:** Support QR code scanning (CameraX + ML Kit Barcode Scanning) parsing the desktop QR JSON schema (`v`, `host`, `port`, `fps`, `token`, `pin`, `pc`, `exp`).
- **FR-01.3:** Validate pairing QR expiration (`exp`) client-side before sending requests.
- **FR-01.4:** Support manual pairing entry (Host IP, Port, PIN, and Token/QR JSON fallback; see `DESKTOP_INTEGRATION.md` Gap G-03 regarding PIN-only pairing).
- **FR-01.5:** Submit `POST /api/v1/pairing/request` and poll `GET /api/v1/pairing/status/{approval_id}` until `approved` or `rejected` on the desktop GUI.
- **FR-01.6:** Persist device credentials (`device_id`, `device_secret`, pinned TLS SHA-256 fingerprint, permissions) securely using Android Keystore-backed encrypted storage (`EncryptedSharedPreferences` / AES-256-GCM + Room metadata).
- **FR-01.7:** Support multiple paired Windows computers and device switching/naming/forgetting.

### FR-02: Network Discovery & Session Lifecycle
- **FR-02.1:** Discover desktop agents on the local Wi-Fi subnet via Android `NsdManager` browsing `_nexus-remote._tcp.`.
- **FR-02.2:** Support manual host/port connection and probe `GET /api/v1/discovery/info`.
- **FR-02.3:** Establish TLS 1.2/1.3 WebSocket connection to `wss://<host>:<port>/ws/v1/control` with explicit SHA-256 leaf/SPKI certificate fingerprint pinning (never disabling TLS verification).
- **FR-02.4:** Perform mandatory `auth.handshake` immediately after socket open; surface `UNAUTHORIZED`, `DEVICE_REVOKED`, and `INVALID_CREDENTIALS` clearly.
- **FR-02.5:** Maintain automatic exponential-backoff reconnection, heartbeat handling, and clean disconnect states.
- **FR-02.6:** Use a visible Android Foreground Service notification with a quick "Disconnect" action only while an active remote-control session is maintained across app backgrounding.
- **FR-02.7:** Clearly distinguish connection modes: `LOCAL_LAN`, `REMOTE_DIRECT` (Phase B placeholder), `REMOTE_RELAYED` (Phase B placeholder), and `DISCONNECTED`. Never fake internet connectivity.

### FR-03: Device Dashboard & System Monitoring
- **FR-03.1:** Display PC metadata (`computer_name`, `os_version`, LAN IP, connection type, active session ID, last heartbeat/communication timestamp).
- **FR-03.2:** Display live CPU %, RAM used/total GB & %, Disk used/total GB & %, Network Up/Down KB/s, Battery % & charging state, CPU logical core count, and formatted system uptime.
- **FR-03.3:** Subscribe via `system.subscribe_telemetry` (`telemetry.update` event) with automatic fallback polling of `system.get_metrics` (see Gap G-01).
- **FR-03.4:** Provide quick-action cards to Remote Mouse, Virtual Keyboard, Screen Viewing, File Manager, Applications, and Power Control.

### FR-04: Remote Mouse & Virtual Keyboard
- **FR-04.1:** Implement an interactive Jetpack Compose touchpad supporting single-finger cursor movement (`input.mouse_move` relative), single tap (left click), double tap (double left click), two-finger tap (right click), two-finger drag (scroll `input.mouse_scroll`), drag-and-drop (`input.mouse_press` + move + `input.mouse_release`), left/right physical button bars, and adjustable pointer sensitivity.
- **FR-04.2:** Throttle high-frequency pointer moves (coalescing dx/dy deltas at <= 50 Hz) to stay comfortably below the desktop's 120 events/sec token-bucket rate limit.
- **FR-04.3:** Provide a Virtual Keyboard interface with live Unicode text input (`input.type_text`), modifier toggles (`ctrl`, `alt`, `shift`, `win`), function/navigation keys (`Enter`, `Backspace`, `Esc`, `Tab`, arrows, F1–F12), and one-tap Windows shortcuts (`Alt+Tab`, `Win+D`, `Ctrl+C`, `Ctrl+V`, `Ctrl+Z`, `Win+L`) via `input.key_press`.
- **FR-04.4:** Surface `EMERGENCY_CUTOFF_ACTIVE` immediately if the desktop user pauses remote input.

### FR-05: Live Screen Viewing & Touch Interaction
- **FR-05.1:** Display real-time desktop screen view preserving aspect ratio, with pinch-to-zoom, pan, quality selector (`quality`, `max_width`, `max_height`), pause/resume, fullscreen landscape mode, and local screenshot save.
- **FR-05.2:** Phase 1 operates against the implemented `screen.capture_frame` adaptive JPEG snapshot stream over WSS (real Windows desktop frames, never fake previews); WebRTC peer streaming (`WebRTC Android SDK`) is abstracted behind a `ScreenStreamTransport` interface ready for Desktop Phase B WebRTC signaling.
- **FR-05.3:** Translate touch coordinates on the mirrored frame into exact desktop pixel coordinates (`original_width` x `original_height`) for `input.mouse_move` (`mode = "absolute"`).

### FR-06: Sandboxed File Manager
- **FR-06.1:** Browse only desktop-authorized roots (`file.list_roots`) and directories (`file.list_directory`), displaying name, type, byte size, and modified date.
- **FR-06.2:** Support client-side search, sorting (name, size, date), metadata/SHA-256 inspection (`file.get_metadata`), folder creation (`file.create_folder`), renaming (`file.rename_item`), and confirmed deletion (`file.delete_item` with `confirm = true`).
- **FR-06.3:** Download files via `GET /api/v1/files/download` and upload files selected via Android Storage Access Framework (SAF) via `POST /api/v1/files/upload` with `expected_sha256` verification, streaming progress bars, and OkHttp `Call.cancel()` support.

### FR-07: Power Management
- **FR-07.1:** Execute `power.lock` and `power.sleep` directly (or with optional confirmation).
- **FR-07.2:** Execute destructive `shutdown` and `restart` strictly via the desktop 2-step 15-second challenge flow (`power.request_shutdown_token` -> modal displaying PC name -> `power.confirm_shutdown`; likewise for `restart`).
- **FR-07.3:** Display clear availability notice for `Log off` (not yet implemented on desktop host; see Gap G-05).

### FR-08: Application Management
- **FR-08.1:** List running top-level windows (`app.list_running`) with process name, PID, memory MB, and window title, plus search filtering.
- **FR-08.2:** Send `minimize`, `maximize`, `restore`, and `close` actions via `app.window_action`.
- **FR-08.3:** List and launch approved applications (`app.list_approved`, `app.launch`) with error surfacing for `PERMISSION_DENIED` or missing apps.

### FR-09: Media Control & Clipboard Synchronization
- **FR-09.1:** Dispatch `media.play_pause`, `media.next_track`, `media.previous_track`, `media.stop`, `media.volume_up`, `media.volume_down`, and `media.volume_mute`.
- **FR-09.2:** Provide explicit "Pull from PC Clipboard" (`clipboard.get_text`) and "Push to PC Clipboard" (`clipboard.set_text`, capped at 64 KB) buttons with visible privacy indicator and zero silent background syncing.

### FR-10: Devices, Permissions, Activity History, Settings & About
- **FR-10.1:** **Connected Devices:** List paired PCs, rename locally, connect/disconnect, forget/remove, inspect last connected time and connection type.
- **FR-10.2:** **Permissions:** Display the granted RBAC permission scopes returned by the desktop agent (`system`, `input`, `files`, `apps`, `power`, `media`, `clipboard`, `screen`) and lock/disable UI controls if a scope is missing.
- **FR-10.3:** **Activity History:** Record and filter local command execution audit trail (action, PC name, timestamp, status, connection type) and cleanly note pending remote desktop `audit_logs` sync API (see Gap G-04).
- **FR-10.4:** **Settings & About:** Theme toggle (Dark default / Light), mouse sensitivity, stream quality, auto-reconnect, default PC, biometric app unlock (`BiometricPrompt`), session timeout, clear local cache, and app version/about details.

---

## 3. Non-Functional Requirements

- **NFR-01 (OS Compatibility):** Android 10 (API 29) minimum SDK; target/compile SDK 35.
- **NFR-02 (UI Responsiveness):** Zero main-thread network or disk I/O; Compose recompositions scoped via immutable `@Immutable` UI state classes and `StateFlow`.
- **NFR-03 (Security):** TLS 1.2+ mandatory with SHA-256 certificate pinning; no plaintext secrets in SharedPreferences or Logcat; Android Keystore / `EncryptedSharedPreferences` for all secrets.
- **NFR-04 (Reliability):** Unique UUID `request_id` per command to comply with desktop's 60s `ReplayProtector`; graceful handling of `RATE_LIMIT_EXCEEDED`, `4401`, and socket drops.
- **NFR-05 (Maintainability):** Strict 6-layer Clean Architecture + MVVM with Hilt DI and Gradle Version Catalog (`libs.versions.toml`).
