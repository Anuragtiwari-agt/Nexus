"""Applications & Window Management View."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QLabel,
    QPushButton,
    QTableWidget,
    QTableWidgetItem,
    QHeaderView,
    QFrame,
    QGridLayout,
)

from app.modules.app_manager.service import app_manager_service


class ApplicationsView(QWidget):
    """Inspects running desktop windows and launches approved applications."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()
        self.refresh_running_apps()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        header = QHBoxLayout()
        title_box = QVBoxLayout()
        title = QLabel("Applications & Windows")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Manage open desktop windows and launch approved administrative tools")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        title_box.addWidget(title)
        title_box.addWidget(subtitle)
        header.addLayout(title_box)

        header.addStretch()

        refresh_btn = QPushButton("Refresh Windows")
        refresh_btn.setProperty("class", "secondary-btn")
        refresh_btn.clicked.connect(self.refresh_running_apps)
        header.addWidget(refresh_btn)

        layout.addLayout(header)

        # Approved Launchers Section
        approved_title = QLabel("Approved Quick Launch Registry")
        approved_title.setStyleSheet("font-weight: 600; color: #38BDF8;")
        layout.addWidget(approved_title)

        launcher_box = QHBoxLayout()
        for app in app_manager_service.list_approved_apps():
            btn = QPushButton(f"Launch {app['name']}")
            btn.setProperty("class", "secondary-btn")
            btn.clicked.connect(lambda _, aid=app["id"]: self.launch_app(aid))
            launcher_box.addWidget(btn)
        launcher_box.addStretch()
        layout.addLayout(launcher_box)

        # Running Windows Table
        table_title = QLabel("Running Desktop Windows")
        table_title.setStyleSheet("font-weight: 600; color: #F8FAFC; margin-top: 10px;")
        layout.addWidget(table_title)

        self.table = QTableWidget()
        self.table.setColumnCount(5)
        self.table.setHorizontalHeaderLabels([
            "Window Title",
            "Process Name",
            "PID",
            "Memory (RAM)",
            "Window Controls",
        ])
        self.table.horizontalHeader().setSectionResizeMode(0, QHeaderView.ResizeMode.Stretch)
        self.table.verticalHeader().setVisible(False)
        layout.addWidget(self.table)

    def refresh_running_apps(self):
        apps = app_manager_service.list_running_apps()
        self.table.setRowCount(len(apps))
        for row, a in enumerate(apps):
            self.table.setItem(row, 0, QTableWidgetItem(a["title"]))
            self.table.setItem(row, 1, QTableWidgetItem(a["process_name"]))
            self.table.setItem(row, 2, QTableWidgetItem(str(a["pid"])))
            self.table.setItem(row, 3, QTableWidgetItem(f"{a['memory_mb']} MB"))

            # Controls
            btn_widget = QWidget()
            btn_layout = QHBoxLayout(btn_widget)
            btn_layout.setContentsMargins(4, 2, 4, 2)
            btn_layout.setSpacing(4)

            min_btn = QPushButton("Min")
            min_btn.setProperty("class", "secondary-btn")
            min_btn.clicked.connect(lambda _, h=a["hwnd"]: self.window_action(h, "minimize"))
            btn_layout.addWidget(min_btn)

            max_btn = QPushButton("Max")
            max_btn.setProperty("class", "secondary-btn")
            max_btn.clicked.connect(lambda _, h=a["hwnd"]: self.window_action(h, "maximize"))
            btn_layout.addWidget(max_btn)

            close_btn = QPushButton("Close")
            close_btn.setProperty("class", "danger-btn")
            close_btn.clicked.connect(lambda _, h=a["hwnd"]: self.window_action(h, "close"))
            btn_layout.addWidget(close_btn)

            self.table.setCellWidget(row, 4, btn_widget)

    def launch_app(self, app_id: str):
        app_manager_service.launch_approved_app(app_id)
        self.refresh_running_apps()

    def window_action(self, hwnd: int, action: str):
        app_manager_service.control_window(hwnd, action)
        self.refresh_running_apps()
