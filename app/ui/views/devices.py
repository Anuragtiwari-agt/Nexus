"""Authorized Device Management & Glass Permission Matrix View."""

import json

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QFrame,
    QHBoxLayout,
    QHeaderView,
    QLabel,
    QScrollArea,
    QTableWidget,
    QTableWidgetItem,
    QVBoxLayout,
    QWidget,
)

from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.repositories.device_repo import DeviceRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassDialog, GlassStatusIndicator, GlassToggle


class PermissionsDialog(GlassDialog):
    """Liquid Glass modal for managing granular per-device capability scopes."""

    PERMISSION_MAP = [
        ("input", "Mouse, Touchpad & Keyboard Control", "Allows cursor movement, clicks, shortcuts, and typing"),
        ("screen", "Screen Mirroring & Live Frame Stream", "Allows viewing live monitor frames via HTTPS/WebRTC"),
        ("telemetry", "Hardware Telemetry Monitoring", "Allows CPU, RAM, GPU, Disk, Network & Battery stats"),
        ("files", "Permitted Folder Browsing & Transfers", "Allows browsing whitelisted folders and uploading/downloading files"),
        ("power", "Power & Session Lock Operations", "Allows Shutdown, Restart, Sleep, and Lock Workstation"),
        ("apps", "Application Launcher & Window Controls", "Allows listing open windows and launching approved apps"),
    ]

    def __init__(self, current_permissions: list, parent=None):
        super().__init__(
            title="Device Capability Scopes",
            subtitle="Configure fine-grained permissions granted to this paired controller",
            parent=parent,
        )
        self.setMinimumWidth(470)
        p = glass_theme.palette
        self.toggles = {}

        list_card = GlassCard(level=GlassLevel.STANDARD, radius=14)
        lv = QVBoxLayout(list_card)
        lv.setContentsMargins(14, 12, 14, 12)
        lv.setSpacing(10)

        for key, label, desc in self.PERMISSION_MAP:
            row = QHBoxLayout()
            row.setSpacing(10)
            txt = QVBoxLayout()
            t = QLabel(label)
            t.setStyleSheet(f"font-size: 13px; font-weight: 600; color: {p.text_primary}; background: transparent;")
            d = QLabel(desc)
            d.setStyleSheet(f"font-size: 11px; color: {p.text_muted}; background: transparent;")
            txt.addWidget(t)
            txt.addWidget(d)
            row.addLayout(txt, stretch=1)

            toggle = GlassToggle(checked=(key in current_permissions))
            self.toggles[key] = toggle
            row.addWidget(toggle)
            lv.addLayout(row)

        self.root_layout.addWidget(list_card)

        btn_row = QHBoxLayout()
        btn_row.addStretch()
        cancel_btn = GlassButton("Cancel", variant="secondary")
        cancel_btn.clicked.connect(self.reject)
        save_btn = GlassButton("Save Permissions", variant="primary")
        save_btn.clicked.connect(self.accept)
        btn_row.addWidget(cancel_btn)
        btn_row.addWidget(save_btn)
        self.root_layout.addLayout(btn_row)

    def get_selected_permissions(self) -> list:
        return [key for key, toggle in self.toggles.items() if toggle.isChecked()]


