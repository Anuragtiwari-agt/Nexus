"""NEXUS Remote Liquid Glass Design System exports & compatibility constants."""

from app.ui.styles.glass_theme import (
    DARK_PALETTE,
    LIGHT_PALETTE,
    GlassLevel,
    GlassPalette,
    GlassThemeManager,
    glass_theme,
)

PRIMARY_BG = DARK_PALETTE.background_main
SECONDARY_BG = DARK_PALETTE.background_secondary
SIDEBAR_BG = DARK_PALETTE.background_secondary
CARD_BG = DARK_PALETTE.background_secondary
HOVER_BG = "#1E293B"
BORDER_COLOR = DARK_PALETTE.glass_border

PRIMARY_ACCENT = DARK_PALETTE.primary_accent
ACCENT_HOVER = "#0EA5E9"
SUCCESS_COLOR = DARK_PALETTE.success
WARNING_COLOR = DARK_PALETTE.warning
ERROR_COLOR = DARK_PALETTE.error

TEXT_PRIMARY = DARK_PALETTE.text_primary
TEXT_SECONDARY = DARK_PALETTE.text_secondary
TEXT_MUTED = DARK_PALETTE.text_muted

GLOBAL_STYLESHEET = glass_theme.build_stylesheet()
