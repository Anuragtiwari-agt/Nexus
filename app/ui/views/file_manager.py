"""File Manager Whitelist & Active Transfer Center View."""

import os

from PySide6.QtCore import Qt, QTimer
from PySide6.QtWidgets import (
    QFileDialog,
    QFrame,
    QHBoxLayout,
    QHeaderView,
    QInputDialog,
    QLabel,
    QMessageBox,
    QScrollArea,
    QTableWidget,
    QTableWidgetItem,
    QVBoxLayout,
    QWidget,
)

from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassStatusIndicator


class FileManagerView(QWidget):
    """Manage sandboxed folder whitelist and inspect live/recent Android file transfers."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.refresh_directories()
        self.refresh_transfers()

        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_transfers)
        self.timer.start(2500)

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
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)

        left = QVBoxLayout()
        title = QLabel("File Manager & Transfer Center")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel(
            "Explicitly whitelist Windows directories accessible to mobile clients and monitor file uploads & downloads"
        )
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, stretch=1)

        add_btn = GlassButton("+ Add Permitted Folder", variant="primary")
        add_btn.clicked.connect(self.add_directory)
        hl.addWidget(add_btn)
        layout.addWidget(hdr)

        # Permitted Directories Card
        dir_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        dl = QVBoxLayout(dir_card)
        dl.setContentsMargins(16, 14, 16, 14)
        dl.setSpacing(10)

        dh = QHBoxLayout()
        dir_hdr = QLabel("WHITELISTED HOST DIRECTORIES")
        dir_hdr.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        dh.addWidget(dir_hdr)
        dh.addStretch()
        self.dir_count_pill = GlassStatusIndicator("0 FOLDERS", "muted")
        dh.addWidget(self.dir_count_pill)
        dl.addLayout(dh)

        self.table = QTableWidget(0, 5)
        self.table.setHorizontalHeaderLabels(["Alias", "Full System Path", "Access Mode", "Status", "Actions"])
        self.table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.table.horizontalHeader().setSectionResizeMode(4, QHeaderView.ResizeMode.ResizeToContents)
        self.table.verticalHeader().setVisible(False)
        self.table.setAlternatingRowColors(True)
        self.table.setMinimumHeight(230)
        dl.addWidget(self.table)
        layout.addWidget(dir_card)

        # Live & Recent File Transfers Card
        tx_card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=p.secondary_accent)
        tl = QVBoxLayout(tx_card)
        tl.setContentsMargins(16, 14, 16, 14)
        tl.setSpacing(10)

        th = QHBoxLayout()
        tx_hdr = QLabel("FILE TRANSFER ACTIVITY")
        tx_hdr.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.secondary_accent}; background: transparent;"
        )
        th.addWidget(tx_hdr)
        th.addStretch()
        self.tx_count_pill = GlassStatusIndicator("0 TRANSFERS", "muted")
        th.addWidget(self.tx_count_pill)
        refresh_tx_btn = GlassButton("Refresh", variant="secondary")
        refresh_tx_btn.setFixedHeight(30)
        refresh_tx_btn.clicked.connect(self.refresh_transfers)
        th.addWidget(refresh_tx_btn)
        tl.addLayout(th)

        self.tx_table = QTableWidget(0, 6)
        self.tx_table.setHorizontalHeaderLabels(
            ["Time", "Direction", "File Name", "Size", "Status", "Destination / Source"]
        )
        self.tx_table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.tx_table.verticalHeader().setVisible(False)
        self.tx_table.setAlternatingRowColors(True)
        self.tx_table.setMinimumHeight(200)
        tl.addWidget(self.tx_table)
        layout.addWidget(tx_card)

        layout.addStretch()
        scroll.setWidget(root)
        outer.addWidget(scroll)

    def refresh_directories(self):
        with db_manager.get_session() as session:
            dirs = DirectoryRepository(session).list_all()

        self.dir_count_pill.set_status(f"{len(dirs)} FOLDERS", "info" if dirs else "muted")
        self.table.setRowCount(len(dirs))
        for row, entry in enumerate(dirs):
            self.table.setRowHeight(row, 46)
            self.table.setItem(row, 0, QTableWidgetItem(entry.alias))
            self.table.setItem(row, 1, QTableWidgetItem(entry.canonical_path))
            self.table.setItem(row, 2, QTableWidgetItem("Read-Only" if entry.is_read_only else "Read / Write"))

            status_item = QTableWidgetItem("Enabled" if entry.is_active else "Disabled")
            status_item.setForeground(Qt.GlobalColor.green if entry.is_active else Qt.GlobalColor.gray)
            self.table.setItem(row, 3, status_item)

            action_w = QWidget()
            action_w.setStyleSheet("background: transparent;")
            al = QHBoxLayout(action_w)
            al.setContentsMargins(4, 4, 4, 4)
            al.setSpacing(6)

            toggle_btn = GlassButton("Disable" if entry.is_active else "Enable", variant="secondary")
            toggle_btn.setFixedHeight(30)
            toggle_btn.clicked.connect(lambda _=False, eid=entry.id, act=entry.is_active: self.toggle_active(eid, not act))

            open_btn = GlassButton("Open", variant="secondary")
            open_btn.setFixedHeight(30)
            open_btn.clicked.connect(lambda _=False, p_str=entry.canonical_path: self._open_folder(p_str))

            del_btn = GlassButton("Remove", variant="danger")
            del_btn.setFixedHeight(30)
            del_btn.clicked.connect(lambda _=False, eid=entry.id: self.delete_directory(eid))

            al.addWidget(toggle_btn)
            al.addWidget(open_btn)
            al.addWidget(del_btn)
            self.table.setCellWidget(row, 4, action_w)

    def refresh_transfers(self):
        transfers = app_state.get_transfers()[:40]
        self.tx_count_pill.set_status(
            f"{len(transfers)} TRANSFERS", "success" if transfers else "muted"
        )
        self.tx_table.setRowCount(len(transfers))
        for row, tx in enumerate(transfers):
            self.tx_table.setRowHeight(row, 36)
            updated = tx.get("updated_at")
            ts = updated.strftime("%H:%M:%S") if hasattr(updated, "strftime") else str(updated or "--:--:--")[:8]
            size_b = int(tx.get("total_bytes", 0) or 0)
            size_str = f"{size_b / (1024 * 1024):.2f} MB" if size_b >= 1024 * 1024 else f"{size_b / 1024:.1f} KB"
            self.tx_table.setItem(row, 0, QTableWidgetItem(ts))
            self.tx_table.setItem(row, 1, QTableWidgetItem(str(tx.get("direction", "TRANSFER")).upper()))
            self.tx_table.setItem(row, 2, QTableWidgetItem(str(tx.get("filename", ""))))
            self.tx_table.setItem(row, 3, QTableWidgetItem(size_str))
            self.tx_table.setItem(row, 4, QTableWidgetItem(str(tx.get("status", "COMPLETED"))))
            self.tx_table.setItem(row, 5, QTableWidgetItem(str(tx.get("path", ""))))

    def _open_folder(self, path_str: str):
        if os.path.isdir(path_str):
            try:
                os.startfile(path_str)
            except Exception as exc:
                QMessageBox.warning(self, "Open Folder", f"Could not open folder: {exc}")

    def add_directory(self):
        folder = QFileDialog.getExistingDirectory(self, "Select Permitted Directory")
        if not folder:
            return
        alias, ok = QInputDialog.getText(self, "Folder Alias", "Friendly display name:", text=os.path.basename(folder) or folder)
        if not ok or not alias.strip():
            return
        try:
            with db_manager.get_session() as session:
                DirectoryRepository(session).add(alias.strip(), folder, is_read_only=False)
            self.refresh_directories()
        except Exception as exc:
            QMessageBox.warning(self, "Error", f"Could not add directory: {exc}")

    def toggle_active(self, entry_id: int, is_active: bool):
        with db_manager.get_session() as session:
            DirectoryRepository(session).toggle_active(entry_id, is_active)
        self.refresh_directories()

    def delete_directory(self, entry_id: int):
        with db_manager.get_session() as session:
            DirectoryRepository(session).remove(entry_id)
        self.refresh_directories()
