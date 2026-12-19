"""Device Pairing View with Liquid Glass QR Card, 6-Digit PIN, and Approval Queue."""

import io
import socket

from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtGui import QPixmap
from PySide6.QtWidgets import (
    QApplication,
    QFrame,
    QHBoxLayout,
    QLabel,
    QScrollArea,
    QVBoxLayout,
    QWidget,
)
import qrcode

from app.core.event_manager import event_manager
from app.security.pairing import get_all_local_ips, pairing_service
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassStatusIndicator


class PairingView(QWidget):
    """Generates dynamic QR payloads and 6-digit PINs, plus real-time pairing approval queue."""

    approval_requested_signal = Signal(str, str, str, str)
    pairing_attention_needed = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._current_session = None
        self._remaining_seconds = 0
        self._qr_payload = ""

        self._init_ui()
        self.refresh_pairing_session()

        self.countdown_timer = QTimer(self)
        self.countdown_timer.timeout.connect(self._on_tick)
        self.countdown_timer.start(1000)

        self.approval_requested_signal.connect(self._add_approval_item_main_thread)
        event_manager.subscribe(
            "pairing_approval_requested",
            lambda payload: self.approval_requested_signal.emit(
                payload["approval_id"],
                payload["client_name"],
                payload["client_id"],
                payload["client_ip"],
            ),
        )

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        scroll.setFrameShape(QFrame.Shape.NoFrame)

        root = QWidget()
        layout = QVBoxLayout(root)
        layout.setContentsMargins(6, 6, 10, 16)
        layout.setSpacing(14)

        p = glass_theme.palette

        # Header Card
        hdr_card = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hdr = QHBoxLayout(hdr_card)
        hdr.setContentsMargins(18, 14, 18, 14)

        txt = QVBoxLayout()
        title = QLabel("Device Pairing & Zero-Trust Approval")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel(
            "Scan the dynamic QR code or enter the temporary 6-digit PIN from your Android device. "
            "Every new device requires your explicit approval."
        )
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        txt.addWidget(title)
        txt.addWidget(sub)
        hdr.addLayout(txt, stretch=1)

        self.ttl_pill = GlassStatusIndicator("EXPIRING IN 180s", "success")
        hdr.addWidget(self.ttl_pill)
        layout.addWidget(hdr_card)

        # Main Two-Column Pairing Split
        body = QHBoxLayout()
        body.setSpacing(14)

        # Left: Liquid Glass QR Code Container
        qr_card = GlassCard(level=GlassLevel.STANDARD, radius=20, accent_color=p.primary_accent)
        qr_card.setMinimumWidth(330)
        ql = QVBoxLayout(qr_card)
        ql.setContentsMargins(20, 20, 20, 20)
        ql.setSpacing(12)
        ql.setAlignment(Qt.AlignmentFlag.AlignCenter)

        ql_title = QLabel("DYNAMIC PAIRING QR CODE")
        ql_title.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.primary_accent}; background: transparent;"
        )
        ql_title.setAlignment(Qt.AlignmentFlag.AlignCenter)
        ql.addWidget(ql_title)

        self.qr_label = QLabel()
        self.qr_label.setFixedSize(230, 230)
        self.qr_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.qr_label.setStyleSheet(
            "background-color: #FFFFFF; border-radius: 16px; padding: 10px; border: 2px solid rgba(67, 200, 255, 0.45);"
        )
        ql.addWidget(self.qr_label, alignment=Qt.AlignmentFlag.AlignCenter)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(8)
        self.btn_refresh = GlassButton("Generate New Code", variant="primary")
        self.btn_refresh.clicked.connect(self.refresh_pairing_session)
        self.btn_copy = GlassButton("Copy QR JSON", variant="secondary")
        self.btn_copy.clicked.connect(self._copy_pairing_payload)
        btn_row.addWidget(self.btn_refresh)
        btn_row.addWidget(self.btn_copy)
        ql.addLayout(btn_row)
        body.addWidget(qr_card)

        # Right: PIN + Network Fingerprint + Pending Queue
        right = QVBoxLayout()
        right.setSpacing(14)

        pin_card = GlassCard(level=GlassLevel.STANDARD, radius=20, accent_color=p.secondary_accent)
        pl = QVBoxLayout(pin_card)
        pl.setContentsMargins(20, 18, 20, 18)
        pl.setSpacing(10)

        pin_hdr = QHBoxLayout()
        pin_lbl = QLabel("TEMPORARY PAIRING PIN")
        pin_lbl.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.secondary_accent}; background: transparent;"
        )
        pin_hdr.addWidget(pin_lbl)
        pin_hdr.addStretch()
        self.ttl_label = QLabel("Expires in 180s")
        self.ttl_label.setStyleSheet(f"font-size: 12px; font-weight: 600; color: {p.text_secondary}; background: transparent;")
        pin_hdr.addWidget(self.ttl_label)
        pl.addLayout(pin_hdr)

        self.pin_display = QLabel("000000")
        self.pin_display.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.pin_display.setStyleSheet(
            f"font-size: 38px; font-weight: 800; letter-spacing: 12px; color: {p.primary_accent}; "
            f"background: rgba(67, 200, 255, 0.08); border: 1px solid rgba(67, 200, 255, 0.25); "
            f"border-radius: 14px; padding: 14px;"
        )
        pl.addWidget(self.pin_display)

        self.host_label = QLabel("Endpoint: --")
        self.host_label.setWordWrap(True)
        self.host_label.setStyleSheet(f"font-size: 12px; color: {p.text_primary}; font-weight: 600; background: transparent;")
        pl.addWidget(self.host_label)

        self.alt_ips_label = QLabel("Local interfaces: --")
        self.alt_ips_label.setWordWrap(True)
        self.alt_ips_label.setStyleSheet(f"font-size: 11px; color: {p.text_secondary}; background: transparent;")
        pl.addWidget(self.alt_ips_label)

        self.fp_label = QLabel("TLS SHA-256: --")
        self.fp_label.setWordWrap(True)
        self.fp_label.setStyleSheet(
            f"font-size: 11px; font-family: Consolas; color: {p.text_muted}; background: transparent;"
        )
        pl.addWidget(self.fp_label)
        right.addWidget(pin_card)

        # Pending Approvals Queue Card
        queue_card = GlassCard(level=GlassLevel.STANDARD, radius=20)
        qvl = QVBoxLayout(queue_card)
        qvl.setContentsMargins(18, 16, 18, 16)
        qvl.setSpacing(10)

        q_title = QLabel("PENDING APPROVAL REQUESTS")
        q_title.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        qvl.addWidget(q_title)

        self.approval_container = QWidget()
        self.approval_layout = QVBoxLayout(self.approval_container)
        self.approval_layout.setContentsMargins(0, 0, 0, 0)
        self.approval_layout.setSpacing(8)

        self.no_approval_label = QLabel("No pending pairing requests. Waiting for an Android scan...")
        self.no_approval_label.setStyleSheet(f"font-size: 12px; color: {p.text_muted}; background: transparent;")
        self.approval_layout.addWidget(self.no_approval_label)
        qvl.addWidget(self.approval_container)
        right.addWidget(queue_card, stretch=1)

        body.addLayout(right, stretch=1)
        layout.addLayout(body)
        layout.addStretch()

        scroll.setWidget(root)
        outer.addWidget(scroll)

    def refresh_pairing_session(self):
        session = pairing_service.generate_pairing_session()
        self._current_session = session
        self._remaining_seconds = session["ttl_seconds"]
        self._qr_payload = session["qr_payload"]

        self.pin_display.setText(session["pin"])
        self.host_label.setText(
            f"Primary Endpoint: {session['lan_ip']}:{session['port']}  ({socket.gethostname()})"
        )
        all_ips = get_all_local_ips()
        self.alt_ips_label.setText(
            f"Available local IPs: {', '.join(all_ips) if all_ips else session['lan_ip']}"
        )
        self.fp_label.setText(f"TLS SHA-256: {session['fingerprint']}")

        self.ttl_label.setText(f"Expires in {self._remaining_seconds}s")
        self.ttl_pill.set_status(f"PIN ACTIVE ({self._remaining_seconds}s)", "success")

        qr = qrcode.QRCode(box_size=8, border=2)
        qr.add_data(session["qr_payload"])
        qr.make(fit=True)
        img = qr.make_image(fill_color="#080C18", back_color="white")
        buffer = io.BytesIO()
        img.save(buffer, format="PNG")
        pixmap = QPixmap()
        pixmap.loadFromData(buffer.getvalue())
        self.qr_label.setPixmap(pixmap.scaled(210, 210, Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation))

    def _on_tick(self):
        if self._remaining_seconds > 0:
            self._remaining_seconds -= 1
            self.ttl_label.setText(f"Expires in {self._remaining_seconds}s")
            if self._remaining_seconds <= 30:
                self.ttl_pill.set_status(f"EXPIRING ({self._remaining_seconds}s)", "warning")
            else:
                self.ttl_pill.set_status(f"PIN ACTIVE ({self._remaining_seconds}s)", "success")
        else:
            self.refresh_pairing_session()

    def _copy_pairing_payload(self):
        clipboard = QApplication.clipboard()
        if clipboard and self._qr_payload:
            clipboard.setText(self._qr_payload)
            self.btn_copy.setText("Copied!")
            QTimer.singleShot(1500, lambda: self.btn_copy.setText("Copy QR JSON"))

    def on_approval_requested(self, approval_id: str, client_name: str, client_id: str, client_ip: str):
        self.approval_requested_signal.emit(approval_id, client_name, client_id, client_ip)

    def _add_approval_item_main_thread(self, approval_id: str, client_name: str, client_id: str, client_ip: str):
        self.no_approval_label.hide()
        p = glass_theme.palette

        item_card = GlassCard(level=GlassLevel.ELEVATED, radius=14, accent_color=p.warning)
        row = QHBoxLayout(item_card)
        row.setContentsMargins(14, 12, 14, 12)
        row.setSpacing(10)

        info = QVBoxLayout()
        name_lbl = QLabel(f"Incoming Device: {client_name}")
        name_lbl.setStyleSheet(f"font-size: 13px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        meta_lbl = QLabel(f"IP: {client_ip}  •  ID: {client_id[:14]}...")
        meta_lbl.setStyleSheet(f"font-size: 11px; color: {p.text_secondary}; background: transparent;")
        info.addWidget(name_lbl)
        info.addWidget(meta_lbl)
        row.addLayout(info, stretch=1)

        approve_btn = GlassButton("Approve", variant="success")
        approve_btn.clicked.connect(lambda: self.approve_device(approval_id, item_card))
        reject_btn = GlassButton("Reject", variant="danger")
        reject_btn.clicked.connect(lambda: self.reject_device(approval_id, item_card))

        row.addWidget(approve_btn)
        row.addWidget(reject_btn)
        self.approval_layout.addWidget(item_card)
        self.pairing_attention_needed.emit()

    def approve_device(self, approval_id: str, widget: QWidget):
        pairing_service.approve_pairing_request(approval_id)
        widget.setParent(None)
        widget.deleteLater()
        if self.approval_layout.count() <= 1:
            self.no_approval_label.show()

    def reject_device(self, approval_id: str, widget: QWidget):
        pairing_service.reject_pairing_request(approval_id)
        widget.setParent(None)
        widget.deleteLater()
        if self.approval_layout.count() <= 1:
            self.no_approval_label.show()
