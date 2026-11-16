"""Device Pairing View with live QR code, 6-digit PIN, and approval controls."""

import io
from datetime import datetime, timezone
import qrcode
from PIL import Image

from PySide6.QtCore import Qt, QTimer
from PySide6.QtGui import QPixmap, QImage
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QLabel,
    QPushButton,
    QFrame,
    QMessageBox,
)

from app.core.event_manager import event_manager
from app.security.pairing import pairing_service


class PairingView(QWidget):
    """Generates QR codes, ephemeral PINs, and handles pairing approvals."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.remaining_seconds = 180
        self.current_session_info = None

        self._init_ui()

        # Countdown timer
        self.countdown_timer = QTimer(self)
        self.countdown_timer.timeout.connect(self._on_tick)

        # Subscribe to pairing approval requests from API
        event_manager.subscribe("pairing_approval_requested", self.on_approval_requested)

        # Generate first pairing session
        self.refresh_pairing_session()

    def _init_ui(self):
        main_layout = QVBoxLayout(self)
        main_layout.setContentsMargins(24, 24, 24, 24)
        main_layout.setSpacing(20)

        # Header
        header = QVBoxLayout()
        title = QLabel("Device Pairing")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Scan this QR code or enter the 6-digit PIN on the NEXUS Mobile App")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        header.addWidget(title)
        header.addWidget(subtitle)
        main_layout.addLayout(header)

        # Main Pairing Card Frame
        card_frame = QFrame()
        card_frame.setStyleSheet(
            "background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 12px; padding: 24px;"
        )
        card_layout = QHBoxLayout(card_frame)
        card_layout.setSpacing(32)

        # Left Column: QR Code Display
        qr_box = QVBoxLayout()
        self.qr_label = QLabel()
        self.qr_label.setFixedSize(220, 220)
        self.qr_label.setStyleSheet("background-color: #ffffff; border-radius: 8px; padding: 10px;")
        self.qr_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        qr_box.addWidget(self.qr_label, alignment=Qt.AlignmentFlag.AlignCenter)

        self.refresh_btn = QPushButton("Refresh QR Code")
        self.refresh_btn.setProperty("class", "secondary-btn")
        self.refresh_btn.clicked.connect(self.refresh_pairing_session)
        qr_box.addWidget(self.refresh_btn, alignment=Qt.AlignmentFlag.AlignCenter)
        card_layout.addLayout(qr_box)

        # Right Column: 6-Digit PIN, Expiry, and Details
        info_box = QVBoxLayout()
        info_box.setSpacing(12)

        pin_label_title = QLabel("TEMPORARY PAIRING PIN")
        pin_label_title.setStyleSheet("color: #94A3B8; font-size: 12px; font-weight: 600; letter-spacing: 1px;")
        info_box.addWidget(pin_label_title)

        self.pin_display = QLabel("000000")
        self.pin_display.setStyleSheet(
            "font-size: 42px; font-weight: 800; color: #38BDF8; letter-spacing: 8px; font-family: monospace;"
        )
        info_box.addWidget(self.pin_display)

        self.timer_label = QLabel("Expires in: 180s")
        self.timer_label.setStyleSheet("color: #F59E0B; font-size: 13px; font-weight: 600;")
        info_box.addWidget(self.timer_label)

        details_box = QVBoxLayout()
        self.lan_ip_label = QLabel("LAN IP: Detecting...")
        self.lan_ip_label.setStyleSheet("color: #94A3B8; font-size: 12px;")
        self.fps_label = QLabel("TLS Fingerprint: Detecting...")
        self.fps_label.setStyleSheet("color: #64748B; font-size: 11px; font-family: monospace;")

        details_box.addWidget(self.lan_ip_label)
        details_box.addWidget(self.fps_label)
        info_box.addLayout(details_box)

        info_box.addStretch()
        card_layout.addLayout(info_box)

        main_layout.addWidget(card_frame)

        # Pending Approvals Container Frame
        self.pending_frame = QFrame()
        self.pending_frame.setStyleSheet(
            "background-color: #1A2433; border: 1px solid #F59E0B; border-radius: 8px; padding: 16px;"
        )
        self.pending_layout = QVBoxLayout(self.pending_frame)
        self.pending_title = QLabel("Incoming Pairing Requests Awaiting Authorization")
        self.pending_title.setStyleSheet("color: #F59E0B; font-weight: 700; font-size: 14px;")
        self.pending_layout.addWidget(self.pending_title)
        self.pending_frame.setVisible(False)

        main_layout.addWidget(self.pending_frame)
        main_layout.addStretch()

    def refresh_pairing_session(self):
        session_info = pairing_service.generate_pairing_session()
        self.current_session_info = session_info

        # Update PIN display
        self.pin_display.setText(session_info["pin"])
        self.remaining_seconds = session_info["ttl_seconds"]
        self.timer_label.setText(f"Expires in: {self.remaining_seconds}s")
        self.lan_ip_label.setText(f"Host LAN IP: {session_info['lan_ip']}:{session_info['port']}")
        self.fps_label.setText(f"Fingerprint: {session_info['fingerprint'][:26]}...")

        # Render QR Code
        qr = qrcode.QRCode(
            version=1,
            error_correction=qrcode.constants.ERROR_CORRECT_M,
            box_size=6,
            border=2,
        )
        qr.add_data(session_info["qr_payload"])
        qr.make(fit=True)
        img = qr.make_image(fill_color="black", back_color="white")

        buffer = io.BytesIO()
        img.save(buffer, format="PNG")
        qimage = QImage.fromData(buffer.getvalue())
        pixmap = QPixmap.fromImage(qimage)
        self.qr_label.setPixmap(pixmap.scaled(200, 200, Qt.AspectRatioMode.KeepAspectRatio))

        self.countdown_timer.stop()
        self.countdown_timer.start(1000)

    def _on_tick(self):
        self.remaining_seconds -= 1
        if self.remaining_seconds <= 0:
            self.countdown_timer.stop()
            self.timer_label.setText("Expired. Please click Refresh.")
            self.timer_label.setStyleSheet("color: #EF4444; font-size: 13px; font-weight: 600;")
        else:
            self.timer_label.setText(f"Expires in: {self.remaining_seconds}s")

    def on_approval_requested(self, approval_id: str, client_name: str, client_id: str, client_ip: str):
        """Called when a mobile client scans the QR code and requests authorization."""
        self.pending_frame.setVisible(True)

        item_widget = QWidget()
        row = QHBoxLayout(item_widget)
        info = QLabel(f"Device: <b>{client_name}</b> (IP: {client_ip})<br><small>{client_id[:20]}...</small>")
        info.setStyleSheet("color: #F8FAFC;")
        row.addWidget(info)

        row.addStretch()

        approve_btn = QPushButton("Approve")
        approve_btn.setProperty("class", "primary-btn")
        approve_btn.clicked.connect(lambda: self.approve_device(approval_id, item_widget))
        row.addWidget(approve_btn)

        reject_btn = QPushButton("Reject")
        reject_btn.setProperty("class", "danger-btn")
        reject_btn.clicked.connect(lambda: self.reject_device(approval_id, item_widget))
        row.addWidget(reject_btn)

        self.pending_layout.addWidget(item_widget)

    def approve_device(self, approval_id: str, widget: QWidget):
        pairing_service.approve_pairing_request(approval_id)
        widget.deleteLater()
        if self.pending_layout.count() <= 1:
            self.pending_frame.setVisible(False)
        QMessageBox.information(self, "Device Approved", "Device authorized successfully. You can manage its permissions in Device Management.")

    def reject_device(self, approval_id: str, widget: QWidget):
        pairing_service.reject_pairing_request(approval_id)
        widget.deleteLater()
        if self.pending_layout.count() <= 1:
            self.pending_frame.setVisible(False)
