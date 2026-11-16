"""Paired Devices Management View."""

from datetime import datetime
import json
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
    QMessageBox,
    QDialog,
    QCheckBox,
)

from app.database.database import db_manager
from app.database.repositories.device_repo import DeviceRepository
from app.core.application_state import app_state


class PermissionsDialog(QDialog):
    """Dialog to edit granular permissions for a paired device."""

    ALL_PERMISSIONS = [
        ("system", "System Telemetry & Metrics"),
        ("input", "Remote Mouse & Keyboard Input"),
        ("files", "Sandboxed File Manager"),
        ("power", "Power Management (Lock, Sleep, Shutdown)"),
        ("apps", "Application & Window Control"),
        ("media", "Media & Audio Controls"),
        ("clipboard", "Clipboard Synchronization"),
        ("screen", "Screen Capture & Live Streaming"),
    ]

    def __init__(self, current_permissions: list, parent=None):
        super().__init__(parent)
        self.setWindowTitle("Edit Device Permissions")
        self.setFixedSize(380, 400)
        self.setStyleSheet("background-color: #1A2433; color: #F8FAFC;")

        layout = QVBoxLayout(self)
        layout.setContentsMargins(20, 20, 20, 20)

        header = QLabel("Grant or Revoke Specific Access Scopes:")
        header.setStyleSheet("font-weight: 600; color: #38BDF8; margin-bottom: 10px;")
        layout.addWidget(header)

        self.checkboxes = {}
        for perm_key, perm_label in self.ALL_PERMISSIONS:
            cb = QCheckBox(perm_label)
            cb.setChecked(perm_key in current_permissions)
            cb.setStyleSheet("color: #F8FAFC; padding: 4px;")
            self.checkboxes[perm_key] = cb
            layout.addWidget(cb)

        layout.addStretch()

        btn_box = QHBoxLayout()
        btn_box.addStretch()
        cancel_btn = QPushButton("Cancel")
        cancel_btn.setProperty("class", "secondary-btn")
        cancel_btn.clicked.connect(self.reject)
        btn_box.addWidget(cancel_btn)

        save_btn = QPushButton("Save Permissions")
        save_btn.setProperty("class", "primary-btn")
        save_btn.clicked.connect(self.accept)
        btn_box.addWidget(save_btn)

        layout.addLayout(btn_box)

    def get_selected_permissions(self) -> list:
        return [k for k, cb in self.checkboxes.items() if cb.isChecked()]


class DevicesView(QWidget):
    """View to list, edit permissions, and revoke authorized devices."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()
        self.refresh_devices_table()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        header_layout = QHBoxLayout()
        title_box = QVBoxLayout()
        title = QLabel("Device Management")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Authorized mobile clients and permission settings")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        title_box.addWidget(title)
        title_box.addWidget(subtitle)
        header_layout.addLayout(title_box)

        header_layout.addStretch()

        refresh_btn = QPushButton("Refresh List")
        refresh_btn.setProperty("class", "secondary-btn")
        refresh_btn.clicked.connect(self.refresh_devices_table)
        header_layout.addWidget(refresh_btn)

        layout.addLayout(header_layout)

        # Table
        self.table = QTableWidget()
        self.table.setColumnCount(6)
        self.table.setHorizontalHeaderLabels([
            "Device Name",
            "Client Type",
            "Status",
            "Permissions",
            "Last Seen",
            "Actions",
        ])
        self.table.horizontalHeader().setSectionResizeMode(0, QHeaderView.ResizeMode.Stretch)
        self.table.horizontalHeader().setSectionResizeMode(3, QHeaderView.ResizeMode.Stretch)
        self.table.verticalHeader().setVisible(False)
        layout.addWidget(self.table)

    def refresh_devices_table(self):
        with db_manager.get_session() as session:
            repo = DeviceRepository(session)
            raw_devices = repo.list_all()
            devices = [
                {
                    "device_id": dev.device_id,
                    "device_name": dev.device_name,
                    "client_type": dev.client_type,
                    "is_blocked": dev.is_blocked,
                    "permissions": dev.get_permissions(),
                    "last_seen": dev.last_seen_at.strftime("%Y-%m-%d %H:%M") if dev.last_seen_at else "Never",
                }
                for dev in raw_devices
            ]
            app_state.update_paired_count(len(devices))

        self.table.setRowCount(len(devices))
        for row, dev in enumerate(devices):
            self.table.setItem(row, 0, QTableWidgetItem(dev["device_name"]))
            self.table.setItem(row, 1, QTableWidgetItem(dev["client_type"]))

            status_item = QTableWidgetItem("REVOKED" if dev["is_blocked"] else "AUTHORIZED")
            status_item.setForeground(Qt.GlobalColor.red if dev["is_blocked"] else Qt.GlobalColor.green)
            self.table.setItem(row, 2, status_item)

            self.table.setItem(row, 3, QTableWidgetItem(", ".join(dev["permissions"])))
            self.table.setItem(row, 4, QTableWidgetItem(dev["last_seen"]))

            btn_widget = QWidget()
            btn_layout = QHBoxLayout(btn_widget)
            btn_layout.setContentsMargins(4, 2, 4, 2)
            btn_layout.setSpacing(6)

            perm_btn = QPushButton("Permissions")
            perm_btn.setProperty("class", "secondary-btn")
            perm_btn.clicked.connect(lambda _, d_id=dev["device_id"], p=dev["permissions"]: self.edit_device_permissions(d_id, p))
            btn_layout.addWidget(perm_btn)

            block_text = "Unblock" if dev["is_blocked"] else "Revoke"
            revoke_btn = QPushButton(block_text)
            revoke_btn.setProperty("class", "danger-btn" if not dev["is_blocked"] else "primary-btn")
            revoke_btn.clicked.connect(lambda _, d_id=dev["device_id"], blk=not dev["is_blocked"]: self.toggle_block(d_id, blk))
            btn_layout.addWidget(revoke_btn)

            self.table.setCellWidget(row, 5, btn_widget)

    def toggle_block(self, device_id: str, is_blocked: bool):
        with db_manager.get_session() as session:
            repo = DeviceRepository(session)
            repo.set_blocked(device_id, is_blocked)
        self.refresh_devices_table()

    def edit_device_permissions(self, device_id: str, current_perms: list):
        dialog = PermissionsDialog(current_perms, self)
        if dialog.exec():
            selected = dialog.get_selected_permissions()
            with db_manager.get_session() as session:
                repo = DeviceRepository(session)
                repo.update_permissions(device_id, json.dumps(selected))
            self.refresh_devices_table()
