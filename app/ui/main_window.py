"""Main Desktop Dashboard Window for NEXUS Remote."""

import sys
from PySide6.QtCore import Qt
from PySide6.QtGui import QIcon, QCloseEvent
from PySide6.QtWidgets import (
    QMainWindow,
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QStackedWidget,
    QPushButton,
    QLabel,
    QButtonGroup,
)

from app.config import settings
from app.ui.styles.theme import GLOBAL_STYLESHEET
from app.ui.views import (
    DashboardView,
    PairingView,
    DevicesView,
    SystemMonitorView,
    FileManagerView,
    ApplicationsView,
    LogsView,
    SettingsView,
    AboutView,
)
from app.ui.widgets.status_pill import StatusPill
from app.core.application_state import app_state


class MainWindow(QMainWindow):
    """Primary application window with sidebar navigation and stacked view container."""

    def __init__(self, server_runner, parent=None):
        super().__init__(parent)
        self.server_runner = server_runner
        self.is_quitting = False

        self.setWindowTitle(f"{settings.app_name} Desktop Agent (v{settings.version})")
        self.setMinimumSize(1020, 680)
        self.setStyleSheet(GLOBAL_STYLESHEET)

        self._init_ui()

    def _init_ui(self):
        central_widget = QWidget()
        self.setCentralWidget(central_widget)

        root_layout = QHBoxLayout(central_widget)
        root_layout.setContentsMargins(0, 0, 0, 0)
        root_layout.setSpacing(0)

        # 1. Left Sidebar
        sidebar = QWidget()
        sidebar.setObjectName("SidebarWidget")
        sidebar_layout = QVBoxLayout(sidebar)
        sidebar_layout.setContentsMargins(0, 0, 0, 16)
        sidebar_layout.setSpacing(4)

        # Logo and Title
        logo = QLabel("NEXUS REMOTE")
        logo.setObjectName("SidebarLogo")
        sidebar_layout.addWidget(logo)

        ver_label = QLabel(f"Desktop v{settings.version}")
        ver_label.setObjectName("SidebarVersion")
        sidebar_layout.addWidget(ver_label)

        # Navigation Buttons Group
        self.nav_btn_group = QButtonGroup(self)
        self.nav_btn_group.setExclusive(True)

        nav_items = [
            ("Dashboard", 0),
            ("Device Pairing", 1),
            ("Device Management", 2),
            ("System Monitor", 3),
            ("File Manager", 4),
            ("Applications", 5),
            ("Activity Logs", 6),
            ("Settings", 7),
            ("About", 8),
        ]

        self.nav_buttons = []
        for label, idx in nav_items:
            btn = QPushButton(f"  {label}")
            btn.setProperty("class", "nav-btn")
            btn.setCheckable(True)
            if idx == 0:
                btn.setChecked(True)
            btn.clicked.connect(lambda _, index=idx: self.switch_view(index))
            self.nav_btn_group.addButton(btn, idx)
            sidebar_layout.addWidget(btn)
            self.nav_buttons.append(btn)

        sidebar_layout.addStretch()

        # Sidebar Bottom Status Pill
        self.sidebar_status = StatusPill("AGENT READY", "info")
        sidebar_layout.addWidget(self.sidebar_status, alignment=Qt.AlignmentFlag.AlignCenter)

        root_layout.addWidget(sidebar)

        # 2. Right Content Area (QStackedWidget)
        self.stacked_widget = QStackedWidget()
        self.stacked_widget.setObjectName("ContentWidget")

        # Instantiate Views
        self.dashboard_view = DashboardView(self.server_runner, self)
        self.pairing_view = PairingView(self)
        self.pairing_view.pairing_attention_needed.connect(self._focus_pairing_view)
        self.devices_view = DevicesView(self)
        self.system_view = SystemMonitorView(self)
        self.files_view = FileManagerView(self)
        self.apps_view = ApplicationsView(self)
        self.logs_view = LogsView(self)
        self.settings_view = SettingsView(self)
        self.about_view = AboutView(self)

        self.stacked_widget.addWidget(self.dashboard_view)  # 0
        self.stacked_widget.addWidget(self.pairing_view)    # 1
        self.stacked_widget.addWidget(self.devices_view)    # 2
        self.stacked_widget.addWidget(self.system_view)     # 3
        self.stacked_widget.addWidget(self.files_view)      # 4
        self.stacked_widget.addWidget(self.apps_view)       # 5
        self.stacked_widget.addWidget(self.logs_view)       # 6
        self.stacked_widget.addWidget(self.settings_view)   # 7
        self.stacked_widget.addWidget(self.about_view)      # 8

        root_layout.addWidget(self.stacked_widget)

    def _focus_pairing_view(self):
        """Brings the Device Pairing tab forward cleanly when a phone asks to pair."""
        if not self.isVisible():
            self.showNormal()
        self.raise_()
        self.activateWindow()
        if len(self.nav_buttons) > 1:
            self.nav_buttons[1].setChecked(True)
        self.switch_view(1)

    def switch_view(self, index: int):
        self.stacked_widget.setCurrentIndex(index)
        # Auto-refresh views upon navigation
        if index == 2:
            self.devices_view.refresh_devices_table()
        elif index == 4:
            self.files_view.refresh_directories()
        elif index == 5:
            self.apps_view.refresh_running_apps()
        elif index == 6:
            self.logs_view.refresh_logs()

    def closeEvent(self, event: QCloseEvent):
        """Minimizes to system tray instead of terminating when user closes window."""
        if not self.is_quitting:
            event.ignore()
            self.hide()
        else:
            event.accept()
