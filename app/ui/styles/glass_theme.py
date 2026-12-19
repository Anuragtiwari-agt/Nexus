"""Centralized Liquid Glass Theme System for NEXUS Remote Desktop."""

from dataclasses import dataclass
from enum import IntEnum
import json
import logging
from typing import Dict

from PySide6.QtCore import QObject, Signal
from PySide6.QtGui import QColor

logger = logging.getLogger(__name__)


class GlassLevel(IntEnum):
    BACKGROUND = 1   # Navigation & large secondary containers
    STANDARD = 2     # Cards & metric panels
    ELEVATED = 3     # Dialogs, floating toolbars, notifications
    INTERACTIVE = 4  # Buttons, active tabs, toggles


@dataclass(frozen=True)
class GlassPalette:
    is_dark: bool
    background_main: str
    background_secondary: str
    glass_primary_alpha: float
    glass_secondary_alpha: float
    glass_elevated_alpha: float
    glass_interactive_alpha: float
    glass_border: str
    glass_highlight: str
    primary_accent: str
    secondary_accent: str
    purple_accent: str
    success: str
    warning: str
    error: str
    text_primary: str
    text_secondary: str
    text_muted: str
    input_bg: str
    table_bg: str
    table_alt_bg: str


DARK_PALETTE = GlassPalette(
    is_dark=True,
    background_main="#080C18",
    background_secondary="#101827",
    glass_primary_alpha=0.055,
    glass_secondary_alpha=0.085,
    glass_elevated_alpha=0.12,
    glass_interactive_alpha=0.16,
    glass_border="rgba(255, 255, 255, 0.16)",
    glass_highlight="rgba(255, 255, 255, 0.20)",
    primary_accent="#43C8FF",
    secondary_accent="#56E5C0",
    purple_accent="#A78BFA",
    success="#32D583",
    warning="#FFB547",
    error="#FF647C",
    text_primary="#F5F8FF",
    text_secondary="#9AAAC0",
    text_muted="#69788F",
    input_bg="rgba(16, 24, 39, 0.78)",
    table_bg="rgba(16, 24, 39, 0.56)",
    table_alt_bg="rgba(255, 255, 255, 0.03)",
)

LIGHT_PALETTE = GlassPalette(
    is_dark=False,
    background_main="#EEF4FB",
    background_secondary="#F9FBFF",
    glass_primary_alpha=0.68,
    glass_secondary_alpha=0.80,
    glass_elevated_alpha=0.92,
    glass_interactive_alpha=0.96,
    glass_border="rgba(15, 23, 42, 0.12)",
    glass_highlight="rgba(255, 255, 255, 0.85)",
    primary_accent="#0284C7",
    secondary_accent="#059669",
    purple_accent="#7C3AED",
    success="#10B981",
    warning="#D97706",
    error="#E11D48",
    text_primary="#0D1526",
    text_secondary="#475569",
    text_muted="#64748B",
    input_bg="rgba(255, 255, 255, 0.88)",
    table_bg="rgba(255, 255, 255, 0.72)",
    table_alt_bg="rgba(15, 23, 42, 0.03)",
)

ACCENT_PRESETS: Dict[str, Dict[str, str]] = {
    "cyan": {"dark": "#43C8FF", "light": "#0284C7"},
    "mint": {"dark": "#56E5C0", "light": "#059669"},
    "purple": {"dark": "#A78BFA", "light": "#7C3AED"},
}


