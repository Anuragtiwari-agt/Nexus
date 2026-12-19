"""Remote Control & Active Controller Session Management View."""

from datetime import datetime, timezone
from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtWidgets import (
    QFrame,
    QHBoxLayout,
    QLabel,
    QScrollArea,
    QVBoxLayout,
    QWidget,
)

from app.api.websocket import connection_manager
from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.repositories.device_repo import DeviceRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassSessionCard, GlassStatusIndicator, GlassToggle


class RemoteControlView(QWidget):
    """Manage connected Android controllers, permissions, cutoff, and active sessions."""

    open_logs_requested = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_sessions)
        self.timer.start(2000)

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

        # Header & Emergency Cutoff Control
        hdr_card = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hdr = QHBoxLayout(hdr_card)
        hdr.setContentsMargins(18, 14, 18, 14)

        txt = QVBoxLayout()
        title = QLabel("Remote Control Management")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Inspect connected Android controllers, enforce input cutoff, or revoke access")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        txt.addWidget(title)
        txt.addWidget(sub)
        hdr.addLayout(txt, 1)

        cutoff_lbl = QLabel("Emergency Input Cutoff:")
        cutoff_lbl.setStyleSheet(f"font-weight: 600; color: {p.text_primary}; background: transparent;")
        self.cutoff_toggle = GlassToggle(checked=app_state.emergency_cutoff_active)
        self.cutoff_toggle.toggled.connect(lambda val: app_state.set_emergency_cutoff(val))

        logs_btn = GlassButton("View Activity", variant="secondary")
        logs_btn.clicked.connect(self.open_logs_requested.emit)

        hdr.addWidget(cutoff_lbl)
        hdr.addWidget(self.cutoff_toggle)
        hdr.addWidget(logs_btn)
        layout.addWidget(hdr_card)

        # Active Controllers Section
        act_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        act_lay = QVBoxLayout(act_card)
        act_lay.setContentsMargins(18, 16, 18, 16)
        act_lay.setSpacing(10)
        act_hdr = QHBoxLayout()
        self.active_title = QLabel("ACTIVE CONTROLLERS (0)")
        self.active_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_secondary}; background: transparent;")
        self.disconnect_all_btn = GlassButton("Disconnect All", variant="danger")
        self.disconnect_all_btn.clicked.connect(self._disconnect_all)
        act_hdr.addWidget(self.active_title)
        act_hdr.addStretch()
        act_hdr.addWidget(self.disconnect_all_btn)
        act_lay.addLayout(act_hdr)

        self.active_list = QVBoxLayout()
        self.active_list.setSpacing(8)
        act_lay.addLayout(self.active_list)
        layout.addWidget(act_card)

        # Inactive Paired Devices Section
        inact_card = GlassCard(level=GlassLevel.BACKGROUND, radius=18)
        inact_lay = QVBoxLayout(inact_card)
        inact_lay.setContentsMargins(18, 16, 18, 16)
        inact_lay.setSpacing(10)
        inact_title = QLabel("PAIRED / STANDBY CONTROLLERS")
        inact_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_secondary}; background: transparent;")
        inact_lay.addWidget(inact_title)

        self.standby_list = QVBoxLayout()
        self.standby_list.setSpacing(8)
        inact_lay.addLayout(self.standby_list)
        layout.addWidget(inact_card)
        layout.addStretch()

        scroll.setWidget(root)
        outer.addWidget(scroll)
        self.refresh_sessions()

    def _clear(self, lay: QVBoxLayout) -> None:
        while lay.count():
            w = lay.takeAt(0).widget()
            if w is not None:
                w.deleteLater()

    def refresh_sessions(self) -> None:
        p = glass_theme.palette
        self.cutoff_toggle.blockSignals(True)
        self.cutoff_toggle.setChecked(app_state.emergency_cutoff_active)
        self.cutoff_toggle.blockSignals(False)

        active = app_state.get_active_sessions()
        self.active_title.setText(f"ACTIVE CONTROLLERS ({len(active)})")
        self._clear(self.active_list)

        now = datetime.now(timezone.utc)
        active_ids = set()
        if not active:
            lbl = QLabel("No Android client is currently streaming remote control commands.")
            lbl.setStyleSheet(f"color: {p.text_muted}; font-size: 12px; background: transparent;")
            self.active_list.addWidget(lbl)
        else:
            for s in active:
                active_ids.add(s.get("device_id"))
                dt = s.get("connected_at")
                secs = int((now - dt).total_seconds()) if dt else 0
                s["duration_text"] = f"{secs // 60}m {secs % 60}s"
                card = GlassSessionCard(s, is_active=True)
                card.disconnect_clicked.connect(self._disconnect_one)
                card.revoke_clicked.connect(self._revoke_device)
                self.active_list.addWidget(card)

        self._clear(self.standby_list)
        with db_manager.get_session() as db:
            devices = [
                {
                    "device_id": d.device_id,
                    "device_name": d.device_name,
                    "client_ip": "Standby / Offline",
                    "connection_type": d.client_type,
                    "permissions": d.get_permissions(),
                    "is_blocked": d.is_blocked,
                    "duration_text": "Revoked" if d.is_blocked else "Ready",
                }
                for d in DeviceRepository(db).list_all()
                if d.device_id not in active_ids
            ]

        if not devices:
            lbl = QLabel("No standby paired devices.")
            lbl.setStyleSheet(f"color: {p.text_muted}; font-size: 12px; background: transparent;")
            self.standby_list.addWidget(lbl)
        else:
            for d in devices:
                card = GlassSessionCard(d, is_active=False)
                card.revoke_clicked.connect(self._revoke_device)
                self.standby_list.addWidget(card)

    def _disconnect_one(self, session_id: str) -> None:
        connection_manager.disconnect_session_sync(session_id)
        self.refresh_sessions()

    def _disconnect_all(self) -> None:
        connection_manager.disconnect_all_sessions_sync()
        self.refresh_sessions()

    def _revoke_device(self, device_id: str) -> None:
        with db_manager.get_session() as db:
            DeviceRepository(db).set_blocked(device_id, True)
            app_state.update_paired_count(len(DeviceRepository(db).list_all()))
        for s in app_state.get_active_sessions():
            if s.get("device_id") == device_id:
                connection_manager.disconnect_session_sync(s["session_id"])
        self.refresh_sessions()
