"""Windows System Tray Integration for NEXUS Remote Desktop Agent."""

import os

from PySide6.QtCore import QObject, Qt, Signal
from PySide6.QtGui import QAction, QColor, QFont, QIcon, QPainter, QPen, QPixmap
from PySide6.QtWidgets import QApplication, QMenu, QSystemTrayIcon

from app.core.application_state import app_state
from app.core.event_manager import event_manager


def create_tray_icon_pixmap() -> QIcon:
    """Generates a Liquid Glass NEXUS tray icon programmatically."""
    pixmap = QPixmap(64, 64)
    pixmap.fill(Qt.GlobalColor.transparent)

    painter = QPainter(pixmap)
    painter.setRenderHint(QPainter.RenderHint.Antialiasing)

    # Deep navy frosted capsule
    painter.setBrush(QColor("#080C18"))
    painter.setPen(QPen(QColor("#43C8FF"), 3))
    painter.drawRoundedRect(4, 4, 56, 56, 14, 14)

    # Subtle inner mint accent ring
    painter.setPen(QPen(QColor("#56E5C0"), 1))
    painter.setBrush(Qt.BrushStyle.NoBrush)
    painter.drawRoundedRect(8, 8, 48, 48, 10, 10)

    # Cyan 'N' Monogram
    painter.setPen(QColor("#43C8FF"))
    font = QFont("Segoe UI", 28, QFont.Weight.Bold)
    painter.setFont(font)
    painter.drawText(pixmap.rect(), Qt.AlignmentFlag.AlignCenter, "N")
    painter.end()

    return QIcon(pixmap)


class SystemTrayManager(QObject):
    """Manages Windows tray icon, dynamic agent menu actions, and real-time notifications."""

    toast_requested = Signal(str, str)

    def __init__(self, main_window, server_runner):
        super().__init__()
        self.main_window = main_window
        self.server_runner = server_runner

        self.tray_icon = QSystemTrayIcon(create_tray_icon_pixmap(), self)
        self.tray_icon.setToolTip("NEXUS Remote Desktop Agent (Liquid Glass)")

        self._build_menu()
        self.tray_icon.activated.connect(self._on_tray_activated)
        self.toast_requested.connect(self.show_toast)

        event_manager.subscribe(
            "pairing_approval_requested",
            lambda p: self.toast_requested.emit(
                "Pairing Approval Needed",
                f"{p.get('client_name', 'Android Device')} ({p.get('client_ip', '')}) wants to pair.",
            ),
        )
        event_manager.subscribe(
            "session_started",
            lambda p: self.toast_requested.emit(
                "Remote Session Started",
                f"{p.get('device_name', 'Device')} connected.",
            ),
        )
        event_manager.subscribe(
            "session_disconnected",
            lambda p: self.toast_requested.emit(
                "Remote Session Ended",
                f"{p.get('device_name', 'Device')} disconnected.",
            ),
        )
        event_manager.subscribe(
            "transfer_completed",
            lambda p: self.toast_requested.emit(
                "File Transfer Completed",
                f"{p.get('direction', 'TRANSFER').upper()}: {p.get('filename', '')}",
            ),
        )

        if QSystemTrayIcon.isSystemTrayAvailable() and os.environ.get("QT_QPA_PLATFORM") != "offscreen":
            self.tray_icon.show()

    def _build_menu(self):
        self.menu = QMenu()

        self.status_header_action = QAction("Agent Status: Initializing", self)
        self.status_header_action.setEnabled(False)

        self.open_action = QAction("Open NEXUS Dashboard", self)
        self.open_action.triggered.connect(self.show_main_window)

        self.pair_action = QAction("Pair Mobile Device (QR / PIN)", self)
        self.pair_action.triggered.connect(self.open_pairing_tab)

        self.toggle_server_action = QAction("Toggle Remote Agent", self)
        self.toggle_server_action.triggered.connect(self.toggle_server)

        self.cutoff_action = QAction("Toggle Emergency Cutoff", self)
        self.cutoff_action.triggered.connect(self.toggle_cutoff)

        self.settings_action = QAction("Settings", self)
        self.settings_action.triggered.connect(self.open_settings)

        self.exit_action = QAction("Exit NEXUS Remote", self)
        self.exit_action.triggered.connect(self.exit_application)

        self.menu.addAction(self.status_header_action)
        self.menu.addSeparator()
        self.menu.addAction(self.open_action)
        self.menu.addAction(self.pair_action)
        self.menu.addSeparator()
        self.menu.addAction(self.toggle_server_action)
        self.menu.addAction(self.cutoff_action)
        self.menu.addSeparator()
        self.menu.addAction(self.settings_action)
        self.menu.addSeparator()
        self.menu.addAction(self.exit_action)

        self.menu.aboutToShow.connect(self._sync_menu_labels)
        self.tray_icon.setContextMenu(self.menu)

    def _sync_menu_labels(self):
        if app_state.emergency_cutoff_active:
            self.status_header_action.setText("Status: EMERGENCY CUTOFF ACTIVE")
        elif app_state.server_running:
            self.status_header_action.setText(
                f"Status: ONLINE ({app_state.active_sessions_count} active sessions)"
            )
        else:
            self.status_header_action.setText("Status: STOPPED")

        self.toggle_server_action.setText(
            "Stop Remote Agent" if app_state.server_running else "Start Remote Agent"
        )
        self.cutoff_action.setText(
            "Disable Emergency Cutoff" if app_state.emergency_cutoff_active else "Activate Emergency Cutoff"
        )

    def _on_tray_activated(self, reason):
        if reason in (
            QSystemTrayIcon.ActivationReason.DoubleClick,
            QSystemTrayIcon.ActivationReason.Trigger,
        ):
            self.show_main_window()

    def show_main_window(self):
        self.main_window.showNormal()
        self.main_window.raise_()
        self.main_window.activateWindow()

    def open_pairing_tab(self):
        self.main_window.switch_view(8)
        self.show_main_window()

    def open_settings(self):
        self.main_window.switch_view(11)
        self.show_main_window()

    def toggle_server(self):
        if hasattr(self.main_window, "dashboard_view"):
            self.main_window.dashboard_view.toggle_server()

    def toggle_cutoff(self):
        if hasattr(self.main_window, "dashboard_view"):
            self.main_window.dashboard_view.toggle_emergency()

    def show_toast(self, title: str, message: str):
        if self.tray_icon.isVisible():
            self.tray_icon.showMessage(title, message, QSystemTrayIcon.MessageIcon.Information, 4500)

    def exit_application(self):
        self.main_window.is_quitting = True
        if self.tray_icon.isVisible():
            self.tray_icon.hide()
        if self.server_runner:
            self.server_runner.stop()
        QApplication.quit()
