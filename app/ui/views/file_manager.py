"""Permitted Folders & Sandboxed File Manager Settings View."""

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
    QFileDialog,
    QMessageBox,
)

from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository


class FileManagerView(QWidget):
    """Allows local PC users to whitelist folders permitted for remote mobile browsing."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()
        self.refresh_directories()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        header = QHBoxLayout()
        title_box = QVBoxLayout()
        title = QLabel("Sandboxed File Manager Whitelist")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Remote mobile clients can ONLY browse and access directories explicitly whitelisted below.")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        title_box.addWidget(title)
        title_box.addWidget(subtitle)
        header.addLayout(title_box)

        header.addStretch()

        add_btn = QPushButton("+ Add Permitted Folder")
        add_btn.setProperty("class", "primary-btn")
        add_btn.clicked.connect(self.add_directory)
        header.addWidget(add_btn)

        layout.addLayout(header)

        # Table
        self.table = QTableWidget()
        self.table.setColumnCount(5)
        self.table.setHorizontalHeaderLabels([
            "Alias Label",
            "Canonical Path",
            "Permissions",
            "Status",
            "Actions",
        ])
        self.table.horizontalHeader().setSectionResizeMode(1, QHeaderView.ResizeMode.Stretch)
        self.table.verticalHeader().setVisible(False)
        layout.addWidget(self.table)

    def refresh_directories(self):
        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            raw_dirs = repo.list_all()
            dirs = [
                {
                    "id": d.id,
                    "alias": d.alias,
                    "canonical_path": d.canonical_path,
                    "is_read_only": d.is_read_only,
                    "is_active": d.is_active,
                }
                for d in raw_dirs
            ]

        self.table.setRowCount(len(dirs))
        for row, d in enumerate(dirs):
            self.table.setItem(row, 0, QTableWidgetItem(d["alias"]))
            self.table.setItem(row, 1, QTableWidgetItem(d["canonical_path"]))
            self.table.setItem(row, 2, QTableWidgetItem("Read Only" if d["is_read_only"] else "Read / Write"))

            status_item = QTableWidgetItem("ACTIVE" if d["is_active"] else "DISABLED")
            status_item.setForeground(Qt.GlobalColor.green if d["is_active"] else Qt.GlobalColor.gray)
            self.table.setItem(row, 3, status_item)

            btn_widget = QWidget()
            btn_layout = QHBoxLayout(btn_widget)
            btn_layout.setContentsMargins(4, 2, 4, 2)
            btn_layout.setSpacing(6)

            toggle_btn = QPushButton("Disable" if d["is_active"] else "Enable")
            toggle_btn.setProperty("class", "secondary-btn")
            toggle_btn.clicked.connect(lambda _, did=d["id"], act=not d["is_active"]: self.toggle_active(did, act))
            btn_layout.addWidget(toggle_btn)

            delete_btn = QPushButton("Remove")
            delete_btn.setProperty("class", "danger-btn")
            delete_btn.clicked.connect(lambda _, did=d["id"]: self.delete_directory(did))
            btn_layout.addWidget(delete_btn)

            self.table.setCellWidget(row, 4, btn_widget)

    def add_directory(self):
        path = QFileDialog.getExistingDirectory(self, "Select Directory to Whitelist for Remote Access")
        if not path:
            return

        import os
        alias = os.path.basename(path) or "Permitted Directory"

        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            repo.add(alias=alias, raw_path=path, is_read_only=False)

        self.refresh_directories()
        QMessageBox.information(self, "Folder Whitelisted", f"'{path}' is now accessible to authorized mobile clients.")

    def toggle_active(self, entry_id: int, is_active: bool):
        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            repo.toggle_active(entry_id, is_active)
        self.refresh_directories()

    def delete_directory(self, entry_id: int):
        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            repo.remove(entry_id)
        self.refresh_directories()
