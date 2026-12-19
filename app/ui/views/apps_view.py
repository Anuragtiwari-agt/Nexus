"""Applications & Windows Desktop Session Control View."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QFrame,
    QHBoxLayout,
    QHeaderView,
    QLabel,
    QLineEdit,
    QScrollArea,
    QTableWidget,
    QTableWidgetItem,
    QVBoxLayout,
    QWidget,
)

from app.modules.app_manager.service import app_manager_service
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassDialog, GlassStatusIndicator


class ApplicationsView(QWidget):
    """Search, launch approved Windows utilities, and control running desktop windows."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._quick_buttons = []
        self._init_ui()
        self.refresh_running_apps()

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

        # Header + Live Search
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)

        left = QVBoxLayout()
        title = QLabel("Application & Window Management")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Launch approved Windows utilities and inspect or control running desktop windows")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, stretch=1)

        self.search_input = QLineEdit()
        self.search_input.setPlaceholderText("Filter applications or processes...")
        self.search_input.setFixedWidth(250)
        self.search_input.textChanged.connect(self._apply_filter)
        hl.addWidget(self.search_input)

        refresh_btn = GlassButton("Refresh Windows", variant="secondary")
        refresh_btn.clicked.connect(self.refresh_running_apps)
        hl.addWidget(refresh_btn)
        layout.addWidget(hdr)

        # Approved Quick Launch Strip
        launch_card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=p.secondary_accent)
        ll = QVBoxLayout(launch_card)
        ll.setContentsMargins(16, 14, 16, 14)
        ll.setSpacing(10)

        l_title = QLabel("APPROVED QUICK LAUNCH UTILITIES")
        l_title.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.secondary_accent}; background: transparent;"
        )
        ll.addWidget(l_title)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(8)
        for app_info in app_manager_service.list_approved_apps():
            btn = GlassButton(f"Launch {app_info['name']}", variant="secondary")
            btn.clicked.connect(lambda _=False, aid=app_info["id"]: self.launch_app(aid))
            btn_row.addWidget(btn)
            self._quick_buttons.append((app_info["name"].lower(), btn))
        btn_row.addStretch()
        ll.addLayout(btn_row)
        layout.addWidget(launch_card)

        # Running Applications Table
        tbl_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        tl = QVBoxLayout(tbl_card)
        tl.setContentsMargins(16, 14, 16, 14)
        tl.setSpacing(10)

        th = QHBoxLayout()
        t_lbl = QLabel("ACTIVE TOP-LEVEL WINDOWS")
        t_lbl.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        th.addWidget(t_lbl)
        th.addStretch()
        self.app_count_pill = GlassStatusIndicator("0 WINDOWS", "info")
        th.addWidget(self.app_count_pill)
        tl.addLayout(th)

        self.table = QTableWidget(0, 5)
        self.table.setHorizontalHeaderLabels(["Window Title", "Process", "PID", "Memory (MB)", "Window Controls"])
        self.table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.table.horizontalHeader().setSectionResizeMode(4, QHeaderView.ResizeMode.ResizeToContents)
        self.table.verticalHeader().setVisible(False)
        self.table.setAlternatingRowColors(True)
        self.table.setMinimumHeight(340)
        tl.addWidget(self.table)
        layout.addWidget(tbl_card, stretch=1)

        scroll.setWidget(root)
        outer.addWidget(scroll)

    def refresh_running_apps(self):
        apps = app_manager_service.list_running_apps()
        self.app_count_pill.set_status(f"{len(apps)} WINDOWS", "info" if apps else "muted")

        self.table.setRowCount(len(apps))
        for row, a in enumerate(apps):
            self.table.setRowHeight(row, 44)
            self.table.setItem(row, 0, QTableWidgetItem(a["title"][:60]))
            self.table.setItem(row, 1, QTableWidgetItem(a["process_name"]))
            self.table.setItem(row, 2, QTableWidgetItem(str(a["pid"])))
            self.table.setItem(row, 3, QTableWidgetItem(f"{a['memory_mb']:.1f}"))

            act_w = QWidget()
            act_w.setStyleSheet("background: transparent;")
            al = QHBoxLayout(act_w)
            al.setContentsMargins(4, 4, 4, 4)
            al.setSpacing(6)

            min_btn = GlassButton("Min", variant="secondary")
            min_btn.setFixedHeight(28)
            min_btn.clicked.connect(lambda _=False, h=a["hwnd"]: self.window_action(h, "minimize"))

            rest_btn = GlassButton("Focus", variant="primary")
            rest_btn.setFixedHeight(28)
            rest_btn.clicked.connect(lambda _=False, h=a["hwnd"]: self.window_action(h, "restore"))

            cls_btn = GlassButton("Close", variant="danger")
            cls_btn.setFixedHeight(28)
            cls_btn.clicked.connect(lambda _=False, h=a["hwnd"], t=a["title"]: self._confirm_close(h, t))

            al.addWidget(min_btn)
            al.addWidget(rest_btn)
            al.addWidget(cls_btn)
            self.table.setCellWidget(row, 4, act_w)

        self._apply_filter()

    def _apply_filter(self):
        q = self.search_input.text().strip().lower()
        for name, btn in self._quick_buttons:
            btn.setVisible(not q or q in name)
        for row in range(self.table.rowCount()):
            title = self.table.item(row, 0).text().lower() if self.table.item(row, 0) else ""
            proc = self.table.item(row, 1).text().lower() if self.table.item(row, 1) else ""
            self.table.setRowHidden(row, bool(q and q not in title and q not in proc))

    def _confirm_close(self, hwnd: int, title: str):
        dlg = GlassDialog(
            title="Close Application Window?",
            subtitle=f"Send graceful WM_CLOSE to '{title[:50]}'?",
            parent=self,
        )
        row = QHBoxLayout()
        row.addStretch()
        cancel = GlassButton("Cancel", variant="secondary")
        cancel.clicked.connect(dlg.reject)
        confirm = GlassButton("Close Window", variant="danger")
        confirm.clicked.connect(dlg.accept)
        row.addWidget(cancel)
        row.addWidget(confirm)
        dlg.root_layout.addLayout(row)
        if dlg.exec():
            self.window_action(hwnd, "close")

    def launch_app(self, app_id: str):
        app_manager_service.launch_approved_app(app_id)
        self.refresh_running_apps()

    def window_action(self, hwnd: int, action: str):
        app_manager_service.control_window(hwnd, action)
        self.refresh_running_apps()
