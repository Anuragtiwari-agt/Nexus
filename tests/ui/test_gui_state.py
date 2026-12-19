"""PySide6 Liquid Glass UI Tests (Offscreen Safe)."""

import json
import os

os.environ["QT_QPA_PLATFORM"] = "offscreen"

import pytest
from PySide6.QtWidgets import QApplication

from app.config import settings
from app.core.application_state import app_state
from app.database.database import DatabaseManager, db_manager
from app.database.repositories.audit_repo import AuditRepository
from app.database.repositories.device_repo import DeviceRepository
from app.database.repositories.directory_repo import DirectoryRepository
from app.database.repositories.settings_repo import SettingsRepository
from app.ui.main_window import GlassMainWindow, MainWindow
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.tray_manager import SystemTrayManager
from app.ui.widgets import (
    GlassCard,
    GlassChart,
    GlassDialog,
    GlassNotification,
    GlassSessionCard,
    GlassToggle,
    StatCard,
    StatusPill,
)


@pytest.fixture(scope="module")
def qt_app():
    app = QApplication.instance()
    if app is None:
        app = QApplication([])
    return app


def test_glass_widgets_creation_and_state(qt_app):
    card = StatCard("CPU LOAD", "25%", "8 cores")
    card.set_value("42.5%", "Active", progress=42.5)
    assert card.value_label.text() == "42.5%"

    pill = StatusPill("ONLINE", "success")
    pill.set_status("STOPPED", "danger")
    assert pill.label.text() == "STOPPED"

    toggle = GlassToggle(checked=False)
    toggle.setChecked(True)
    assert toggle.isChecked() is True

    chart = GlassChart(accent_color="#43C8FF")
    chart.push_value(12.0)
    chart.push_value(65.0)
    assert len(chart._values) == 2

    glass_card = GlassCard(level=GlassLevel.ELEVATED, interactive=True)
    assert glass_card.level == GlassLevel.ELEVATED

    sess = GlassSessionCard(
        {
            "session_id": "s1",
            "device_name": "Pixel 9 Pro",
            "client_ip": "192.168.1.55",
            "transport": "WSS",
            "authenticated": True,
            "connected_at": "2026-12-19T12:00:00Z",
        }
    )
    assert sess.session_id == "s1"

    notif = GlassNotification()
    notif.show_message("Test", "Hello Glass", level="info", duration_ms=10)
    assert notif.isVisible() is False or notif.title_lbl.text() == "Test"

    dlg = GlassDialog("Confirm", "Check modal")
    assert dlg.windowTitle() == "Confirm"


def test_main_window_navigation_theme_and_tray(qt_app, tmp_path, monkeypatch):
    test_db = DatabaseManager(f"sqlite:///{tmp_path / 'ui_test.db'}")
    test_db.create_all_tables()
    monkeypatch.setattr(db_manager, "engine", test_db.engine)
    monkeypatch.setattr(db_manager, "SessionFactory", test_db.SessionFactory)
    seed_dir = tmp_path / "shared_docs"
    seed_dir.mkdir()
    with db_manager.get_session() as session:
        DeviceRepository(session).create(
            device_id="dev-pixel-test-001",
            device_name="Pixel 9 Pro",
            client_type="android",
            public_key_pem="-----BEGIN PUBLIC KEY-----\nTEST\n-----END PUBLIC KEY-----",
            auth_token_hash="hash-abc-123",
            permissions_json='["input","screen","telemetry"]',
        )
        DirectoryRepository(session).add("TestDocs", str(seed_dir), is_read_only=False)
        AuditRepository(session).log(
            category="AUTH",
            action="PAIRING_TEST",
            status="SUCCESS",
            client_ip="192.168.1.50",
            details=None,
        )
    glass_theme.apply_dict({"theme_mode": "dark", "accent_name": "cyan", "animations_enabled": False}, emit=False)

    assert GlassMainWindow is MainWindow
    window = MainWindow(server_runner=None)
    assert settings.version == "2.0.2"

    # All 13 views (0..11 primary + 12 About)
    assert window.stacked_widget.count() == 13
    for idx in range(13):
        window.switch_view(idx)
        assert window.stacked_widget.currentIndex() == idx

    # Sidebar collapse & expand toggle
    assert window.sidebar._collapsed is False
    window.sidebar.toggle_collapsed()
    assert window.sidebar._collapsed is True
    window.sidebar.toggle_collapsed()
    assert window.sidebar._collapsed is False

    # Pairing QR & PIN generation
    window.pairing_view.refresh_pairing_session()
    assert len(window.pairing_view.pin_display.text()) == 6
    assert window.pairing_view.qr_label.pixmap() is not None

    # Live dashboard telemetry refresh (CPU/RAM/Network/Disk/Battery)
    window.dashboard_view.update_telemetry()
    assert window.dashboard_view.card_cpu.value_label.text() != ""
    assert window.dashboard_view.card_ram.value_label.text() != ""

    # Theme switch & settings persistence
    window.settings_view.theme_combo.setCurrentText("light")
    window.settings_view.accent_combo.setCurrentText("mint")
    window.settings_view.save_settings()
    assert glass_theme.theme_mode == "light"
    assert glass_theme.accent_name == "mint"

    with db_manager.get_session() as session:
        saved_ui = SettingsRepository(session).get("ui_preferences")
        assert saved_ui is not None
        assert json.loads(saved_ui)["theme_mode"] == "light"

    # Restore default dark theme
    glass_theme.apply_dict({"theme_mode": "dark", "accent_name": "cyan", "animations_enabled": True}, emit=True)

    # System Tray Manager wiring
    tray = SystemTrayManager(main_window=window, server_runner=None)
    tray.open_settings()
    assert window.stacked_widget.currentIndex() == 11
    tray.open_pairing_tab()
    assert window.stacked_widget.currentIndex() == 8

    # Transfer activity reflection in FileManagerView
    app_state.record_transfer("upload", "demo_glass.txt", "C:/demo/demo_glass.txt", 2048, 2048, "COMPLETED")
    window.file_manager_view.refresh_transfers()
    assert window.file_manager_view.tx_table.rowCount() >= 1

    window.is_quitting = True
    window.close()
