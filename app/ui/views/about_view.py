"""About View providing version info and architectural credentials."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QLabel,
    QFrame,
)

from app.config import settings


class AboutView(QWidget):
    """About NEXUS Remote agent."""

    def __init__(self, parent=None):
        super().__init__(parent)
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        title = QLabel(f"{settings.app_name} Desktop Agent")
        title.setStyleSheet("font-size: 24px; font-weight: 800; color: #38BDF8;")
        version = QLabel(f"Desktop Version {settings.version} (Protocol v{settings.protocol_version})")
        version.setStyleSheet("color: #94A3B8; font-size: 14px; font-weight: 500;")
        layout.addWidget(title)
        layout.addWidget(version)

        card = QFrame()
        card.setStyleSheet("background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 10px; padding: 20px;")
        card_layout = QVBoxLayout(card)
        card_layout.setSpacing(12)

        desc = QLabel(
            "NEXUS Remote is a Windows desktop host agent designed to grant authorized mobile devices "
            "(specifically the upcoming NEXUS Remote Android application) authenticated remote management, "
            "hardware telemetry, and granular input control over Windows PCs.\n\n"
            "Key Architectural Capabilities:\n"
            "• Local Wi-Fi & mDNS ZeroConf Service Discovery\n"
            "• TLS 1.3 / 1.2 End-to-End WebSocket & REST Encryption\n"
            "• Ephemeral 6-digit PIN & QR Code Device Pairing\n"
            "• Windows Native SendInput Mouse & Keyboard Synthesis\n"
            "• Whitelist-Enforced Sandboxed File Browser (Canonical Path Protection)\n"
            "• 2-Step Challenge Handshake for Destructive Power Actions\n"
            "• Top-Level Window Control & Approved Application Launcher\n"
            "• Immutable SQLite Audit Log with DPAPI Secret Encryption"
        )
        desc.setStyleSheet("color: #F8FAFC; line-height: 1.6; font-size: 13px;")
        desc.setWordWrap(True)
        card_layout.addWidget(desc)

        layout.addWidget(card)
        layout.addStretch()
