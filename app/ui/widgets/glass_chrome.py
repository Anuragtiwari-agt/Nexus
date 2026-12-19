"""GlassMainWindow navigation chrome: GlassNavigationItem, GlassSidebar, GlassTopBar."""

from datetime import datetime
from typing import List, Optional, Tuple

from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtWidgets import (
    QButtonGroup,
    QFrame,
    QHBoxLayout,
    QLabel,
    QPushButton,
    QVBoxLayout,
    QWidget,
)

from app.config import settings
from app.core.application_state import app_state
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets.glass_components import GlassButton, GlassCard, GlassStatusIndicator


class GlassNavigationItem(QPushButton):
    """Interactive Level-4 sidebar navigation row supporting expanded & collapsed icon mode."""

    def __init__(self, icon_glyph: str, label: str, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.icon_glyph = icon_glyph
        self.full_label = label
        self._collapsed = False
        self.setCheckable(True)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setMinimumHeight(40)
        self.setToolTip(label)
        self._update_text_and_style()
        glass_theme.theme_changed.connect(self._update_text_and_style)

    def set_collapsed(self, collapsed: bool) -> None:
        self._collapsed = collapsed
        self._update_text_and_style()

    def _update_text_and_style(self) -> None:
        p = glass_theme.palette
        if self._collapsed:
            self.setText(self.icon_glyph)
            pad = "8px 0px"
            align = "center"
        else:
            self.setText(f"  {self.icon_glyph}   {self.full_label}")
            pad = "9px 14px"
            align = "left"

        from PySide6.QtGui import QColor
        c = QColor(p.primary_accent)
        checked_bg = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.18)"
        checked_border = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.42)"
        self.setStyleSheet(
            f"QPushButton {{ text-align: {align}; padding: {pad}; margin: 2px 6px; "
            f"border: 1px solid transparent; border-radius: 12px; background: transparent; "
            f"color: {p.text_secondary}; font-size: 13px; font-weight: 500; }}"
            f"QPushButton:hover {{ background: rgba(255,255,255,0.07); color: {p.text_primary}; "
            f"border-color: rgba(255,255,255,0.12); }}"
            f"QPushButton:checked {{ background: {checked_bg}; color: {p.primary_accent}; "
            f"border: 1px solid {checked_border}; font-weight: 700; }}"
        )


class GlassSidebar(GlassCard):
    """Collapsible frosted glass left navigation sidebar with 11 items & bottom agent footer."""

    route_selected = Signal(int)
    collapse_toggled = Signal(bool)
    help_clicked = Signal()
    settings_clicked = Signal()

    def __init__(self, nav_specs: List[Tuple[str, str, int]], parent: Optional[QWidget] = None):
        super().__init__(level=GlassLevel.BACKGROUND, radius=20, parent=parent)
        self._collapsed = False
        self._nav_specs = nav_specs
        self.setFixedWidth(238)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(8, 14, 8, 14)
        layout.setSpacing(4)

        # Header Brand + Collapse toggle
        top_row = QHBoxLayout()
        top_row.setContentsMargins(8, 2, 4, 8)

        self.brand_badge = QLabel("N")
        self.brand_badge.setFixedSize(34, 34)
        self.brand_badge.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self.brand_text_col = QWidget()
        brand_col_layout = QVBoxLayout(self.brand_text_col)
        brand_col_layout.setContentsMargins(0, 0, 0, 0)
        brand_col_layout.setSpacing(0)
        self.logo_lbl = QLabel("NEXUS REMOTE")
        self.logo_lbl.setObjectName("SidebarLogo")
        self.ver_lbl = QLabel(f"Desktop v{settings.version}")
        self.ver_lbl.setObjectName("SidebarVersion")
        brand_col_layout.addWidget(self.logo_lbl)
        brand_col_layout.addWidget(self.ver_lbl)

        self.collapse_btn = QPushButton("◧")
        self.collapse_btn.setFixedSize(28, 28)
        self.collapse_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self.collapse_btn.setToolTip("Collapse / Expand Sidebar")
        self.collapse_btn.clicked.connect(self.toggle_collapsed)

        top_row.addWidget(self.brand_badge)
        top_row.addSpacing(8)
        top_row.addWidget(self.brand_text_col, 1)
        top_row.addWidget(self.collapse_btn)
        layout.addLayout(top_row)

        # Nav Group
        self.btn_group = QButtonGroup(self)
        self.btn_group.setExclusive(True)
        self.nav_buttons: List[GlassNavigationItem] = []

        for icon_glyph, label, idx in nav_specs:
            btn = GlassNavigationItem(icon_glyph, label)
            if idx == 0:
                btn.setChecked(True)
            btn.clicked.connect(lambda _, i=idx: self.route_selected.emit(i))
            self.btn_group.addButton(btn, idx)
            layout.addWidget(btn)
            self.nav_buttons.append(btn)

        layout.addStretch()

        # Footer: Agent Status Pill + Settings & Help Shortcuts
        self.sidebar_status = GlassStatusIndicator("AGENT READY", "info")
        layout.addWidget(self.sidebar_status, alignment=Qt.AlignmentFlag.AlignCenter)

        self.footer_row = QWidget()
        f_layout = QHBoxLayout(self.footer_row)
        f_layout.setContentsMargins(6, 6, 6, 0)
        f_layout.setSpacing(6)
        self.settings_shortcut = GlassButton("⚙", variant="ghost")
        self.settings_shortcut.setToolTip("Settings")
        self.settings_shortcut.clicked.connect(self.settings_clicked.emit)

        self.help_shortcut = GlassButton("?", variant="ghost")
        self.help_shortcut.setToolTip("Help & About")
        self.help_shortcut.clicked.connect(self.help_clicked.emit)

        f_layout.addWidget(self.settings_shortcut, 1)
        f_layout.addWidget(self.help_shortcut, 1)
        layout.addWidget(self.footer_row)

        self._apply_brand_style()
        glass_theme.theme_changed.connect(self._apply_brand_style)

    def _apply_brand_style(self) -> None:
        p = glass_theme.palette
        self.brand_badge.setStyleSheet(
            f"background: rgba(67,200,255,0.20); border: 1px solid rgba(67,200,255,0.45); "
            f"border-radius: 10px; color: {p.primary_accent}; font-size: 16px; font-weight: 800;"
        )
        self.logo_lbl.setStyleSheet(
            f"font-size: 14px; font-weight: 800; color: {p.text_primary}; letter-spacing: 0.8px; background: transparent;"
        )
        self.ver_lbl.setStyleSheet(
            f"font-size: 11px; color: {p.text_muted}; background: transparent;"
        )
        self.collapse_btn.setStyleSheet(
            f"QPushButton {{ background: rgba(255,255,255,0.07); border: 1px solid {p.glass_border}; "
            f"border-radius: 8px; color: {p.text_secondary}; font-size: 13px; }}"
            f"QPushButton:hover {{ color: {p.primary_accent}; border-color: {p.primary_accent}; }}"
        )

    def toggle_collapsed(self) -> None:
        self._collapsed = not self._collapsed
        self.setFixedWidth(72 if self._collapsed else 238)
        self.brand_text_col.setVisible(not self._collapsed)
        self.sidebar_status.setVisible(not self._collapsed)
        for btn in self.nav_buttons:
            btn.set_collapsed(self._collapsed)
        self.collapse_toggled.emit(self._collapsed)

    def set_active_index(self, idx: int) -> None:
        btn = self.btn_group.button(idx)
        if btn is not None:
            btn.setChecked(True)