class DevicesView(QWidget):
    """Manage paired Android devices, online states, permission scopes, and access revocation."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.refresh_devices_table()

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

        # Header
        hdr_card = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hdr = QHBoxLayout(hdr_card)
        hdr.setContentsMargins(18, 14, 18, 14)

        txt = QVBoxLayout()
        title = QLabel("Connected & Paired Devices")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Inspect authorized devices, edit permission scopes, block compromised clients, or revoke trust")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        txt.addWidget(title)
        txt.addWidget(sub)
        hdr.addLayout(txt, stretch=1)

        self.count_pill = GlassStatusIndicator("0 DEVICES", "info")
        hdr.addWidget(self.count_pill)

        refresh_btn = GlassButton("Refresh Devices", variant="secondary")
        refresh_btn.clicked.connect(self.refresh_devices_table)
        hdr.addWidget(refresh_btn)
        layout.addWidget(hdr_card)

        # Table Container
        tbl_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        tl = QVBoxLayout(tbl_card)
        tl.setContentsMargins(14, 14, 14, 14)

        self.table = QTableWidget(0, 6)
        self.table.setHorizontalHeaderLabels(
            ["Device Name", "Device ID", "Platform", "Status", "Permissions", "Actions"]
        )
        self.table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.table.horizontalHeader().setSectionResizeMode(5, QHeaderView.ResizeMode.ResizeToContents)
        self.table.verticalHeader().setVisible(False)
        self.table.setAlternatingRowColors(True)
        self.table.setMinimumHeight(420)
        tl.addWidget(self.table)

        layout.addWidget(tbl_card, stretch=1)
        scroll.setWidget(root)
        outer.addWidget(scroll)

    def refresh_devices_table(self):
        with db_manager.get_session() as session:
            devices = DeviceRepository(session).list_all()

        app_state.update_paired_count(len(devices))
        self.count_pill.set_status(f"{len(devices)} AUTHORIZED", "info" if devices else "muted")

        self.table.setRowCount(len(devices))
        for row, dev in enumerate(devices):
            self.table.setRowHeight(row, 48)
            self.table.setItem(row, 0, QTableWidgetItem(dev.device_name))
            self.table.setItem(row, 1, QTableWidgetItem(dev.device_id[:16] + "..."))
            self.table.setItem(row, 2, QTableWidgetItem(dev.client_type))

            status_text = "Blocked" if dev.is_blocked else "Authorized"
            status_item = QTableWidgetItem(status_text)
            status_item.setForeground(Qt.GlobalColor.red if dev.is_blocked else Qt.GlobalColor.green)
            self.table.setItem(row, 3, status_item)

            try:
                perms = json.loads(dev.permissions_json)
            except Exception:
                perms = []
            self.table.setItem(row, 4, QTableWidgetItem(", ".join(perms)))

            action_widget = QWidget()
            action_widget.setStyleSheet("background: transparent;")
            action_layout = QHBoxLayout(action_widget)
            action_layout.setContentsMargins(4, 4, 4, 4)
            action_layout.setSpacing(6)

            perm_btn = GlassButton("Permissions", variant="secondary")
            perm_btn.setFixedHeight(30)
            perm_btn.clicked.connect(lambda _=False, d_id=dev.device_id, c_p=perms: self.edit_device_permissions(d_id, c_p))

            block_btn = GlassButton("Unblock" if dev.is_blocked else "Block", variant="warning" if not dev.is_blocked else "success")
            block_btn.setFixedHeight(30)
            block_btn.clicked.connect(lambda _=False, d_id=dev.device_id, blk=dev.is_blocked: self.toggle_block(d_id, not blk))

            revoke_btn = GlassButton("Revoke", variant="danger")
            revoke_btn.setFixedHeight(30)
            revoke_btn.clicked.connect(lambda _=False, d_id=dev.device_id, d_name=dev.device_name: self.revoke_device(d_id, d_name))

            action_layout.addWidget(perm_btn)
            action_layout.addWidget(block_btn)
            action_layout.addWidget(revoke_btn)
            self.table.setCellWidget(row, 5, action_widget)

    def toggle_block(self, device_id: str, is_blocked: bool):
        with db_manager.get_session() as session:
            DeviceRepository(session).set_blocked(device_id, is_blocked)
        self.refresh_devices_table()

    def edit_device_permissions(self, device_id: str, current_perms: list):
        dlg = PermissionsDialog(current_perms, parent=self)
        if dlg.exec():
            new_perms = dlg.get_selected_permissions()
            with db_manager.get_session() as session:
                DeviceRepository(session).update_permissions(device_id, json.dumps(new_perms))
            self.refresh_devices_table()

    def revoke_device(self, device_id: str, device_name: str):
        dlg = GlassDialog(
            title="Revoke Device Access?",
            subtitle=f"Permanently remove '{device_name}' and invalidate its pairing credentials?",
            parent=self,
        )
        p = glass_theme.palette
        warn = QLabel(
            f"Device ID {device_id[:18]}... will need to scan a new QR code and receive explicit approval to reconnect."
        )
        warn.setWordWrap(True)
        warn.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        dlg.root_layout.addWidget(warn)

        row = QHBoxLayout()
        row.addStretch()
        cancel_btn = GlassButton("Keep Device", variant="secondary")
        cancel_btn.clicked.connect(dlg.reject)
        confirm_btn = GlassButton("Revoke Permanently", variant="danger")
        confirm_btn.clicked.connect(dlg.accept)
        row.addWidget(cancel_btn)
        row.addWidget(confirm_btn)
        dlg.root_layout.addLayout(row)

        if dlg.exec():
            with db_manager.get_session() as session:
                DeviceRepository(session).delete(device_id)
            self.refresh_devices_table()
