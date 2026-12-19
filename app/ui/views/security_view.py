"""Security Center View for TLS, device trust, auth failures, and session revocation."""

from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtWidgets import (
    QFrame,
    QGridLayout,
    QHBoxLayout,
    QLabel,
    QScrollArea,
    QVBoxLayout,
    QWidget,
)

from app.api.websocket import connection_manager
from app.config import settings
from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.repositories.audit_repo import AuditRepository
from app.database.repositories.device_repo import DeviceRepository
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassMetricCard, GlassStatusIndicator


class SecurityView(QWidget):
    """Dedicated Security Dashboard surfacing TLS state, auth events, and revocation actions."""

    open_devices_requested = Signal()
    open_logs_requested = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_security)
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

        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.success)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)
        left = QVBoxLayout()
        title = QLabel("Zero-Trust Security Center")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("TLS certificate pinning, active sessions, auth failures, and instant device revocation")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, 1)

        self.tls_pill = GlassStatusIndicator("TLS 1.3 ENFORCED" if settings.enable_tls else "TLS DISABLED", "success" if settings.enable_tls else "danger")
        terminate_btn = GlassButton("Terminate All Sessions", variant="danger")
        terminate_btn.clicked.connect(self._terminate_all)
        hl.addWidget(self.tls_pill)
        hl.addWidget(terminate_btn)
        layout.addWidget(hdr)

        grid = QGridLayout()
        grid.setSpacing(14)
        self.card_tls = GlassMetricCard("TLS CERTIFICATE", "X.509 Pinned", "Private key kept local & unexposed", p.success)
        self.card_devices = GlassMetricCard("PAIRED IDENTITIES", "0", "Authorized controllers", p.primary_accent)
        self.card_sessions = GlassMetricCard("ACTIVE SESSIONS", "0", f"Concurrency cap: {settings.max_concurrent_sessions}", p.secondary_accent)
        self.card_failures = GlassMetricCard("AUTH FAILURES (RECENT)", "0", "Failed PIN / token events", p.warning)

        grid.addWidget(self.card_tls, 0, 0)
        grid.addWidget(self.card_devices, 0, 1)
        grid.addWidget(self.card_sessions, 1, 0)
        grid.addWidget(self.card_failures, 1, 1)
        layout.addLayout(grid)

        # Quick Security Controls
        actions_row = QHBoxLayout()
        actions_row.setSpacing(10)
        btn_devices = GlassButton("Manage & Revoke Devices", variant="primary")
        btn_devices.clicked.connect(self.open_devices_requested.emit)
        btn_logs = GlassButton("Inspect Full Security Logs", variant="secondary")
        btn_logs.clicked.connect(self.open_logs_requested.emit)
        actions_row.addWidget(btn_devices)
        actions_row.addWidget(btn_logs)
        actions_row.addStretch()
        layout.addLayout(actions_row)

        # Recent Security Events Card
        ev_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        ev_lay = QVBoxLayout(ev_card)
        ev_lay.setContentsMargins(18, 16, 18, 16)
        ev_lay.setSpacing(8)
        ev_title = QLabel("RECENT AUTHENTICATION & SECURITY EVENTS")
        ev_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_secondary}; background: transparent;")
        ev_lay.addWidget(ev_title)

        self.events_box = QVBoxLayout()
        self.events_box.setSpacing(6)
        ev_lay.addLayout(self.events_box)
        layout.addWidget(ev_card)
        layout.addStretch()

        scroll.setWidget(root)
        outer.addWidget(scroll)
        self.refresh_security()

    def _terminate_all(self) -> None:
        connection_manager.disconnect_all_sessions_sync()
        self.refresh_security()

    def refresh_security(self) -> None:
        p = glass_theme.palette
        self.tls_pill.set_status("TLS 1.3 ENFORCED" if settings.enable_tls else "TLS DISABLED", "success" if settings.enable_tls else "danger")

        fps = app_state.tls_fingerprint or "Unavailable"
        self.card_tls.set_value("TLS Active" if settings.enable_tls else "Plaintext", f"SHA-256: {fps[:30]}...")

        with db_manager.get_session() as db:
            devs = DeviceRepository(db).list_all()
            app_state.update_paired_count(len(devs))
            audit = AuditRepository(db)
            sec_events = audit.list_recent(limit=25, category="SECURITY")
            auth_events = audit.list_recent(limit=25, category="AUTH")

            combined = sorted(sec_events + auth_events, key=lambda e: e.timestamp, reverse=True)[:10]
            failures = sum(1 for e in combined if e.status in ("DENIED", "FAILED"))
            rows = [
                (e.timestamp.strftime("%Y-%m-%d %H:%M:%S"), e.category, e.action, e.status, e.client_ip)
                for e in combined
            ]

        self.card_devices.set_value(str(app_state.paired_devices_count), "DPAPI encrypted device secrets")
        self.card_sessions.set_value(str(app_state.active_sessions_count), f"Pairing TTL: {settings.pairing_timeout_seconds}s")
        self.card_failures.set_value(str(failures), "Recent denied / failed attempts")

        while self.events_box.count():
            w = self.events_box.takeAt(0).widget()
            if w is not None:
                w.deleteLater()

        if not rows:
            empty = QLabel("No security or authentication events recorded yet.")
            empty.setStyleSheet(f"color: {p.text_muted}; font-size: 12px; background: transparent;")
            self.events_box.addWidget(empty)
        else:
            for ts, cat, act, st, ip in rows:
                lbl = QLabel(f"{ts}  •  [{cat}] {act}  •  {st}  •  {ip}")
                c = p.success if st == "SUCCESS" else (p.error if st in ("DENIED", "FAILED") else p.warning)
                lbl.setStyleSheet(f"color: {c}; font-size: 12px; background: transparent;")
                self.events_box.addWidget(lbl)