class GlassTopBar(GlassCard):
    """Floating Level-3 glass header bar showing route title, clock, status, and actions."""

    refresh_clicked = Signal()
    notifications_clicked = Signal()
    inspector_toggled = Signal()

    def __init__(self, parent: Optional[QWidget] = None):
        super().__init__(level=GlassLevel.ELEVATED, radius=18, parent=parent)
        self.setFixedHeight(62)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(18, 8, 14, 8)
        layout.setSpacing(12)

        left = QVBoxLayout()
        left.setSpacing(1)
        self.route_title = QLabel("Dashboard")
        self.route_subtitle = QLabel("NEXUS Remote Desktop Control Center")
        left.addWidget(self.route_title)
        left.addWidget(self.route_subtitle)
        layout.addLayout(left, 1)

        self.clock_label = QLabel("")
        layout.addWidget(self.clock_label)

        self.agent_pill = GlassStatusIndicator("SERVER STOPPED", "danger")
        layout.addWidget(self.agent_pill)

        self.notif_btn = GlassButton("🔔 0", variant="secondary")
        self.notif_btn.setToolTip("Recent Notifications")
        self.notif_btn.clicked.connect(self.notifications_clicked.emit)
        layout.addWidget(self.notif_btn)

        self.refresh_btn = GlassButton("↻ Refresh", variant="secondary")
        self.refresh_btn.clicked.connect(self.refresh_clicked.emit)
        layout.addWidget(self.refresh_btn)

        self.inspector_btn = GlassButton("Inspector", variant="ghost")
        self.inspector_btn.setToolTip("Toggle Context Panel")
        self.inspector_btn.clicked.connect(self.inspector_toggled.emit)
        layout.addWidget(self.inspector_btn)

        self._clock_timer = QTimer(self)
        self._clock_timer.timeout.connect(self._tick_clock)
        self._clock_timer.start(1000)
        self._tick_clock()

        self._apply_styles()
        glass_theme.theme_changed.connect(self._apply_styles)

    def _apply_styles(self) -> None:
        p = glass_theme.palette
        self.route_title.setStyleSheet(f"font-size: 16px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        self.route_subtitle.setStyleSheet(f"font-size: 11px; color: {p.text_secondary}; background: transparent;")
        self.clock_label.setStyleSheet(
            f"font-size: 12px; font-family: 'Cascadia Mono', Consolas, monospace; color: {p.text_secondary}; background: transparent;"
        )

    def set_header(self, title: str, subtitle: str) -> None:
        self.route_title.setText(title)
        self.route_subtitle.setText(subtitle)

    def _tick_clock(self) -> None:
        self.clock_label.setText(datetime.now().strftime("%a %d %b • %H:%M:%S"))
        if app_state.server_running:
            self.agent_pill.set_status("AGENT ONLINE", "success")
        else:
            self.agent_pill.set_status("SERVER STOPPED", "danger")
        notifs = len(app_state.get_notifications())
        self.notif_btn.setText(f"🔔 {notifs}")
