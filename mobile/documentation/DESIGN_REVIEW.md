# NEXUS Remote Android — UI/UX Redesign Plan & Component Inventory
**Document:** `mobile/documentation/DESIGN_REVIEW.md`  
**Target Design Language:** Android 17-Inspired Material 3 Expressive  
**Created Before Code Refactoring:** Phase 1 & Phase 2 Baseline

---

## 1. Existing Project Inspection & Reference Baseline

- **Functional Reference:** No image attachment was supplied in the redesign prompt, so [app/ui/views/dashboard.py](../../app/ui/views/dashboard.py) (Windows Host Agent) and existing `mobile/app/src/main/java/com/nexusremote/` screens serve as the exact functional baseline.
- **Preserved Architecture & Logic:** All existing Clean Architecture layers (`domain/`, `data/`, `network/`, `security/`), Room entities, Keystore credentials, SHA-256 TLS pinning, mDNS discovery, and Desktop Protocol v1.0 JSON-RPC contracts remain untouched.
- **Identified Visual Improvements Needed:**
  1. Replace sharp bordered rectangles (`BorderStroke(1.dp)`) with softly elevated, border-minimal Material 3 tonal surface layers (`#10121C` -> `#181C29` -> `#222B3A` -> `#293447`).
  2. Upgrade the bottom navigation from 4 tabs (`Dashboard`, `Mouse`, `Files`, `Tools`) to the 6-destination primary architecture (`Dashboard`, `Controls`, `Mirror`, `Files`, `Devices`, `Settings`) plus an adaptive `NavigationRail` on foldables/tablets (`width >= 600dp`).
  3. Introduce semantic color differentiation across telemetry (`#35C5F4` CPU, `#B69CFF` RAM, `#FFB547` Storage, `#4ED7A0` Network), tabular numeric typography (`tnum`), animated progress indicators, spring press scale + optional haptic feedback, shimmer loading states, and pull-to-refresh.
  4. Expand Settings (`UserPreferences`) with `ThemeMode` (Dark / Light / System), `Dynamic Color`, `Accent Preset`, `Haptic Feedback`, and `Stream Frame Rate` while keeping existing settings intact.

---

## 2. Color & Typography Design System

### Dark Palette Tokens (`NexusColors.kt`)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `PrimaryBackground` | `#10121C` | Root scaffold & window canvas |
| `SecondaryBackground` | `#181C29` | Top bars, bottom navigation, rail containers |
| `SurfaceContainer` | `#222B3A` | Primary cards, grouped settings, tiles |
| `ElevatedSurface` | `#293447` | Highlighted cards, dialogs, touchpad surface, keycaps |
| `PrimaryAccent` | `#35C5F4` | Primary CTAs, CPU telemetry, active navigation pill |
| `SecondaryAccent` | `#4ED7A0` | Connected state, LAN security, Network throughput |
| `TertiaryAccent` | `#B69CFF` | Memory (RAM), Keyboard & Mirror highlights |
| `Warning` | `#FFB547` | Storage utilization, battery caution, reconnecting |
| `Error` | `#FF647C` | Disconnected/revoked alerts, destructive power actions |
| `PrimaryText` | `#F5F7FF` | Headings, metric figures, labels |
| `SecondaryText` | `#A1ADC0` | Subtitles, IP/OS metadata |
| `MutedText` | `#69788F` | Secondary hints, disabled states, chart grid |

### Typography Hierarchy (`Type.kt`)
- System `FontFamily.SansSerif` (renders Roboto / Google Sans depending on Android device font config) with `fontFeatureSettings = "tnum"` on numeric telemetry and clock figures so live updates never cause horizontal layout shift.

---

## 3. Reusable Component Inventory (`core/components/`)

