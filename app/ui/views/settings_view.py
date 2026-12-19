"""Persistent Liquid Glass Settings View (7 Categorized Sections)."""

import json
import os
import sys

from PySide6.QtCore import Qt, Signal
from PySide6.QtWidgets import (
    QComboBox,
    QFormLayout,
    QFrame,
    QHBoxLayout,
    QLabel,
    QMessageBox,
    QScrollArea,
    QSpinBox,
    QVBoxLayout,
    QWidget,
)

from app.config import settings
from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.repositories.settings_repo import SettingsRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassToggle


def _set_windows_startup(enabled: bool) -> None:
    """Registers or removes NEXUS Remote from HKCU Windows Run key when frozen or explicit."""
    if sys.platform != "win32":
        return
    try:
        import winreg

        key_path = r"Software\Microsoft\Windows\CurrentVersion\Run"
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, key_path, 0, winreg.KEY_SET_VALUE) as key:
            if enabled:
                if getattr(sys, "frozen", False):
                    cmd = f'"{sys.executable}" --minimized'
                else:
                    cmd = f'"{sys.executable}" -m app.main --minimized'
                winreg.SetValueEx(key, "NEXUSRemote", 0, winreg.REG_SZ, cmd)
            else:
                try:
                    winreg.DeleteValue(key, "NEXUSRemote")
                except FileNotFoundError:
                    pass
    except Exception:
        pass


