"""System Tray Controller managing background minimization, menus, and toasts."""

import sys
from PySide6.QtCore import Qt, QObject
from PySide6.QtGui import QIcon, QPixmap, QPainter, QColor
from PySide6.QtWidgets import (
    QSystemTrayIcon,
    QMenu,
    QApplication,
)

from app.config import settings
from app.core.application_state import app_state


def create_tray_icon_pixmap() -> QPixmap:
    """Draws a clean procedural 32x32 accent icon for the Windows system tray."""
    pixmap = QPixmap(32, 32)
    pixmap.fill(Qt.GlobalColor.transparent)

    painter = QPainter(pixmap)
    painter.setRenderHint(QPainter.RenderHint.Antialiasing)

    # Outer circle #101722
    painter.setBrush(QColor("#101722"))
    painter.setPen(QColor("#38BDF8"))
    painter.drawEllipse(2, 2, 28, 28)

    # Inner core #38BDF8
    painter.setBrush(QColor("#38BDF8"))
    painter.setPen(Qt.PenStyle.NoPen)
    painter.drawEllipse(10, 10, 12, 12)

    painter.end()
    return pixmap


class SystemTrayManager(QObject):
    """Controls the Windows notification area icon, popup menus, and background lifecycle."""

    def __init__(self, main_window, server_runner, parent=None):
        super().__init__(parent)
        self.main_window = main_window
        self.server_runner = server_runner

        self.tray_icon = QSystemTrayIcon(self)
        self.icon_pixmap = create_tray_icon_pixmap()
        self.tray_icon.setIcon(QIcon(self.icon_pixmap))
        self.tray_icon.setToolTip(f"{settings.app_name} - Agent Online")

        self._build_menu()
        self.tray_icon.activated.connect(self._on_activated)
        self.tray_icon.show()

    def _build_menu(self):
        menu = QMenu()
        menu.setStyleSheet("""
            QMenu {
                background-color: #141E2B;
                border: 1px solid #2A3B4E;
                color: #F8FAFC;
                padding: 4px;
            }
            QMenu::item {
                padding: 6px 20px;
                border-radius: 4px;
            }
            QMenu::item:selected {
                background-color: #0c4a6e;
                color: #38BDF8;
            }
        """)

        # Open Dashboard
        open_action = menu.addAction("Open Dashboard")
        open_action.triggered.connect(self.show_main_window)

        menu.addSeparator()

        # Start / Stop Server
        self.toggle_action = menu.addAction("Start Remote Access")
        self.toggle_action.triggered.connect(self._toggle_server)

        # Emergency Cutoff
        self.cutoff_action = menu.addAction("Toggle Emergency Cutoff")
        self.cutoff_action.triggered.connect(self._toggle_cutoff)

        menu.addSeparator()

        # Settings
        settings_action = menu.addAction("Settings")
        settings_action.triggered.connect(lambda: self._navigate_to(7))

        menu.addSeparator()

        # Exit
        exit_action = menu.addAction("Exit NEXUS Remote")
        exit_action.triggered.connect(self.quit_application)

        self.tray_icon.setContextMenu(menu)

    def _on_activated(self, reason):
        if reason in (
            QSystemTrayIcon.ActivationReason.Trigger,
            QSystemTrayIcon.ActivationReason.DoubleClick,
        ):
            self.show_main_window()

    def show_main_window(self):
        self.main_window.show()
        self.main_window.setWindowState(
            self.main_window.windowState() & ~Qt.WindowState.WindowMinimized | Qt.WindowState.WindowActive
        )
        self.main_window.activateWindow()

    def _navigate_to(self, view_idx: int):
        self.show_main_window()
        self.main_window.switch_view(view_idx)

    def _toggle_server(self):
        if app_state.server_running:
            self.server_runner.stop()
            self.toggle_action.setText("Start Remote Access")
            self.show_toast("Remote Access Stopped", "Communication server is offline.")
        else:
            self.server_runner.start()
            self.toggle_action.setText("Stop Remote Access")
            self.show_toast("Remote Access Active", f"Server listening on port {settings.port}.")

    def _toggle_cutoff(self):
        active = not app_state.emergency_cutoff_active
        app_state.set_emergency_cutoff(active)
        msg = "Remote input suspended." if active else "Remote input resumed."
        self.show_toast("Emergency Cutoff", msg)

    def show_toast(self, title: str, message: str):
        self.tray_icon.showMessage(
            title,
            message,
            QSystemTrayIcon.MessageIcon.Information,
            3000,
        )

    def quit_application(self):
        """Clean shutdown procedure for agent, server, and background workers."""
        self.server_runner.stop()
        self.main_window.is_quitting = True
        self.tray_icon.hide()
        QApplication.quit()
