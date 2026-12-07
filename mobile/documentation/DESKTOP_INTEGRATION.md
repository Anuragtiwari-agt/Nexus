# NEXUS Remote — Desktop API Integration & Gap Analysis
**Document:** `mobile/documentation/DESKTOP_INTEGRATION.md`  
**Version:** 1.0.0  
**Audited Against Desktop Codebase:** `app/` (v1.0.0), `API_SPECIFICATION.md`, `SECURITY_DESIGN.md`, `DATABASE_DESIGN.md`, `DEVELOPMENT_STATUS.md`

---

## 1. Exact Desktop Protocol Verification (Observed in Desktop Code)

No endpoints, actions, payloads, or event types have been invented. All protocol definitions below were verified directly against the desktop source files:

- **mDNS Discovery (`app/networking/lan_discovery.py`):**
  - Service Type: `_nexus-remote._tcp.local.`
  - TXT Record properties: `version`, `protocol`, `tls_fingerprint`, `hostname`
- **REST Endpoints (`app/api/routes/*.py`):**
  - `GET /api/v1/discovery/info` (Public): Returns `agent_name`, `version`, `protocol_version`, `hostname`, `os`, `lan_ip`, `port`, `tls_fingerprint_sha256`, `pairing_mode_active`, `active_sessions`.
  - `POST /api/v1/pairing/request` (Public w/ token+pin): Body `{token, pin, client_name, client_id, public_key_pem}` -> returns `{status, message, approval_id}`.
  - `GET /api/v1/pairing/status/{approval_id}`: Returns `{status: "pending_approval"|"approved"|"rejected", message, approval_id, data: {device_secret, client_id}}`.
  - `GET /api/v1/files/download?path=<path>` (`X-Device-Id`, `X-Auth-Token` headers): Streams octet-stream with `Content-Length` and `Content-Disposition`.
  - `POST /api/v1/files/upload?target_dir=<dir>&expected_sha256=<optional>` (`X-Device-Id`, `X-Auth-Token` headers, multipart `file`): Max 2 GB, validates SHA-256 server-side.
- **WebSocket Gateway (`app/api/server.py`, `app/api/websocket.py`):**
  - Endpoint: `wss://<host>:<port>/ws/v1/control`
  - Envelope: `protocol_version="1.0"`, `message_type="command"|"response"|"event"`, `request_id`, `device_id`, `action`, `timestamp`, `payload`.
  - Mandatory Initial Command: `auth.handshake` with `payload: {"auth_token": "<device_secret>"}` -> returns `{session_id, device_name, permissions, server_time}`.
  - Telemetry Subscriptions (handled in `server.py`): `system.subscribe_telemetry`, `system.unsubscribe_telemetry`.
- **QR Payload JSON (`app/security/pairing.py`):**
  - `{"v": "1.0", "host": "<lan_ip>", "port": 8443, "fps": "<sha256_colon_hex>", "token": "<secret>", "pin": "123456", "pc": "<hostname>", "exp": "<iso8601>"}`
- **30 Registered Dispatcher Actions (`app/bootstrap.py`):**
  - `system.get_metrics`
  - `input.mouse_move`, `input.mouse_click`, `input.mouse_press`, `input.mouse_release`, `input.mouse_scroll`, `input.key_press`, `input.type_text`
  - `screen.capture_frame`
  - `file.list_roots`, `file.list_directory`, `file.get_metadata`, `file.create_folder`, `file.delete_item`, `file.rename_item`
  - `power.lock`, `power.sleep`, `power.request_shutdown_token`, `power.request_restart_token`, `power.confirm_shutdown`, `power.confirm_restart`
  - `app.list_running`, `app.list_approved`, `app.launch`, `app.window_action`
  - `media.volume_up`, `media.volume_down`, `media.volume_mute`, `media.play_pause`, `media.next_track`, `media.previous_track`, `media.stop`
  - `clipboard.get_text`, `clipboard.set_text`

---

## 2. Integration Gap Report (Desktop v1.0.0 vs. Android Requirements)

