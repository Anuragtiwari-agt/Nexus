# NEXUS Remote — Desktop Liquid Glass Design System (`v2.0.2`)

> Unified Liquid Glass / Windows 11 Fluent-inspired visual specification matching the NEXUS Remote Android companion application (`v2.0.0`).

---

## 1. Design Philosophy
- **Aesthetic Direction:** Frosted translucent dark-navy glass floating above restrained ambient cyan/purple lighting, with crisp specular top edges, subtle elevation shadows, and smooth lightweight transitions.
- **Practical Restraint:** High contrast primary text (`#F5F8FF`) on dark glass (`#080C18` / `#101827`), restrained ambient glow, configurable reduced-effects mode for low-power/legacy Windows PCs, and full Dark + Light theme parity.

---

## 2. Color Tokens (`GlassTheme`)

### Dark Theme (Default)
| Token | Value | Role |
| :--- | :--- | :--- |
| `background_main` | `#080C18` | Root window canvas |
| `background_secondary` | `#101827` | Secondary surface / ambient base |
| `glass_primary` | `rgba(255, 255, 255, 0.055)` | Level 1 background glass & sidebar |
| `glass_secondary` | `rgba(255, 255, 255, 0.085)` | Level 2 standard cards & panels |
| `glass_elevated` | `rgba(255, 255, 255, 0.12)` | Level 3 dialogs, floating toolbars, active header |
| `glass_interactive` | `rgba(255, 255, 255, 0.16)` | Level 4 interactive buttons, hover/selection states |
| `glass_border` | `rgba(255, 255, 255, 0.16)` | Standard translucent 1px edge |
| `glass_highlight` | `rgba(255, 255, 255, 0.20)` | Top specular rim / active glow border |
| `primary_accent` | `#43C8FF` | Primary cyan actions, active indicators, CPU/Net telemetry |
| `secondary_accent` | `#56E5C0` | Mint secondary highlight |
| `purple_accent` | `#A78BFA` | Subtle purple accent & GPU/media accents |
| `success` | `#32D583` | Server Online, TLS Pinned, Authorized, RAM healthy |
| `warning` | `#FFB547` | Pending pairing, Storage caution, Expiring timers |
| `error` | `#FF647C` | Server Stopped, Emergency Cutoff, Revoked, Failed auth |
| `text_primary` | `#F5F8FF` | Primary headings & metric values |
| `text_secondary` | `#9AAAC0` | Subtitles, table headers, labels |
| `text_muted` | `#69788F` | Secondary metadata & disabled labels |

### Light Theme
| Token | Value | Role |
| :--- | :--- | :--- |
| `background_main` | `#EEF4FB` | Root window canvas |
| `background_secondary` | `#F9FBFF` | Secondary surface |
| `glass_primary` | `rgba(255, 255, 255, 0.65)` | Level 1 background glass |
| `glass_secondary` | `rgba(255, 255, 255, 0.78)` | Level 2 standard cards |
| `glass_elevated` | `rgba(255, 255, 255, 0.90)` | Level 3 floating toolbars & dialogs |
| `primary_accent` | `#0284C7` | Accessible sky accent on light glass |
| `text_primary` | `#0D1526` | Primary text |
| `text_secondary` | `#475569` | Secondary text |

---

## 3. Glass Intensity Levels
1. **Level 1 — Background Glass (`GlassLevel.BACKGROUND`):** Navigation sidebar (`GlassSidebar`), contextual inspector rail, and large secondary group panels (`0.055` alpha + deep navy base).
2. **Level 2 — Standard Glass (`GlassLevel.STANDARD`):** Metric cards, telemetry chart panels, session rows, and configuration sections (`0.085` alpha + top sheen + `1px` gradient border).
3. **Level 3 — Elevated Glass (`GlassLevel.ELEVATED`):** Top floating toolbar (`GlassTopBar`), modal dialogs (`GlassDialog`), toast notifications (`GlassNotification`), and active approval prompts (`0.12` alpha + stronger `16dp` ambient shadow).
4. **Level 4 — Interactive Glass (`GlassLevel.INTERACTIVE`):** Hover/active sidebar pills, `GlassButton`, `GlassToggle`, and quick action tiles with animated elevation/border highlight transitions.

---

## 4. Typography, Geometry & Motion
- **Font Stack:** `'Segoe UI', 'Inter', sans-serif` (UI) and `'Cascadia Mono', 'Consolas', monospace` (IPs, SHA-256 fingerprints, PINs, timestamps).
- **Radii:** Cards `16px`–`20px`, Floating Top Bar / Hero `20px`, Buttons/Inputs `10px`–`12px`, Status Pills `999px` (capsule).
- **Motion:** `160ms`–`220ms` `OutCubic` `QPropertyAnimation` for hover/press/sidebar selection/toast transitions; instant snap when `animations_enabled = False` or `reduced_effects = True`.
