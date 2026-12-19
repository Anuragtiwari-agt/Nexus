"""Network & Discovery Management View."""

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

from app.config import settings
from app.core.application_state import app_state
from app.networking.lan_discovery import lan_discovery
from app.security.pairing import get_all_local_ips, get_local_lan_ip
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassMetricCard, GlassStatusIndicator


class NetworkView(QWidget):
    """Monitors active network interfaces, LAN vs Internet state, mDNS, and WSS transport."""

    open_settings_requested = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_network)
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

        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)
        left = QVBoxLayout()
        title = QLabel("Network & Transport Diagnostics")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Distinguishes local Wi-Fi LAN reachability from external internet relay status")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, 1)

        self.lan_pill = GlassStatusIndicator("LAN --", "info")
        self.inet_pill = GlassStatusIndicator("INTERNET --", "muted")
        cfg_btn = GlassButton("Configure Port", variant="secondary")
        cfg_btn.clicked.connect(self.open_settings_requested.emit)
        hl.addWidget(self.lan_pill)
        hl.addWidget(self.inet_pill)
        hl.addWidget(cfg_btn)
        layout.addWidget(hdr)

        grid = QGridLayout()
        grid.setSpacing(14)
        self.card_adapter = GlassMetricCard("ACTIVE ADAPTER", "Detecting...", "Local network interface", p.primary_accent)
        self.card_wss = GlassMetricCard("WEBSOCKET GATEWAY", f"Port {settings.port}", "TLS 1.3 / 1.2 WSS", p.success)
        self.card_mdns = GlassMetricCard("mDNS DISCOVERY", "Checking...", "_nexus-remote._tcp.local.", p.secondary_accent)
        self.card_throughput = GlassMetricCard("THROUGHPUT", "0 KB/s", "Tx: 0 | Rx: 0", p.primary_accent, show_chart=True)

        grid.addWidget(self.card_adapter, 0, 0)
        grid.addWidget(self.card_wss, 0, 1)
        grid.addWidget(self.card_mdns, 1, 0)
        grid.addWidget(self.card_throughput, 1, 1)
        layout.addLayout(grid)

        # Bound IP Addresses Card
        ips_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        il = QVBoxLayout(ips_card)
        il.setContentsMargins(18, 16, 18, 16)
        il.setSpacing(6)
        i_title = QLabel("DETECTED LOCAL INTERFACE ADDRESSES")
        i_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_secondary}; background: transparent;")
        self.ips_label = QLabel("Scanning adapters...")
        self.ips_label.setWordWrap(True)
        self.ips_label.setTextInteractionFlags(Qt.TextInteractionFlag.TextSelectableByMouse)
        self.ips_label.setStyleSheet(f"font-family: 'Cascadia Mono', Consolas, monospace; font-size: 13px; color: {p.text_primary}; background: transparent;")
        self.webrtc_note = QLabel("Remote Internet Relay & WebRTC TURN Transport: Phase B (Local LAN Direct HTTPS/WSS is active).")
        self.webrtc_note.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        il.addWidget(i_title)
        il.addWidget(self.ips_label)
        il.addWidget(self.webrtc_note)
        layout.addWidget(ips_card)
        layout.addStretch()

        scroll.setWidget(root)
        outer.addWidget(scroll)
        self.refresh_network()

    def refresh_network(self) -> None:
        data = app_state.get_telemetry_dict()
        lan_ip = data.get("lan_ip") or get_local_lan_ip()
        all_ips = get_all_local_ips()
        adapter = data.get("net_adapter") or "Active Adapter"

        self.lan_pill.set_status(f"LAN {lan_ip}", "info" if not lan_ip.startswith("127.") else "warning")
        inet = data.get("internet_connected")
        if inet is True:
            self.inet_pill.set_status("INTERNET ONLINE", "success")
        elif inet is False:
            self.inet_pill.set_status("LAN ISOLATED", "warning")
        else:
            self.inet_pill.set_status("PROBING...", "muted")

        self.card_adapter.set_value(adapter[:22], f"Primary IP: {lan_ip}")
        self.card_wss.set_value(
            "LISTENING" if app_state.server_running else "STOPPED",
            f"wss://{lan_ip}:{app_state.server_port}/ws/v1/control ({app_state.active_sessions_count} active)",
        )
        self.card_mdns.set_value(
            "BROADCASTING" if lan_discovery.is_advertising else "IDLE",
            "_nexus-remote._tcp.local.",
        )

        total = data["net_sent_kbps"] + data["net_recv_kbps"]
        self.card_throughput.set_value(
            f"{total:.1f} KB/s",
            f"↑ {data['net_sent_kbps']:.1f} KB/s  |  ↓ {data['net_recv_kbps']:.1f} KB/s",
            chart_point=total,
        )
        self.ips_label.setText("\n".join(f"• https://{ip}:{app_state.server_port}" for ip in all_ips))
