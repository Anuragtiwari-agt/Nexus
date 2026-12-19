"""About NEXUS Remote Desktop Agent View."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import QFrame, QHBoxLayout, QLabel, QScrollArea, QVBoxLayout, QWidget

from app.config import settings
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassCard, GlassStatusIndicator


class AboutView(QWidget):
    """Displays version metadata, Liquid Glass design language, and zero-trust security guarantees."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)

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

        hero = GlassCard(level=GlassLevel.ELEVATED, radius=20, accent_color=p.primary_accent)
        hl = QVBoxLayout(hero)
        hl.setContentsMargins(24, 22, 24, 22)
        hl.setSpacing(10)

        top_row = QHBoxLayout()
        title = QLabel(f"NEXUS Remote Desktop Agent")
        title.setStyleSheet(f"font-size: 24px; font-weight: 800; color: {p.text_primary}; background: transparent;")
        top_row.addWidget(title)
        top_row.addStretch()
        top_row.addWidget(GlassStatusIndicator(f"v{settings.version} LIQUID GLASS", "info"))
        hl.addLayout(top_row)

        sub = QLabel(
            f"Protocol v{settings.protocol_version}  •  High-Trust LAN PC Control Agent  •  "
            "PySide6 Liquid Glass Edition"
        )
        sub.setStyleSheet(f"font-size: 13px; color: {p.primary_accent}; font-weight: 600; background: transparent;")
        hl.addWidget(sub)

        desc = QLabel(
            "NEXUS Remote transforms your Android device into a cryptographically paired, zero-trust hardware "
            "controller, screen viewer, media deck, and sandboxed file manager for Windows 10 and Windows 11."
        )
        desc.setWordWrap(True)
        desc.setStyleSheet(f"font-size: 13px; color: {p.text_secondary}; background: transparent;")
        hl.addWidget(desc)
        layout.addWidget(hero)

        sec_card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=p.success)
        sl = QVBoxLayout(sec_card)
        sl.setContentsMargins(22, 18, 22, 18)
        sl.setSpacing(8)
        sh = QLabel("SECURITY & PRIVACY ARCHITECTURE")
        sh.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.success}; background: transparent;"
        )
        sl.addWidget(sh)

        bullets = QLabel(
            "• Explicit Windows-side approval is mandatory before pairing any mobile device.\n"
            "• TLS 1.2+ transport with SHA-256 certificate fingerprint pinning on QR enrollment.\n"
            "• Windows DPAPI encrypted local secrets, Argon2id session keys, and instant Emergency Cutoff.\n"
            "• Strict sandboxed directory whitelisting — mobile clients cannot browse outside approved folders.\n"
            "• Full persistent security and command audit logging in SQLite."
        )
        bullets.setWordWrap(True)
        bullets.setStyleSheet(f"font-size: 13px; line-height: 1.5; color: {p.text_primary}; background: transparent;")
        sl.addWidget(bullets)
        layout.addWidget(sec_card)

        layout.addStretch()
        scroll.setWidget(root)
        outer.addWidget(scroll)