| Component Name | Responsibility | Key Features |
| :--- | :--- | :--- |
| **`NexusTopBar`** | Expressive top header across primary & secondary screens | Optional NEXUS monogram mark, connected host dot + `LAN Active` badge, history/security quick icons, edge-to-edge status-bar inset support |
| **`ConnectionStatusIndicator`** | Pill indicator reflecting `ConnectionState` | Smooth color & width transition, subtle animated dot pulse (respects reduced motion) |
| **`DeviceStatusCard`** | Prominent connected workstation hero card | PC icon container, hostname, OS/build, LAN IP, TLS Pinning status chip, separated bottom strip for Uptime, Battery, Temperature *(honest "N/A" note when omitted by desktop API)*, & TLS Protocol |
| **`QuickControlTile`** | 4 expressive quick action tiles (Touchpad, Keyboard, Mirror, Power) | Semantic tinted container, spring scale press animation, haptic feedback trigger |
| **`MetricCard`** | Expressive hardware telemetry card | Tabular large percentage display, semantic accent color, animated rounded `TelemetryProgressBar` |
| **`TelemetryProgressBar`** | Rounded animated linear gauge | Smooth `animateFloatAsState` transitions with semantic track & fill |
| **`NexusBottomNavigation` / `NexusNavigationRail`** | Adaptive 6-tab navigation (`Dashboard`, `Controls`, `Mirror`, `Files`, `Devices`, `Settings`) | Pill active indicator, icon crossfade, tab state preservation (`saveState`/`restoreState`), NavigationRail at `>= 600dp` |
| **`DeviceCard`** | Paired & discovered PC card | OS, LAN/Remote connection chip, last seen, TLS pinned badge, Connect/Disconnect/Rename/Forget actions |
| **`PowerConfirmationDialog`** | High-contrast 2-step destructive confirmation modal | Target PC name badge, 15s countdown indicator, semantic warning/error button |
| **`TransferProgressCard`** | Active file upload/download status card | Rounded bar, transferred vs total bytes, cancel trigger |
| **`EmptyState` & `ErrorState` & `ShimmerBox`** | Unified empty, error, and loading skeleton visuals | Tonal icon badge, clear recovery button, lightweight shimmer sweep |

---

## 4. Screen Redesign Scope

1. **Dashboard:** Top Nexus header + History/Permissions shortcuts -> Hero `DeviceStatusCard` -> 4 semantic `QuickControlTile`s -> 2x2 (or 4-col on tablet) Telemetry cards w/ "Full Analytics" button -> Compact Desktop Media mini-player -> Expandable Recent Activity & Active Sessions/Transfers summary -> Pull-to-refresh.
2. **Controls Hub + Touchpad & Keyboard:** Dedicated expressive touchpad occupying maximum viewport with gesture ripples, sensitivity sheet, shortcut strip, landscape toggle, and quick swap to the one-hand-friendly rounded-keycap Virtual Keyboard.
3. **Screen Mirroring:** Edge-to-edge minimal-overlay viewer preserving desktop aspect ratio, subtle touch indicator ring on tap, pinch-to-zoom/pan, quality & FPS sheet, screenshot capture.
4. **Files:** Material 3 list items, search/sort chips, tonal root cards, contextual menu (Download, Inspect SHA-256, Rename, Delete), `TransferProgressCard`.
5. **Devices (Selection & Management):** `DeviceCard` list + mDNS LAN scanner + quick `+` FAB for QR/Manual pairing.
6. **System Analytics (`SystemMonitor`):** Animated Compose Canvas spline/area charts with range filters (only showing real collected sample history — zero fabricated history!), battery, uptime, network throughput.
7. **Settings & Security:** Grouped tonal sections (`Connection`, `Appearance`, `Remote Controls`, `Screen Mirroring`, `Security`, `About`), System/Dark/Light theme, Dynamic Color toggle, Accent color chips, Haptic toggle, Stream FPS selector, Biometric Lock.

---

## 5. Implemented Visual Verification & Contrast Refinement

- **Custom Surface Contrast Fix:** Material 3 `Surface(color = ...)` defaults `contentColor` inconsistently when supplied custom tonal colors (`#222B3A`, `#293447`). During initial emulator inspection (`screen_3_pairing.png`), card titles appeared muted until `contentColor = MaterialTheme.colorScheme.onSurface` (`#F5F7FF`) was added explicitly across `NexusCard`, `DeviceStatusCard`, and `QuickControlTile` in `core/components/NexusComponents.kt`.
- **Clean Emulator Verification (`1080x2400`, API 36):** Post-fix clean captures of **Onboarding**, **Select Computer** (including mDNS discovery card + `+` FAB), and **Pair Windows PC** confirmed crisp `#F5F7FF` heading contrast, `#35C5F4` pill CTA legibility, `#10121C` / `#222B3A` tonal hierarchy, edge-to-edge system bar padding, and zero text truncation or runtime crashes.
- **Component & Shell Instrumentation (`ComposeUiScreensTest`):** Verified `ConnectionStatusIndicator`, `DeviceStatusCard`, `QuickControlTile`, `MetricCard`, and the 6-tab `NexusBottomNavigation` (`Dashboard`, `Controls`, `Mirror`, `Files`, `Devices`, `Settings`) on `medium_phone(AVD) - 16`.
