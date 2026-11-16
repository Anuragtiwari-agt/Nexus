"""UI automated tests running on PySide6 in offscreen mode."""

import os
import sys
import pytest
from PySide6.QtWidgets import QApplication

from app.api.server import ServerRunner
from app.bootstrap import bootstrap_application
from app.ui.main_window import MainWindow
from app.ui.widgets import StatCard, StatusPill


@pytest.fixture(scope="session")
def qapp():
    """Initializes a headless Qt application instance for test automation."""
    os.environ["QT_QPA_PLATFORM"] = "offscreen"
    app = QApplication.instance()
    if app is None:
        app = QApplication(["--platform", "offscreen"])
    return app


def test_stat_card_widget(qapp):
    card = StatCard("CPU Load", "45%", "8 cores")
    assert card.title_label.text() == "CPU Load"
    assert card.value_label.text() == "45%"
    assert card.subtext_label.text() == "8 cores"

    card.set_value("60%", "Utilization: 60%")
    assert card.value_label.text() == "60%"
    assert card.subtext_label.text() == "Utilization: 60%"


def test_status_pill_widget(qapp):
    pill = StatusPill("ONLINE", "success")
    assert pill.text() == "ONLINE"
    assert "pill-success" in pill.property("class")

    pill.set_status("OFFLINE", "danger")
    assert pill.text() == "OFFLINE"
    assert "pill-danger" in pill.property("class")


def test_main_window_navigation_and_views(qapp):
    bootstrap_application()
    runner = ServerRunner(host="127.0.0.1", port=9443, enable_tls=False)

    window = MainWindow(server_runner=runner)
    assert window.windowTitle() is not None
    assert window.stacked_widget.count() == 9

    # Test switching to every view index (0 to 8)
    for idx in range(9):
        window.switch_view(idx)
        assert window.stacked_widget.currentIndex() == idx

    # Test pairing view refresh
    window.pairing_view.refresh_pairing_session()
    assert len(window.pairing_view.pin_display.text()) == 6
    assert window.pairing_view.qr_label.pixmap() is not None

    # Test dashboard telemetry update call
    window.dashboard_view.update_telemetry()
    assert window.dashboard_view.card_cpu.value_label.text() != ""
