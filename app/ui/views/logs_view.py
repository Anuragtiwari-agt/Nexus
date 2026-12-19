"""Audit & Activity Logs Explorer View."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QComboBox,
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

from app.database.database import db_manager
from app.database.repositories.audit_repo import AuditRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassStatusIndicator


class LogsView(QWidget):
    """Searchable cryptographic audit log explorer."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.refresh_logs()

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

        # Header + Filter Bar
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)

        left = QVBoxLayout()
        title = QLabel("Activity & Security Audit Logs")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Chronological record of authentication events, remote input actions, file transfers, and power state changes")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, stretch=1)

        self.search_box = QLineEdit()
        self.search_box.setPlaceholderText("Search action, IP, details...")
        self.search_box.setFixedWidth(210)
        self.search_box.textChanged.connect(self.refresh_logs)
        hl.addWidget(self.search_box)

        self.category_filter = QComboBox()
        self.category_filter.addItems(["ALL", "AUTH", "SECURITY", "INPUT", "FILE", "SYSTEM", "APP", "POWER", "NETWORK"])
        self.category_filter.currentTextChanged.connect(self.refresh_logs)
        hl.addWidget(self.category_filter)

        refresh_btn = GlassButton("Refresh", variant="secondary")
        refresh_btn.clicked.connect(self.refresh_logs)
        hl.addWidget(refresh_btn)
        layout.addWidget(hdr)

        # Table Container
        tbl_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        tl = QVBoxLayout(tbl_card)
        tl.setContentsMargins(16, 14, 16, 14)
        tl.setSpacing(10)

        th = QHBoxLayout()
        lbl = QLabel("RECENT AUDIT EVENTS")
        lbl.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        th.addWidget(lbl)
        th.addStretch()
        self.log_count_pill = GlassStatusIndicator("0 EVENTS", "info")
        th.addWidget(self.log_count_pill)
        tl.addLayout(th)

        self.table = QTableWidget(0, 5)
        self.table.setHorizontalHeaderLabels(["Timestamp", "Category", "Action", "Status", "Client IP / Details"])
        self.table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.table.verticalHeader().setVisible(False)
        self.table.setAlternatingRowColors(True)
        self.table.setMinimumHeight(420)
        tl.addWidget(self.table)

        layout.addWidget(tbl_card, stretch=1)
        scroll.setWidget(root)
        outer.addWidget(scroll)

    def refresh_logs(self):
        selected = self.category_filter.currentText()
        category = None if selected == "ALL" else selected
        keyword = self.search_box.text().strip() or None

        with db_manager.get_session() as session:
            logs = AuditRepository(session).search(keyword=keyword, category=category, limit=150)

        self.log_count_pill.set_status(f"{len(logs)} EVENTS", "info" if logs else "muted")
        self.table.setRowCount(len(logs))
        for row, entry in enumerate(logs):
            self.table.setRowHeight(row, 36)
            ts = entry.timestamp.strftime("%Y-%m-%d %H:%M:%S") if entry.timestamp else "-"
            self.table.setItem(row, 0, QTableWidgetItem(ts))
            self.table.setItem(row, 1, QTableWidgetItem(entry.category))
            self.table.setItem(row, 2, QTableWidgetItem(entry.action))

            st_item = QTableWidgetItem(entry.status)
            if entry.status in ("BLOCKED", "FAILED", "DENIED"):
                st_item.setForeground(Qt.GlobalColor.red)
            elif entry.status == "SUCCESS":
                st_item.setForeground(Qt.GlobalColor.green)
            self.table.setItem(row, 3, st_item)

            detail = f"{entry.client_ip or 'local'}  |  {(entry.details_json or '')[:90]}"
            self.table.setItem(row, 4, QTableWidgetItem(detail))
