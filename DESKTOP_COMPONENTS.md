# NEXUS Remote — Desktop Liquid Glass Components (`v2.0.2`)

All reusable Liquid Glass components live in `app/ui/styles/glass_theme.py` and `app/ui/widgets/glass_components.py` (with backward-compatible re-exports in `app/ui/widgets/__init__.py`).

| Component | Base Class | Responsibility & Features |
| :--- | :--- | :--- |
| `GlassTheme` | `QObject` / Singleton | Centralizes Dark & Light color palettes, glass opacity levels (1–4), blur/effects intensity, corner radii, typography, and dynamic QSS generation; emits `theme_changed` signal for live UI updates. |
| `GlassMainWindow` | `QMainWindow` | 3-region Liquid Glass window shell (`GlassSidebar` + `GlassTopBar` + `QStackedWidget` + collapsible `ContextualInspectorPanel`) painted over cached `GlassBackdropWidget`, with Windows DWM dark-frame integration and tray minimize-on-close. |
| `GlassSidebar` | `QFrame` | Frosted glass navigation rail with `NEXUS REMOTE` emblem, 11 navigation items, collapsible icon-only toggle (`236px` ↔ `68px`), bottom agent pill, version, and Help shortcut. |
| `GlassNavigationItem` | `QPushButton` | Interactive Level-4 nav row supporting icon, text, collapsed tooltip mode, animated cyan active bar, and translucent hover/checked states. |
| `GlassTopBar` | `QFrame` | Level-3 floating glass header displaying current route title, live date/time, host/LAN status dot, notification bell counter, inspector panel toggle, and quick refresh button. |
| `GlassCard` | `QFrame` | Core custom-painted `QPainter` frosted glass panel supporting `GlassLevel` (`BACKGROUND`, `STANDARD`, `ELEVATED`, `INTERACTIVE`), top specular highlight, translucent border, optional accent rim glow, and hover border animation. |
| `GlassMetricCard` | `GlassCard` | Hardware metric card showing title, prominent value, subtext, optional animated progress bar, and optional embedded `GlassChart` sparkline (`StatCard` kept as compatible wrapper). |
| `GlassButton` | `QPushButton` | Level-4 glass action button supporting `primary`, `secondary`, `danger`, `warning`, and `ghost` variants with subtle hover brightness and press feedback. |
| `GlassDialog` | `QDialog` | Level-3 elevated frosted glass modal base with translucent backdrop, crisp border, and unified button bar (used for permissions, confirmations, and diagnostics). |
| `GlassToggle` | `QAbstractButton` | Smooth `QPropertyAnimation` animated pill switch matching Android Material 3 / Liquid Glass toggles. |
| `GlassStatusIndicator` | `QFrame` | Illuminated status dot + frosted capsule pill supporting `success`, `warning`, `danger`, `info`, `muted` (`StatusPill` kept as compatible wrapper). |
| `GlassChart` | `QWidget` | Anti-aliased `QPainter` area sparkline with vertical gradient fill and dashed reference lines for real 30-sample CPU/RAM/Network telemetry. |
| `GlassSessionCard` | `GlassCard` | Dedicated mobile session & device status card displaying device name, IP, connection type, duration, auth badge, and Disconnect / Revoke buttons. |
| `GlassNotification` | `GlassCard` | Auto-dismissing floating Level-3 toast banner inside `GlassMainWindow` for incoming pairing alerts, file transfers, and security notices. |
