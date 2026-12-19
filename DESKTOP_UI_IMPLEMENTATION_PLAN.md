# NEXUS Remote — Desktop Liquid Glass Implementation Plan (`v2.0.2`)

| Phase | Scope | Verification Gate |
| :--- | :--- | :--- |
| **1–2** | Inspect existing desktop app, map UI & backend dependencies, author design & architecture docs | Docs created (`DESKTOP_DESIGN_SYSTEM.md`, `DESKTOP_UI_ARCHITECTURE.md`, `DESKTOP_COMPONENTS.md`, `DESKTOP_UI_IMPLEMENTATION_PLAN.md`) |
| **3** | Build `GlassTheme` (`app/ui/styles/glass_theme.py`), update `theme.py`, and implement all 13 reusable glass components (`app/ui/widgets/glass_components.py`) | Offscreen PySide6 widget instantiation & theme-switch tests |
| **4** | Implement non-breaking telemetry & state helpers (`cpu_model`, `gpu_model`, active session details, transfer log tracking, persistent settings load/save via `SettingsRepository`) | Existing unit & integration tests stay green |
| **5** | Implement `GlassMainWindow`, `GlassSidebar`, `GlassTopBar`, and `ContextualInspectorPanel` | Offscreen window resize, sidebar collapse, and navigation tests |
| **6** | Redesign `DashboardView` + `SystemMonitorView` with `GlassMetricCard`s, `GlassChart`s, accurate agent/LAN/Internet/Security pills, and `GlassSessionCard`s | Live 1Hz telemetry & `psutil` validation |
| **7** | Implement/redesign `PairingView`, `DevicesView`, `RemoteControlView`, and `ScreenMirrorView` | QR/PIN refresh, queued approval slot, session & screen config checks |
| **8** | Redesign `FileManagerView` (Whitelist + Transfer Center), `ApplicationsView`, `NetworkView`, `SecurityView`, `LogsView`, `SettingsView` (7 persistent sections), `AboutView`, and `SystemTrayManager` | Persistent settings roundtrip + offscreen UI checks |
| **9–11** | Performance tuning, reduced-effects fallback verification, `pytest` + UI + performance benchmarking | Create `DESKTOP_UI_TEST_REPORT.md` & `DESKTOP_PERFORMANCE_REPORT.md` |
| **12–14** | Bump version to `2.0.2`, build PyInstaller (`NEXUSRemote.exe` + Portable `.exe`) & Inno Setup installer, live-verify frozen `.exe` on port `8443`, update `DEVELOPMENT_STATUS.md` & `README.md` | Frozen `.exe` HTTP 200 on `:8443` + zero log errors |