class SettingsView(QWidget):
    """Comprehensive settings panel with persistence in SQLite & live Liquid Glass updates."""

    settings_saved = Signal(str)

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.load_from_state()

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setFrameShape(QFrame.Shape.NoFrame)

        root = QWidget()
        layout = QVBoxLayout(root)
        layout.setContentsMargins(6, 6, 10, 16)
        layout.setSpacing(14)

        p = glass_theme.palette

        # Header + Save
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)
        left = QVBoxLayout()
        title = QLabel("Settings & System Preferences")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Customize Liquid Glass aesthetics, server ports, TLS policy, screen encoding, and storage behavior")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, stretch=1)

        save_btn = GlassButton("Save & Apply Settings", variant="primary")
        save_btn.clicked.connect(self.save_settings)
        hl.addWidget(save_btn)
        layout.addWidget(hdr)

        # 1. General
        gen_card, gen_form = self._make_section("GENERAL & WINDOWS INTEGRATION", p.primary_accent)
        self.minimize_tray_toggle = GlassToggle(checked=glass_theme.minimize_to_tray)
        self.start_win_toggle = GlassToggle(checked=glass_theme.start_with_windows)
        self.language_combo = QComboBox()
        self.language_combo.addItems(["English"])
        gen_form.addRow("Minimize Window to System Tray:", self.minimize_tray_toggle)
        gen_form.addRow("Launch Minimized on Windows Sign-In:", self.start_win_toggle)
        gen_form.addRow("Application Language:", self.language_combo)
        layout.addWidget(gen_card)

        # 2. Appearance (Liquid Glass Controls)
        app_card, app_form = self._make_section("APPEARANCE & LIQUID GLASS ENGINE", p.purple_accent)
        self.theme_combo = QComboBox()
        self.theme_combo.addItems(["dark", "light"])
        self.accent_combo = QComboBox()
        self.accent_combo.addItems(["cyan", "mint", "purple"])
        self.glass_intensity_combo = QComboBox()
        self.glass_intensity_combo.addItems(["subtle", "balanced", "vivid"])
        self.blur_combo = QComboBox()
        self.blur_combo.addItems(["high", "low", "off"])
        self.animations_toggle = GlassToggle(checked=glass_theme.animations_enabled)
        self.reduced_effects_toggle = GlassToggle(checked=glass_theme.reduced_effects)

        app_form.addRow("Theme Mode:", self.theme_combo)
        app_form.addRow("Accent Highlight:", self.accent_combo)
        app_form.addRow("Glass Surface Opacity:", self.glass_intensity_combo)
        app_form.addRow("Backdrop Blur Quality:", self.blur_combo)
        app_form.addRow("Smooth UI Animations:", self.animations_toggle)
        app_form.addRow("Reduced Effects Mode (Low GPU):", self.reduced_effects_toggle)
        layout.addWidget(app_card)

        # 3. Network
        net_card, net_form = self._make_section("NETWORK & TRANSPORT", p.secondary_accent)
        self.port_spin = QSpinBox()
        self.port_spin.setRange(1024, 65535)
        self.rate_spin = QSpinBox()
        self.rate_spin.setRange(10, 500)
        self.sessions_spin = QSpinBox()
        self.sessions_spin.setRange(1, 10)
        net_form.addRow("HTTPS / WebSocket Port:", self.port_spin)
        net_form.addRow("Max Input Actions / Second:", self.rate_spin)
        net_form.addRow("Max Concurrent Mobile Sessions:", self.sessions_spin)
        layout.addWidget(net_card)

        # 4. Security
        sec_card, sec_form = self._make_section("SECURITY & PAIRING POLICY", p.success)
        self.tls_toggle = GlassToggle(checked=settings.enable_tls)
        self.pairing_spin = QSpinBox()
        self.pairing_spin.setRange(30, 600)
        self.pairing_spin.setSuffix(" sec")
        sec_form.addRow("Enforce TLS Encryption (Recommended):", self.tls_toggle)
        sec_form.addRow("Ephemeral QR / PIN Timeout:", self.pairing_spin)
        layout.addWidget(sec_card)

        # 5. Screen Streaming
        scr_card, scr_form = self._make_section("SCREEN STREAMING DEFAULTS", p.primary_accent)
        self.fps_spin = QSpinBox()
        self.fps_spin.setRange(5, 60)
        self.fps_spin.setSuffix(" FPS")
        self.quality_spin = QSpinBox()
        self.quality_spin.setRange(30, 95)
        self.quality_spin.setSuffix(" %")
        self.width_spin = QSpinBox()
        self.width_spin.setRange(640, 3840)
        self.width_spin.setSingleStep(160)
        self.width_spin.setSuffix(" px")
        scr_form.addRow("Target Frame Rate:", self.fps_spin)
        scr_form.addRow("JPEG Stream Quality:", self.quality_spin)
        scr_form.addRow("Max Downscale Width:", self.width_spin)
        layout.addWidget(scr_card)

        # 6. Storage & Diagnostics
        st_card, st_form = self._make_section("STORAGE & DIAGNOSTICS", p.warning)
        log_path_lbl = QLabel(str(settings.logs_dir))
        log_path_lbl.setStyleSheet(f"font-family: Consolas; font-size: 11px; color: {p.text_secondary}; background: transparent;")
        log_path_lbl.setWordWrap(True)

        open_logs_btn = GlassButton("Open Logs Directory", variant="secondary")
        open_logs_btn.setFixedWidth(180)
        open_logs_btn.clicked.connect(self._open_logs_dir)

        self.log_level_combo = QComboBox()
        self.log_level_combo.addItems(["INFO", "DEBUG", "WARNING"])

        st_form.addRow("Diagnostics Log Folder:", log_path_lbl)
        st_form.addRow("Inspect Folder:", open_logs_btn)
        st_form.addRow("Agent Log Verbosity:", self.log_level_combo)
        layout.addWidget(st_card)

        layout.addStretch()
        scroll.setWidget(root)
        outer.addWidget(scroll)

    def _make_section(self, heading: str, accent: str):
        p = glass_theme.palette
        card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=accent)
        vl = QVBoxLayout(card)
        vl.setContentsMargins(18, 16, 18, 16)
        vl.setSpacing(12)

        lbl = QLabel(heading)
        lbl.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {accent}; background: transparent;"
        )
        vl.addWidget(lbl)

        form = QFormLayout()
        form.setLabelAlignment(Qt.AlignmentFlag.AlignLeft)
        form.setHorizontalSpacing(24)
        form.setVerticalSpacing(10)
        vl.addLayout(form)
        return card, form

    def load_from_state(self):
        self.minimize_tray_toggle.setChecked(glass_theme.minimize_to_tray)
        self.start_win_toggle.setChecked(glass_theme.start_with_windows)
        self.theme_combo.setCurrentText(glass_theme.theme_mode)
        self.accent_combo.setCurrentText(glass_theme.accent_name)
        self.glass_intensity_combo.setCurrentText(glass_theme.glass_intensity)
        self.blur_combo.setCurrentText(glass_theme.blur_intensity)
        self.animations_toggle.setChecked(glass_theme.animations_enabled)
        self.reduced_effects_toggle.setChecked(glass_theme.reduced_effects)

        self.port_spin.setValue(int(settings.port))
        self.rate_spin.setValue(int(settings.input_rate_limit_per_second))
        self.sessions_spin.setValue(int(settings.max_concurrent_sessions))
        self.tls_toggle.setChecked(bool(settings.enable_tls))
        self.pairing_spin.setValue(int(settings.pairing_timeout_seconds))

        scr = app_state.get_screen_config()
        self.fps_spin.setValue(int(scr.get("fps", 24)))
        self.quality_spin.setValue(int(scr.get("quality", 75)))
        self.width_spin.setValue(int(scr.get("max_width", 1280)))
        self.log_level_combo.setCurrentText(settings.log_level)

    def _open_logs_dir(self):
        path = str(settings.logs_dir)
        if os.path.isdir(path):
            try:
                os.startfile(path)
            except Exception as exc:
                QMessageBox.warning(self, "Logs Directory", str(exc))

    def save_settings(self):
        port_changed = settings.port != self.port_spin.value() or settings.enable_tls != self.tls_toggle.isChecked()

        settings.port = self.port_spin.value()
        settings.input_rate_limit_per_second = self.rate_spin.value()
        settings.max_concurrent_sessions = self.sessions_spin.value()
        settings.enable_tls = self.tls_toggle.isChecked()
        settings.pairing_timeout_seconds = self.pairing_spin.value()
        settings.log_level = self.log_level_combo.currentText()

        app_state.update_screen_config(
            fps=self.fps_spin.value(),
            quality=self.quality_spin.value(),
            max_width=self.width_spin.value(),
        )

        # Persist UI Theme & Preferences
        glass_theme.apply_dict(
            {
                "theme_mode": self.theme_combo.currentText(),
                "accent_name": self.accent_combo.currentText(),
                "glass_intensity": self.glass_intensity_combo.currentText(),
                "blur_intensity": self.blur_combo.currentText(),
                "animations_enabled": self.animations_toggle.isChecked(),
                "reduced_effects": self.reduced_effects_toggle.isChecked(),
                "minimize_to_tray": self.minimize_tray_toggle.isChecked(),
                "start_with_windows": self.start_win_toggle.isChecked(),
                "language": self.language_combo.currentText(),
            },
            emit=True,
        )
        glass_theme.save_to_db()

        # Persist Runtime & Screen Settings
        with db_manager.get_session() as session:
            repo = SettingsRepository(session)
            repo.set(
                "agent_runtime_config",
                json.dumps(
                    {
                        "port": settings.port,
                        "enable_tls": settings.enable_tls,
                        "pairing_timeout_seconds": settings.pairing_timeout_seconds,
                        "input_rate_limit_per_second": settings.input_rate_limit_per_second,
                        "max_concurrent_sessions": settings.max_concurrent_sessions,
                        "log_level": settings.log_level,
                    }
                ),
            )
            repo.set("screen_streaming_config", json.dumps(app_state.get_screen_config()))

        if os.environ.get("QT_QPA_PLATFORM") != "offscreen":
            _set_windows_startup(glass_theme.start_with_windows)

        note = (
            "Settings persisted. Restart the Remote Agent to apply port/TLS changes."
            if port_changed
            else "Preferences & Liquid Glass appearance saved."
        )
        self.settings_saved.emit(note)
        if os.environ.get("QT_QPA_PLATFORM") != "offscreen" and self.isVisible():
            QMessageBox.information(self, "Settings Saved", note)
