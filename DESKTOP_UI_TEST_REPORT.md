# NEXUS Remote Desktop (`v2.0.2`) — UI & Functional Test Report

**Version Tested:** Desktop Host Agent `v2.0.2` (Liquid Glass Edition)  
**Test Environment:** Windows 11 (`12th Gen Intel(R) Core(TM) i5-1235U`, `15.68 GB RAM`), Python `3.12.1`, PySide6 `6.12.0`, `QT_QPA_PLATFORM=offscreen`  
**Automated Suite Command:** `$env:PYTHONPATH = "."; .\.venv\Scripts\python.exe -m pytest -v --tb=short`  
**Observed Result:** **`45 passed, 1 warning in 7.97s`** (0 failed, 0 skipped)

---

## 1. Automated Suite Summary (`pytest`)

| Test Module | Scope | Result |
| :--- | :--- | :--- |
| `tests/integration/test_command_dispatcher.py` | Command routing, replay/RBAC enforcement (3 cases) | **Passed (3/3)** |
| `tests/integration/test_database_persistence.py` | SQLite WAL ORM, repositories & DPAPI persistence (3 cases) | **Passed (3/3)** |
| `tests/integration/test_fastapi_server.py` | REST endpoints, discovery, auth & uploads (4 cases) | **Passed (4/4)** |
| `tests/integration/test_websocket_lifecycle.py` | Encrypted WebSocket session handshake & lifecycle (1 case) | **Passed (1/1)** |
| `tests/security/test_file_traversal_fuzz.py` | Canonical path sandboxing vs traversal payloads (1 case) | **Passed (1/1)** |
| `tests/security/test_rate_limiting.py` | Token-bucket rate limiter enforcement (1 case) | **Passed (1/1)** |
| `tests/security/test_replay_attacks.py` | Sliding-window nonce replay rejection (1 case) | **Passed (1/1)** |
| `tests/ui/test_gui_state.py` | Glass widget library, 13-view shell, sidebar collapse, QR/PIN, telemetry, theme persistence, tray actions & transfer table (2 cases) | **Passed (2/2)** |
| `tests/unit/test_app_manager.py` | Approved app registry & Win32 window enumeration (3 cases) | **Passed (3/3)** |
| `tests/unit/test_file_sandbox.py` | Directory whitelisting & read/write guards (3 cases) | **Passed (3/3)** |
| `tests/unit/test_input_manager.py` | Mouse, keyboard, scroll & Win32 `SendInput` guards (4 cases) | **Passed (4/4)** |
| `tests/unit/test_power_manager.py` | Workstation lock, sleep & 2-step shutdown tokens (2 cases) | **Passed (2/2)** |
| `tests/unit/test_protocol_envelope.py` | Pydantic protocol message/response schemas (3 cases) | **Passed (3/3)** |
| `tests/unit/test_screen_and_clipboard.py` | JPEG monitor capture & clipboard sync (3 cases) | **Passed (3/3)** |
| `tests/unit/test_security_dpapi.py` | Windows DPAPI secret wrapping (1 case) | **Passed (1/1)** |
| `tests/unit/test_security_pairing.py` | Ephemeral QR/PIN generation, IP rate limiting & approval (7 cases) | **Passed (7/7)** |
| `tests/unit/test_security_rbac.py` | Capability permission enforcement (3 cases) | **Passed (3/3)** |

---

## 2. Specific Liquid Glass UI & Integration Cases Executed

1. **Reusable Component Rendering (`test_glass_widgets_creation_and_state`):**
   - Verified `StatCard` (inheriting `GlassMetricCard`) value updates (`42.5%`).
   - Verified `StatusPill` (`GlassStatusIndicator`) dynamic state transitions (`ONLINE` -> `STOPPED`).
   - Verified `GlassToggle` boolean state transition.
   - Verified `GlassChart.push_value()` point accumulation (`2` sparkline samples).
   - Verified `GlassCard(level=GlassLevel.ELEVATED, interactive=True)`, `GlassSessionCard`, `GlassNotification`, and `GlassDialog`.
2. **13-View Navigation & Responsive Chrome (`test_main_window_navigation_theme_and_tray`):**
   - Verified `MainWindow.stacked_widget.count() == 13` and cleanly switched across indices `0..12` (`DashboardView`, `RemoteControlView`, `ScreenMirrorView`, `FileManagerView`, `SystemMonitorView`, `ApplicationsView`, `NetworkView`, `SecurityView`, `PairingView`, `DevicesView`, `LogsView`, `SettingsView`, `AboutView`) with seeded `PairedDevice`, `PermittedDirectory`, and `AuditLog` SQLite rows.
   - Verified `GlassSidebar.toggle_collapsed()` transitions cleanly between expanded (`238px`) and icon-only (`72px`) rail modes.
3. **Device Pairing & Live Hardware Telemetry:**
   - Verified `PairingView.refresh_pairing_session()` generates a valid 6-digit PIN and non-null `QPixmap` QR code.
   - Verified `DashboardView.update_telemetry()` updates real `psutil`/Windows hardware metrics (`CPU`, `RAM`, `Storage`, `Battery`, `Network I/O`, `Uptime`).
4. **Theme Switching & Persistent Settings (`SettingsView` + `SettingsRepository`):**
   - Switched theme live via `SettingsView` (`theme_mode="light"`, `accent_name="mint"`), saved to isolated SQLite `app_settings` (`ui_preferences`, `agent_runtime_config`, `screen_streaming_config`), verified JSON round-trip, and restored `dark`/`cyan`.
5. **System Tray & File Transfer Center:**
   - Verified `SystemTrayManager.open_settings()` switches to index `11` and `open_pairing_tab()` switches to index `8`.
   - Verified `app_state.record_transfer(...)` surfaces live transfer entries in `FileManagerView.tx_table`.
6. **Visual Render Inspection (Offscreen `QT_QPA_FONTDIR=C:\Windows\Fonts` at `1360x860`):**
   - Captured and visually inspected `DashboardView`, `SystemMonitorView`, and `PairingView` screenshots: verified sharp `Segoe UI` typography, dark translucent frosted table headers (`QHeaderView`), gradient `QProgressBar` chunks, crisp sparkline curves, and zero horizontal clipping.
