"""Activity & Security Audit Logs View."""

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
    QComboBox,
    QLineEdit,
)

from app.database.database import db_manager
from app.database.repositories.audit_repo import AuditRepository


class LogsView(QWidget):
    """Real-time audit log inspector for security events and command history."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()
        self.refresh_logs()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        header = QHBoxLayout()
        title_box = QVBoxLayout()
        title = QLabel("Security & Activity Logs")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Immutable audit trail of authentication events, remote commands, and security alerts")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        title_box.addWidget(title)
        title_box.addWidget(subtitle)
        header.addLayout(title_box)

        header.addStretch()

        self.category_filter = QComboBox()
        self.category_filter.addItems(["ALL", "AUTH", "SECURITY", "INPUT", "FILE", "POWER", "APP", "SYSTEM"])
        self.category_filter.setStyleSheet("background-color: #1A2433; color: #F8FAFC; padding: 6px; border: 1px solid #2A3B4E; border-radius: 6px;")
        self.category_filter.currentTextChanged.connect(self.refresh_logs)
        header.addWidget(self.category_filter)

        refresh_btn = QPushButton("Refresh Logs")
        refresh_btn.setProperty("class", "secondary-btn")
        refresh_btn.clicked.connect(self.refresh_logs)
        header.addWidget(refresh_btn)

        layout.addLayout(header)

        # Logs Table
        self.table = QTableWidget()
        self.table.setColumnCount(6)
        self.table.setHorizontalHeaderLabels([
            "Timestamp (UTC)",
            "Category",
            "Action",
            "Status",
            "Client IP",
            "Details",
        ])
        self.table.horizontalHeader().setSectionResizeMode(5, QHeaderView.ResizeMode.Stretch)
        self.table.verticalHeader().setVisible(False)
        layout.addWidget(self.table)

    def refresh_logs(self):
        category = self.category_filter.currentText()
        cat_filter = None if category == "ALL" else category

        with db_manager.get_session() as session:
            repo = AuditRepository(session)
            raw_entries = repo.list_recent(limit=150, category=cat_filter)
            entries = [
                {
                    "timestamp": entry.timestamp.strftime("%Y-%m-%d %H:%M:%S"),
                    "category": entry.category,
                    "action": entry.action,
                    "status": entry.status,
                    "client_ip": entry.client_ip,
                    "details": entry.details_json or "--",
                }
                for entry in raw_entries
            ]

        self.table.setRowCount(len(entries))
        for row, entry in enumerate(entries):
            self.table.setItem(row, 0, QTableWidgetItem(entry["timestamp"]))
            self.table.setItem(row, 1, QTableWidgetItem(entry["category"]))
            self.table.setItem(row, 2, QTableWidgetItem(entry["action"]))

            status_item = QTableWidgetItem(entry["status"])
            if entry["status"] == "SUCCESS":
                status_item.setForeground(Qt.GlobalColor.green)
            elif entry["status"] in ("DENIED", "FAILED"):
                status_item.setForeground(Qt.GlobalColor.red)
            else:
                status_item.setForeground(Qt.GlobalColor.yellow)
            self.table.setItem(row, 3, status_item)

            self.table.setItem(row, 4, QTableWidgetItem(entry["client_ip"]))
            self.table.setItem(row, 5, QTableWidgetItem(entry["details"]))
