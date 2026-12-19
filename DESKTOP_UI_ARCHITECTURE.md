# NEXUS Remote — Desktop UI Architecture (`v2.0.2`)

---

## 1. Existing Architecture Assessment (`v1.1.1`)
- **Framework:** Python 3.12 + PySide6 `6.12.0` (`QtWidgets`), embedded FastAPI + Uvicorn TLS server (`ServerRunner` daemon thread), SQLite + SQLAlchemy 2.0 ORM (`WAL` mode), ZeroConf mDNS (`lan_discovery`), and `psutil` 1Hz telemetry loop.
- **Legacy UI Limitations:**
  - Flat opaque QSS cards (`#1A2433` on `#101722`) with static `220px` non-collapsible sidebar (9 items).
  - No dedicated UI views for **Remote Control Sessions**, **Screen Mirroring Configuration**, **Live File Transfer Center**, **Network Adapter Diagnostics**, or **Security Center**.
  - Missing charts (`QTableWidget` & static numbers only), missing GPU/CPU model/frequency telemetry cards, and `SettingsView` mutated `settings` in memory without persisting across restarts via `SettingsRepository`.

---

## 2. Existing UI Inventory & Redesign Mapping
| Legacy Component (`v1.1.1`) | New Liquid Glass Component / View (`v2.0.2`) | Preserved Backend Binding |
| :--- | :--- | :--- |
| `app/ui/styles/theme.py` | `GlassTheme` (`app/ui/styles/glass_theme.py`) + dynamic QSS generator | `tests/ui/test_gui_state.py` |
| `app/ui/main_window.py` (`MainWindow`) | `GlassMainWindow` (alias `MainWindow`) + 3-region layout + `GlassBackdropWidget` | `server_runner`, `pairing_attention_needed`, `switch_view()` |
| `app/ui/widgets/stat_card.py` (`StatCard`) | `GlassMetricCard` + `StatCard` compatibility wrapper | `DashboardView.card_*` |
| `app/ui/widgets/status_pill.py` (`StatusPill`) | `GlassStatusIndicator` + `StatusPill` compatibility wrapper | `DashboardView.status_pill`, `sidebar_status` |
| `DashboardView` | Redesigned `DashboardView` (welcome header, hero card, 6 metric cards + charts, sessions, quick actions, activities) | `app_state`, `server_runner`, `get_local_lan_ip()` |
| *(New)* | `RemoteControlView` (active controller sessions, allow/deny/disconnect/revoke, emergency cutoff) | `connection_manager`, `SessionRepository`, `DeviceRepository` |
| *(New)* | `ScreenMirrorView` (monitor picker, quality/FPS/resolution defaults, live preview, stream state) | `screen_service`, `QGuiApplication.screens()`, `SettingsRepository` |
| `FileManagerView` | Redesigned `FileManagerView` (Whitelisted folders + Live Transfer Center) | `DirectoryRepository`, `app_state` transfer tracking |
| `SystemMonitorView` | Redesigned `SystemMonitorView` (CPU/RAM/Net `GlassChart`s + partitions + hardware inventory) | `system_monitor_service`, `psutil`, `winreg` |
| `ApplicationsView` | Redesigned `ApplicationsView` (searchable running windows + confirmation dialogs + approved launch cards) | `app_manager_service` |
| *(New)* | `NetworkView` (active adapter, LAN vs Internet status, WebSocket/WebRTC status, port/mDNS config) | `get_all_local_ips()`, `lan_discovery`, `app_state` |
| *(New)* | `SecurityView` (TLS cert status, paired count, active sessions, auth failures, revoke/terminate controls) | `tls_manager`, `DeviceRepository`, `AuditRepository`, `SessionRepository` |
| `PairingView` | Redesigned `PairingView` (glass QR card, 6-digit PIN, countdown, queued main-thread approval cards) | `pairing_service`, `event_manager` |
| `DevicesView` | Redesigned `DevicesView` (device table/cards, `GlassDialog` permissions editor, revoke/unblock) | `DeviceRepository`, `app_state` |
| `LogsView` | Redesigned `LogsView` (category filter + text search + semantic badges) | `AuditRepository` |
| `SettingsView` | Redesigned `SettingsView` (7 persistent sections persisted via `SettingsRepository`) | `settings`, `SettingsRepository`, `GlassTheme` |
| `AboutView` | Redesigned `AboutView` (`v2.0.2` info, protocol specs, diagnostics) | `settings` |
| `SystemTrayManager` | Updated `SystemTrayManager` (Liquid Glass tray icon/menu + `event_manager` notifications) | `server_runner`, `app_state`, `event_manager` |

---

## 3. Window Architecture (3 Regions)
1. **Left Region (`GlassSidebar`):** Collapsible frosted glass rail (`236px` expanded / `68px` collapsed icon-only), hosting 11 primary navigation items plus bottom agent status pill, Settings & Help/About shortcuts, and version label.
2. **Center Region (`GlassTopBar` + `QStackedWidget`):** Floating glass header bar above smoothly styled scrollable/adaptive pages.
3. **Right Region (`ContextualInspectorPanel`, toggleable):** Compact glass side panel displaying live TLS SHA-256 fingerprint, LAN connection endpoints (`https://<ip>:<port>`), active controller count, emergency cutoff toggle, and quick diagnostic log peek.

---

## 4. Risk Assessment & Mitigations
| Risk | Mitigation |
| :--- | :--- |
| Breaking `tests/ui/test_gui_state.py` (`switch_view`, `card_cpu`, `pairing_view`, `StatCard`, `StatusPill`) | Keep all public attributes & compatibility wrappers (`MainWindow`, `StatCard`, `StatusPill`, `stacked_widget`, `switch_view(idx)`) intact and expand UI tests for all new views. |
| `QGraphicsBlurEffect` performance spikes or Qt child-clipping glitches on Windows 10/11 | Render cached blurred ambient backdrop once on resize (`GlassBackdropWidget`) + custom `QPainter` translucent surfaces with optional lightweight `QGraphicsBlurEffect` disabled automatically in `reduced_effects` mode. |
| Modifying backend WebSocket / REST / Pairing contracts | Leave `app/api/routes/*`, `app/api/schemas/*`, `app/security/*`, and command handlers protocol-compatible; only add non-breaking telemetry/state metadata in `app_state` and `SystemMonitorService`. |
| PyInstaller missing new UI modules/packages | Explicit imports through `app/ui/__init__.py` & `app/ui/views/__init__.py` + live end-to-end frozen `.exe` test on port `8443`. |
