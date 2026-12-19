# NEXUS Remote Desktop (`v2.0.2`) — Performance Report

**Measured Host System:**
- **CPU:** `12th Gen Intel(R) Core(TM) i5-1235U` (12 logical cores @ ~1300 MHz nominal)
- **GPU:** `Intel(R) Iris(R) Xe Graphics`
- **Memory:** `15.68 GB` RAM
- **OS & Runtime:** Windows 11 (Build 26300), Python `3.12.1`, PySide6 `6.12.0`, `psutil 7.2.2`
- **Render Backend:** Qt Offscreen (`QT_QPA_PLATFORM=offscreen`, `QT_QPA_FONTDIR=C:\Windows\Fonts`) at `1360x860`

---

## 1. Observed Benchmark Results

| Metric | Observed Measurement | Notes |
| :--- | :---: | :--- |
| Python + PySide6 Module Import (`import_ms`) | **`1561.37 ms`** | Cold module load (`PySide6`, `MainWindow`, `GlassTheme`) |
| `bootstrap_application()` Init (`bootstrap_ms`) | **`64.12 ms`** | SQLite WAL tables, TLS cert load, 30 RPC handlers, initial telemetry |
| `MainWindow` 13-View Construction & Initial Show (`mainwindow_init_ms`) | **`2372.15 ms`** | Builds backdrop, sidebar, topbar, 13 views, inspector & stylesheet (includes system font init) |
| Process RSS Memory — Pre-GUI (`rss_pre_gui_mb`) | **`118.27 MB`** | After imports & `bootstrap_application()` |
| Process RSS Memory — Post-GUI (`rss_post_gui_mb`) | **`206.77 MB`** | Full 13-view Liquid Glass shell rendered at `1360x860` |
| Process RSS Memory — Steady State (`rss_steady_mb`) | **`224.87 MB`** | After cycling all 13 views and executing 20 telemetry/chart updates |
| View Switch Latency — Average (`route_avg_ms`) | **`14.25 ms`** | Across all 13 routes (`0`..`12`) |
| View Switch Latency — Max (`route_max_ms`) | **`46.60 ms`** | Route `1` (`RemoteControlView`); all remaining routes `0.38 ms` – `19.98 ms` |
| 1Hz Telemetry Snapshot + UI + Chart Tick — Average (`telemetry_avg_ms`) | **`34.06 ms`** | `get_metrics_snapshot()` + `DashboardView` + `SystemMonitorView` chart repaint (3.4% of 1s budget) |
| 1Hz Telemetry Snapshot + UI + Chart Tick — Max (`telemetry_max_ms`) | **`58.30 ms`** | Peak observed over 20 consecutive cycles |
| Live Theme Switch (`dark/cyan` -> `light/mint`) | **`278.99 ms`** | Rebuilds global QSS & triggers backdrop/widget repaint |
| Live Theme Switch (`light/mint` -> `dark/cyan`) | **`353.18 ms`** | Rebuilds global QSS & triggers backdrop/widget repaint |

### Per-Route Switch Timings (ms)

| Index | View | Switch Time |
| :---: | :--- | :---: |
| `0` | `DashboardView` | `0.38 ms` |
| `1` | `RemoteControlView` | `46.60 ms` |
| `2` | `ScreenMirrorView` | `10.41 ms` |
| `3` | `FileManagerView` | `15.25 ms` |
| `4` | `SystemMonitorView` | `13.72 ms` |
| `5` | `ApplicationsView` | `9.81 ms` |
| `6` | `NetworkView` | `11.62 ms` |
| `7` | `SecurityView` | `14.28 ms` |
| `8` | `PairingView` | `8.20 ms` |
| `9` | `DevicesView` | `12.61 ms` |
| `10` | `LogsView` | `19.98 ms` |
| `11` | `SettingsView` | `10.66 ms` |
| `12` | `AboutView` | `11.68 ms` |

---

## 2. Rendering Optimization Architecture

1. **Cached Ambient Backdrop Pixmap (`GlassBackdropWidget`):** Radial glow gradients (`#43C8FF`, `#A78BFA`, `#56E5C0`) over `#080C18` are pre-rendered into an offscreen `QPixmap` only on resize or theme switch (`update_backdrop_cache`), avoiding per-frame shader/gradient recomputation during window repaints or mouse movement.
2. **Scoped QPainter Glass Surfaces (`GlassCard`):** Uses layered alpha painting, top specular borders, and selective `QGraphicsDropShadowEffect` (suppressed automatically when `glass_theme.reduced_effects` is enabled) instead of stacking expensive nested `QGraphicsBlurEffect` trees across every child widget.
3. **Non-Blocking Telemetry & Network Probing:** `SystemMonitorService` reads Win32 CPU/GPU descriptors via `winreg` once, caches internet reachability (`1.1.1.1:443`) on a 20s TTL inside a non-blocking socket helper, and keeps average UI refresh time to **`34.06 ms`**.