| Gap ID | Feature Area | Expected by Android Spec | Observed Desktop v1.0.0 Implementation | Android Adaptation / Contract Resolution |
| :--- | :--- | :--- | :--- | :--- |
| **G-01** | **Telemetry Streaming Loop** | Continuous 1 Hz `telemetry.update` push after `system.subscribe_telemetry`. | `server.py` adds client to `telemetry_subscribers`, **but** `system_monitor_service.start_telemetry_loop()` is not spawned in `server.py` `lifespan` or `main.py`. | Android sends `system.subscribe_telemetry`, listens for `telemetry.update` events, **and** runs an adaptive 1.5s fallback poll on `system.get_metrics` whenever no push event arrived in the last 2s. |
| **G-02** | **Live Screen Streaming (WebRTC)** | WebRTC Android SDK video track + SDP/ICE signaling. | Desktop implements `screen.capture_frame` (on-demand Base64 JPEG snapshot) only; no WebRTC signaling or `aiortc` endpoint exists (`DEVELOPMENT_STATUS.md` Phase B). | Phase 1 uses real `screen.capture_frame` adaptive JPEG streaming over WSS (~5–12 FPS configurable) behind `ScreenStreamTransport` interface; `WebRtcTransport` is isolated and cleanly labeled **"WebRTC Pending Desktop Signaling"** in settings/UI. |
| **G-03** | **PIN-Only Manual Pairing** | Enter Host + 6-digit PIN manually without QR camera. | `POST /api/v1/pairing/request` requires **both** `token` and `pin`, while Desktop `PairingView` (`app/ui/views/pairing.py`) displays QR + PIN + truncated fingerprint, not the raw `token`. | Android Manual Pairing screen provides: (1) Host + Port + PIN + Token fields, AND (2) "Paste QR JSON" helper, while documenting a recommended Desktop v1.1 enhancement to expose a PIN-only lookup or display short pairing code. |
| **G-04** | **Remote Audit History & Device Mgmt RPC** | Fetch `audit_logs` from desktop; remote revoke/rename/permission inspect. | `audit_logs` and `paired_devices` exist in desktop SQLite, but no `audit.list` or `device.*` RPC handlers are registered in `app/bootstrap.py`. | `PermissionsScreen` consumes the real `permissions` list returned by `auth.handshake`. `ActivityHistoryScreen` logs all local requests/results into Room and clearly labels desktop-side log sync as **"Pending Desktop `audit.list` endpoint"**. |
| **G-05** | **Power Log Off** | `Shutdown`, `Restart`, `Sleep`, `Lock`, `Log off`. | Desktop registers `lock`, `sleep`, `shutdown`, `restart`; **no `power.logoff`** handler exists. | `PowerControlScreen` disables the **Log Off** button with a clear *"Unsupported by Desktop Host v1.0.0"* badge rather than faking execution. |
| **G-06** | **Remote Internet / STUN-TURN** | Direct & relayed internet connection outside LAN. | Desktop binds `0.0.0.0:8443` locally with mDNS only; no cloud auth/relay backend exists. | Connection selector explicitly separates `Local Wi-Fi (Active)` from `Remote Internet (Requires Phase B Cloud Relay)` without fabricating connectivity. |
| **G-07** | **RBAC Scope Name Alignment** | `API_SPECIFICATION.md` lists `"file"` / `"app"`. | Actual `app/security/rbac.py` & `app/security/pairing.py` enforce **`"files"`** and **`"apps"`** (plus `"screen"`). | Android RBAC guard strictly checks `"files"`, `"apps"`, `"system"`, `"input"`, `"power"`, `"media"`, `"clipboard"`, `"screen"` matching runtime code. |
| **G-08** | **Absolute Mouse Coordinates** | Normalized `0..1` or pixels. | `app/modules/mouse_keyboard/service.py` line 159 normalizes pixel `(x, y)` against `self.screen_width` / `self.screen_height`. | Screen mirroring touch handler maps touch coordinates into desktop pixel coordinates using `original_width` and `original_height` from `screen.capture_frame`. |
| **G-09** | **Separate Key-Down / Key-Up** | Key-down & key-up events. | Desktop registers atomic `input.key_press` (`vk_code` or `key` + `modifiers` list) and `input.type_text` (`KEYEVENTF_UNICODE`). | Virtual keyboard uses sticky modifier state (`ctrl`, `alt`, `shift`, `win`) passed inside `input.key_press.modifiers` and sends characters via `input.type_text`. |
| **G-10** | **File Search & Chunked Resume** | Server search & chunked resume. | Desktop supports single-stream HTTP download/upload (`files.py`) and `file.list_directory`. | Android performs client-side filtering/sorting on fetched directory entries and streams multipart uploads/downloads with byte progress and OkHttp cancellation. |