class GlassThemeManager(QObject):
    """Centralized runtime design tokens & dynamic stylesheet builder."""

    theme_changed = Signal()

    def __init__(self):
        super().__init__()
        self.theme_mode: str = "dark"          # dark | light
        self.accent_name: str = "cyan"         # cyan | mint | purple
        self.glass_intensity: str = "balanced" # subtle | balanced | vivid
        self.blur_intensity: str = "high"      # off | low | high
        self.animations_enabled: bool = True
        self.reduced_effects: bool = False
        self.minimize_to_tray: bool = True
        self.start_with_windows: bool = False
        self.language: str = "English"
        self.radius_card: int = 18
        self.radius_control: int = 10
        self.anim_duration_ms: int = 180

    @property
    def palette(self) -> GlassPalette:
        base = DARK_PALETTE if self.theme_mode == "dark" else LIGHT_PALETTE
        accent_map = ACCENT_PRESETS.get(self.accent_name, ACCENT_PRESETS["cyan"])
        accent = accent_map["dark"] if base.is_dark else accent_map["light"]
        if accent == base.primary_accent:
            return base
        return GlassPalette(
            is_dark=base.is_dark,
            background_main=base.background_main,
            background_secondary=base.background_secondary,
            glass_primary_alpha=base.glass_primary_alpha,
            glass_secondary_alpha=base.glass_secondary_alpha,
            glass_elevated_alpha=base.glass_elevated_alpha,
            glass_interactive_alpha=base.glass_interactive_alpha,
            glass_border=base.glass_border,
            glass_highlight=base.glass_highlight,
            primary_accent=accent,
            secondary_accent=base.secondary_accent,
            purple_accent=base.purple_accent,
            success=base.success,
            warning=base.warning,
            error=base.error,
            text_primary=base.text_primary,
            text_secondary=base.text_secondary,
            text_muted=base.text_muted,
            input_bg=base.input_bg,
            table_bg=base.table_bg,
            table_alt_bg=base.table_alt_bg,
        )

    def alpha_for_level(self, level: GlassLevel) -> float:
        p = self.palette
        raw = {
            GlassLevel.BACKGROUND: p.glass_primary_alpha,
            GlassLevel.STANDARD: p.glass_secondary_alpha,
            GlassLevel.ELEVATED: p.glass_elevated_alpha,
            GlassLevel.INTERACTIVE: p.glass_interactive_alpha,
        }[level]
        if not p.is_dark:
            return raw
        multiplier = {"subtle": 0.72, "balanced": 1.0, "vivid": 1.35}.get(self.glass_intensity, 1.0)
        return min(0.28, raw * multiplier)

    def surface_qcolor(self, level: GlassLevel) -> QColor:
        p = self.palette
        color = QColor(255, 255, 255)
        color.setAlphaF(self.alpha_for_level(level))
        return color

    def border_qcolor(self, highlight: bool = False, accent: str | None = None) -> QColor:
        if accent:
            c = QColor(accent)
            c.setAlphaF(0.45 if self.palette.is_dark else 0.55)
            return c
        c = QColor(255, 255, 255) if self.palette.is_dark else QColor(15, 23, 42)
        if highlight:
            c.setAlphaF(0.26 if self.palette.is_dark else 0.22)
        else:
            c.setAlphaF(0.16 if self.palette.is_dark else 0.12)
        return c

    def blur_radius_px(self) -> int:
        if self.reduced_effects or self.blur_intensity == "off":
            return 0
        return 22 if self.blur_intensity == "high" else 10

    def effective_anim_ms(self) -> int:
        return self.anim_duration_ms if (self.animations_enabled and not self.reduced_effects) else 0

    def to_dict(self) -> Dict[str, object]:
        return {
            "theme_mode": self.theme_mode,
            "accent_name": self.accent_name,
            "glass_intensity": self.glass_intensity,
            "blur_intensity": self.blur_intensity,
            "animations_enabled": self.animations_enabled,
            "reduced_effects": self.reduced_effects,
            "minimize_to_tray": self.minimize_to_tray,
            "start_with_windows": self.start_with_windows,
            "language": self.language,
        }

    def apply_dict(self, data: Dict[str, object], emit: bool = True) -> None:
        if "theme_mode" in data and str(data["theme_mode"]) in ("dark", "light"):
            self.theme_mode = str(data["theme_mode"])
        if "accent_name" in data and str(data["accent_name"]) in ACCENT_PRESETS:
            self.accent_name = str(data["accent_name"])
        if "glass_intensity" in data and str(data["glass_intensity"]) in ("subtle", "balanced", "vivid"):
            self.glass_intensity = str(data["glass_intensity"])
        if "blur_intensity" in data and str(data["blur_intensity"]) in ("off", "low", "high"):
            self.blur_intensity = str(data["blur_intensity"])
        if "animations_enabled" in data:
            self.animations_enabled = bool(data["animations_enabled"])
        if "reduced_effects" in data:
            self.reduced_effects = bool(data["reduced_effects"])
        if "minimize_to_tray" in data:
            self.minimize_to_tray = bool(data["minimize_to_tray"])
        if "start_with_windows" in data:
            self.start_with_windows = bool(data["start_with_windows"])
        if "language" in data:
            self.language = str(data["language"])
        if emit:
            self.theme_changed.emit()

    def load_from_db(self) -> None:
        try:
            from app.database.database import db_manager
            from app.database.repositories.settings_repo import SettingsRepository

            with db_manager.get_session() as session:
                raw = SettingsRepository(session).get("ui_preferences")
                if raw:
                    self.apply_dict(json.loads(raw), emit=False)
        except Exception as exc:
            logger.debug("Using default GlassTheme settings (%s)", exc)

    def save_to_db(self) -> None:
        try:
            from app.database.database import db_manager
            from app.database.repositories.settings_repo import SettingsRepository

            with db_manager.get_session() as session:
                SettingsRepository(session).set("ui_preferences", json.dumps(self.to_dict()))
        except Exception as exc:
            logger.warning("Failed to persist UI settings: %s", exc)

    def build_stylesheet(self) -> str:
        p = self.palette
        accent_rgba_20 = f"rgba({QColor(p.primary_accent).red()}, {QColor(p.primary_accent).green()}, {QColor(p.primary_accent).blue()}, 0.22)"
        accent_rgba_45 = f"rgba({QColor(p.primary_accent).red()}, {QColor(p.primary_accent).green()}, {QColor(p.primary_accent).blue()}, 0.45)"
        err_rgba_20 = f"rgba({QColor(p.error).red()}, {QColor(p.error).green()}, {QColor(p.error).blue()}, 0.20)"
        err_rgba_45 = f"rgba({QColor(p.error).red()}, {QColor(p.error).green()}, {QColor(p.error).blue()}, 0.50)"
        return f"""
QMainWindow {{
    background-color: {p.background_main};
}}

QWidget {{
    color: {p.text_primary};
    font-family: 'Segoe UI', -apple-system, BlinkMacSystemFont, Roboto, sans-serif;
    font-size: 13px;
}}

QScrollArea, QScrollArea > QWidget > QWidget {{
    background: transparent;
    border: none;
}}

/* Glass Inputs & Pickers */
QLineEdit, QSpinBox, QComboBox {{
    background-color: {p.input_bg};
    color: {p.text_primary};
    border: 1px solid {p.glass_border};
    border-radius: {self.radius_control}px;
    padding: 7px 11px;
    selection-background-color: {p.primary_accent};
}}

QLineEdit:focus, QSpinBox:focus, QComboBox:focus {{
    border: 1px solid {p.primary_accent};
}}

QComboBox QAbstractItemView {{
    background-color: {p.background_secondary};
    color: {p.text_primary};
    border: 1px solid {p.glass_border};
    selection-background-color: {accent_rgba_20};
}}

/* Buttons */
QPushButton.primary-btn {{
    background-color: {accent_rgba_20};
    color: {p.text_primary};
    font-weight: 600;
    border: 1px solid {accent_rgba_45};
    border-radius: {self.radius_control}px;
    padding: 8px 16px;
}}

QPushButton.primary-btn:hover {{
    background-color: {accent_rgba_45};
}}

QPushButton.secondary-btn {{
    background-color: rgba(255, 255, 255, 0.08);
    color: {p.text_primary};
    font-weight: 500;
    border: 1px solid {p.glass_border};
    border-radius: {self.radius_control}px;
    padding: 8px 16px;
}}

QPushButton.secondary-btn:hover {{
    background-color: rgba(255, 255, 255, 0.14);
    border-color: {p.glass_highlight};
}}

QPushButton.danger-btn {{
    background-color: {err_rgba_20};
    color: {p.error};
    font-weight: 600;
    border: 1px solid {err_rgba_45};
    border-radius: {self.radius_control}px;
    padding: 8px 16px;
}}

QPushButton.danger-btn:hover {{
    background-color: {err_rgba_45};
    color: #FFFFFF;
}}

/* Tables */
QTableWidget {{
    background-color: {p.table_bg};
    alternate-background-color: {p.table_alt_bg};
    border: 1px solid {p.glass_border};
    border-radius: 14px;
    gridline-color: rgba(255, 255, 255, 0.06);
    color: {p.text_primary};
    selection-background-color: {accent_rgba_20};
}}

QTableWidget::item {{
    padding: 6px 8px;
}}

QHeaderView {{
    background-color: transparent;
}}

QHeaderView::section {{
    background-color: {"rgba(16, 24, 39, 0.88)" if p.is_dark else "rgba(226, 232, 240, 0.90)"};
    color: {p.text_secondary};
    font-weight: 600;
    font-size: 12px;
    padding: 9px 10px;
    border: none;
    border-bottom: 1px solid {p.glass_border};
}}

QTableCornerButton::section {{
    background-color: transparent;
    border: none;
}}

/* Liquid Glass Progress Bars */
QProgressBar {{
    background-color: {"rgba(255, 255, 255, 0.07)" if p.is_dark else "rgba(15, 23, 42, 0.08)"};
    border: 1px solid {p.glass_border};
    border-radius: 7px;
    color: {p.text_primary};
    text-align: center;
    font-size: 11px;
    font-weight: 600;
    min-height: 16px;
}}

QProgressBar::chunk {{
    background: qlineargradient(x1:0, y1:0, x2:1, y2:0, stop:0 {p.primary_accent}, stop:1 {p.secondary_accent});
    border-radius: 6px;
}}

/* ScrollBars */
QScrollBar:vertical {{
    background: transparent;
    width: 8px;
    margin: 4px 2px;
}}

QScrollBar::handle:vertical {{
    background: rgba(154, 170, 192, 0.30);
    border-radius: 4px;
    min-height: 24px;
}}

QScrollBar::handle:vertical:hover {{
    background: {p.primary_accent};
}}

QScrollBar::add-line:vertical, QScrollBar::sub-line:vertical,
QScrollBar::add-page:vertical, QScrollBar::sub-page:vertical {{
    height: 0px;
    background: transparent;
}}

QMessageBox {{
    background-color: {p.background_secondary};
    color: {p.text_primary};
}}
"""


glass_theme = GlassThemeManager()
