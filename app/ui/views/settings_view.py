"""Application Settings Configuration View."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QLabel,
    QPushButton,
    QLineEdit,
    QCheckBox,
    QSpinBox,
    QFrame,
    QMessageBox,
)

from app.config import settings


class SettingsView(QWidget):
    """Configuration panel for port, TLS, rate limits, and timeouts."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(20)

        title = QLabel("Agent Settings")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Network listener parameters, security policies, and rate limits")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        layout.addWidget(title)
        layout.addWidget(subtitle)

        card = QFrame()
        card.setStyleSheet(
            "background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 10px; padding: 24px;"
        )
        card_layout = QVBoxLayout(card)
        card_layout.setSpacing(16)

        # Port Setting
        port_row = QHBoxLayout()
        port_label = QLabel("Communication Server Port (HTTPS/WSS):")
        port_label.setStyleSheet("color: #F8FAFC; font-weight: 600;")
        self.port_input = QSpinBox()
        self.port_input.setRange(1024, 65535)
        self.port_input.setValue(settings.port)
        self.port_input.setStyleSheet("background-color: #1B2735; color: #F8FAFC; padding: 6px; border: 1px solid #2A3B4E; border-radius: 6px;")
        port_row.addWidget(port_label)
        port_row.addStretch()
        port_row.addWidget(self.port_input)
        card_layout.addLayout(port_row)

        # TLS Setting
        tls_row = QHBoxLayout()
        tls_label = QLabel("Enforce Local TLS Encryption (HTTPS & WSS):")
        tls_label.setStyleSheet("color: #F8FAFC; font-weight: 600;")
        self.tls_cb = QCheckBox()
        self.tls_cb.setChecked(settings.enable_tls)
        tls_row.addWidget(tls_label)
        tls_row.addStretch()
        tls_row.addWidget(self.tls_cb)
        card_layout.addLayout(tls_row)

        # Pairing Timeout
        ttl_row = QHBoxLayout()
        ttl_label = QLabel("Pairing QR Code & PIN Expiry (Seconds):")
        ttl_label.setStyleSheet("color: #F8FAFC; font-weight: 600;")
        self.ttl_input = QSpinBox()
        self.ttl_input.setRange(30, 600)
        self.ttl_input.setValue(settings.pairing_timeout_seconds)
        self.ttl_input.setStyleSheet("background-color: #1B2735; color: #F8FAFC; padding: 6px; border: 1px solid #2A3B4E; border-radius: 6px;")
        ttl_row.addWidget(ttl_label)
        ttl_row.addStretch()
        ttl_row.addWidget(self.ttl_input)
        card_layout.addLayout(ttl_row)

        # Rate Limit
        rate_row = QHBoxLayout()
        rate_label = QLabel("Input Command Rate Limit (Events / Second):")
        rate_label.setStyleSheet("color: #F8FAFC; font-weight: 600;")
        self.rate_input = QSpinBox()
        self.rate_input.setRange(10, 500)
        self.rate_input.setValue(settings.input_rate_limit_per_second)
        self.rate_input.setStyleSheet("background-color: #1B2735; color: #F8FAFC; padding: 6px; border: 1px solid #2A3B4E; border-radius: 6px;")
        rate_row.addWidget(rate_label)
        rate_row.addStretch()
        rate_row.addWidget(self.rate_input)
        card_layout.addLayout(rate_row)

        # Concurrency Limit
        conc_row = QHBoxLayout()
        conc_label = QLabel("Maximum Concurrent Mobile Sessions:")
        conc_label.setStyleSheet("color: #F8FAFC; font-weight: 600;")
        self.conc_input = QSpinBox()
        self.conc_input.setRange(1, 10)
        self.conc_input.setValue(settings.max_concurrent_sessions)
        self.conc_input.setStyleSheet("background-color: #1B2735; color: #F8FAFC; padding: 6px; border: 1px solid #2A3B4E; border-radius: 6px;")
        conc_row.addWidget(conc_label)
        conc_row.addStretch()
        conc_row.addWidget(self.conc_input)
        card_layout.addLayout(conc_row)

        layout.addWidget(card)

        save_btn = QPushButton("Save Settings")
        save_btn.setProperty("class", "primary-btn")
        save_btn.clicked.connect(self.save_settings)
        layout.addWidget(save_btn, alignment=Qt.AlignmentFlag.AlignRight)

        layout.addStretch()

    def save_settings(self):
        settings.port = self.port_input.value()
        settings.enable_tls = self.tls_cb.isChecked()
        settings.pairing_timeout_seconds = self.ttl_input.value()
        settings.input_rate_limit_per_second = self.rate_input.value()
        settings.max_concurrent_sessions = self.conc_input.value()
        QMessageBox.information(
            self,
            "Settings Saved",
            "Configuration updated successfully. Server changes will take effect on the next restart.",
        )