---

## 3. Screen-to-Desktop API Feature Matrix (All 19 Screens)

| # | Android Screen | Desktop REST Endpoint / WebSocket Action / Local Function | Required RBAC Scope |
| :- | :--- | :--- | :--- |
| 1 | **Splash Screen** | Local Room + `EncryptedSharedPreferences` + Biometric check | Local |
| 2 | **Onboarding** | Local informational flow | Local |
| 3 | **Device Pairing** | `GET /api/v1/discovery/info`, `POST /api/v1/pairing/request`, `GET /api/v1/pairing/status/{approval_id}` | Public (Token+PIN) |
| 4 | **Device Selection** | Local Room (`paired_devices`) + Android `NsdManager` (`_nexus-remote._tcp.`) + `GET /api/v1/discovery/info` | Public |
| 5 | **Dashboard** | `wss://.../ws/v1/control` -> `auth.handshake`, `system.subscribe_telemetry`, `system.get_metrics` | `system` |
| 6 | **Remote Mouse** | `input.mouse_move`, `input.mouse_click`, `input.mouse_press`, `input.mouse_release`, `input.mouse_scroll` | `input` |
| 7 | **Keyboard** | `input.type_text`, `input.key_press` | `input` |
| 8 | **Screen Mirroring** | `screen.capture_frame` (Phase 1 JPEG stream; `WebRtcTransport` stub for Phase B) + `input.mouse_move` (`absolute`), `input.mouse_click` | `screen`, `input` |
| 9 | **File Manager** | `file.list_roots`, `file.list_directory`, `file.get_metadata`, `file.create_folder`, `file.rename_item`, `file.delete_item`, `GET /api/v1/files/download`, `POST /api/v1/files/upload` | `files` |
| 10 | **System Monitor** | `system.subscribe_telemetry` (`telemetry.update`), `system.get_metrics` | `system` |
| 11 | **Power Management** | `power.lock`, `power.sleep`, `power.request_shutdown_token`, `power.confirm_shutdown`, `power.request_restart_token`, `power.confirm_restart` *(Log Off marked unsupported)* | `power` |
| 12 | **Application Manager** | `app.list_running`, `app.list_approved`, `app.launch`, `app.window_action` | `apps` |
| 13 | **Media Controller** | `media.play_pause`, `media.next_track`, `media.previous_track`, `media.stop`, `media.volume_up`, `media.volume_down`, `media.volume_mute` | `media` |
| 14 | **Clipboard** | `clipboard.get_text`, `clipboard.set_text` | `clipboard` |
| 15 | **Connected Devices** | Local Room paired host profiles, connection toggle, rename, forget *(remote host-side revocation noted pending Desktop RPC)* | Local + `auth.handshake` |
| 16 | **Activity History** | Local Room command audit table populated from real desktop responses *(remote `audit.list` noted pending Desktop v1.1)* | Local |
| 17 | **Permissions** | Displays active scopes returned by `auth.handshake` (`data.permissions`) | `auth.handshake` |
| 18 | **Settings** | DataStore Preferences (theme, sensitivity, quality, auto-reconnect, timeout), Biometric setup, cache clear | Local |
| 19 | **About** | App build version, protocol version (`1.0`), architecture/license & Desktop compatibility summary | Local |
