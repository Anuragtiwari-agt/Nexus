"""Dashboard View presenting system telemetry, server status, and quick controls."""

from PySide6.QtCore import Qt, QTimer
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QGridLayout,
    QLabel,
    QPushButton,
    QFrame,
)

from app.core.application_state import app_state
from app.security.pairing import get_local_lan_ip
from app.ui.widgets import StatCard, StatusPill


class DashboardView(QWidget):
    """Main system status and telemetry dashboard."""

    def __init__(self, server_runner, parent=None):
        super().__init__(parent)
        self.server_runner = server_runner

        self._init_ui()

        # Polling timer for real-time telemetry updates (1Hz)
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.update_telemetry)
        self.timer.start(1000)

    def _init_ui(self):
        main_layout = QVBoxLayout(self)
        main_layout.setContentsMargins(24, 24, 24, 24)
        main_layout.setSpacing(20)

        # Header: Title + Server Status + Controls
        header_layout = QHBoxLayout()

        title_box = QVBoxLayout()
        title = QLabel("System Dashboard")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Live agent telemetry and connection status")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        title_box.addWidget(title)
        title_box.addWidget(subtitle)
        header_layout.addLayout(title_box)

        header_layout.addStretch()

        self.status_pill = StatusPill("SERVER STOPPED", "danger")
        header_layout.addWidget(self.status_pill, alignment=Qt.AlignmentFlag.AlignVCenter)

        self.server_toggle_btn = QPushButton("Start Remote Access")
        self.server_toggle_btn.setProperty("class", "primary-btn")
        self.server_toggle_btn.clicked.connect(self.toggle_server)
        header_layout.addWidget(self.server_toggle_btn, alignment=Qt.AlignmentFlag.AlignVCenter)

        self.emergency_btn = QPushButton("Emergency Cutoff")
        self.emergency_btn.setProperty("class", "danger-btn")
        self.emergency_btn.clicked.connect(self.toggle_emergency)
        header_layout.addWidget(self.emergency_btn, alignment=Qt.AlignmentFlag.AlignVCenter)

        main_layout.addLayout(header_layout)

        # Host Summary Banner Card
        banner_frame = QFrame()
        banner_frame.setStyleSheet(
            "background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 8px; padding: 12px 16px;"
        )
        banner_layout = QHBoxLayout(banner_frame)
        banner_layout.setContentsMargins(12, 8, 12, 8)

        self.host_info_label = QLabel("Host: Detecting...")
        self.host_info_label.setStyleSheet("color: #38BDF8; font-weight: 600; font-size: 13px;")
        banner_layout.addWidget(self.host_info_label)

        banner_layout.addStretch()

        self.fingerprint_label = QLabel("TLS: Generating...")
        self.fingerprint_label.setStyleSheet("color: #94A3B8; font-family: monospace; font-size: 11px;")
        banner_layout.addWidget(self.fingerprint_label)

        main_layout.addWidget(banner_frame)

        # Grid of Stat Cards
        grid = QGridLayout()
        grid.setSpacing(16)

        self.card_cpu = StatCard("CPU Utilization", "0%", "Cores: --")
        self.card_ram = StatCard("Memory (RAM)", "0 GB", "Usage: 0%")
        self.card_disk = StatCard("Primary Storage (C:)", "0 GB", "Usage: 0%")
        self.card_net = StatCard("Network I/O", "0 KB/s", "Tx: 0 | Rx: 0")
        self.card_sessions = StatCard("Active Mobile Sessions", "0", "Limit: 1")
        self.card_paired = StatCard("Authorized Devices", "0", "Approved identities")
        self.card_battery = StatCard("Power / Battery", "AC Power", "Plugged in")
        self.card_uptime = StatCard("System Uptime", "0m", "Continuous host run")

        grid.addWidget(self.card_cpu, 0, 0)
        grid.addWidget(self.card_ram, 0, 1)
        grid.addWidget(self.card_disk, 0, 2)
        grid.addWidget(self.card_net, 0, 3)

        grid.addWidget(self.card_sessions, 1, 0)
        grid.addWidget(self.card_paired, 1, 1)
        grid.addWidget(self.card_battery, 1, 2)
        grid.addWidget(self.card_uptime, 1, 3)

        main_layout.addLayout(grid)
        main_layout.addStretch()

    def toggle_server(self):
        if app_state.server_running:
            self.server_runner.stop()
            self.status_pill.set_status("SERVER STOPPED", "danger")
            self.server_toggle_btn.setText("Start Remote Access")
            self.server_toggle_btn.setProperty("class", "primary-btn")
        else:
            self.server_runner.start()
            self.status_pill.set_status("SERVER ONLINE", "success")
            self.server_toggle_btn.setText("Stop Remote Access")
            self.server_toggle_btn.setProperty("class", "danger-btn")
        self.server_toggle_btn.style().unpolish(self.server_toggle_btn)
        self.server_toggle_btn.style().polish(self.server_toggle_btn)

    def toggle_emergency(self):
        active = not app_state.emergency_cutoff_active
        app_state.set_emergency_cutoff(active)
        if active:
            self.emergency_btn.setText("Cutoff Active (Resume Input)")
            self.emergency_btn.setStyleSheet("background-color: #EF4444; color: #fff;")
        else:
            self.emergency_btn.setText("Emergency Cutoff")
            self.emergency_btn.setStyleSheet("")

    def update_telemetry(self):
        data = app_state.get_telemetry_dict()

        # Update Banner
        lan_ip = get_local_lan_ip()
        host_name = data["computer_name"] or "Localhost"
        os_ver = data["os_version"] or "Windows"
        self.host_info_label.setText(
            f"Host: {host_name} ({lan_ip}:{app_state.server_port})  |  {os_ver}"
        )
        if app_state.tls_fingerprint:
            self.fingerprint_label.setText(f"SHA256: {app_state.tls_fingerprint[:23]}...")

        # Update Stat Cards
        self.card_cpu.set_value(f"{data['cpu_percent']}%", f"Cores: {data['cpu_count']}")
        self.card_ram.set_value(
            f"{data['ram_used_gb']} / {data['ram_total_gb']} GB",
            f"Utilization: {data['ram_percent']}%",
        )
        self.card_disk.set_value(
            f"{data['disk_used_gb']} / {data['disk_total_gb']} GB",
            f"Utilization: {data['disk_percent']}%",
        )
        self.card_net.set_value(
            f"{data['net_sent_kbps'] + data['net_recv_kbps']:.1f} KB/s",
            f"Tx: {data['net_sent_kbps']:.0f} | Rx: {data['net_recv_kbps']:.0f} KB/s",
        )

        self.card_sessions.set_value(str(app_state.active_sessions_count), "Connected clients")
        self.card_paired.set_value(str(app_state.paired_devices_count), "Approved devices")

        if data["battery_percent"] is not None:
            plugged = "Charging" if data["battery_charging"] else "On Battery"
            self.card_battery.set_value(f"{data['battery_percent']}%", plugged)
        else:
            self.card_battery.set_value("Desktop PC", "AC Power Connected")

        mins = data["uptime_seconds"] // 60
        hours = mins // 60
        days = hours // 24
        uptime_str = f"{days}d {hours % 24}h {mins % 60}m"
        self.card_uptime.set_value(uptime_str, "System runtime")

        # Sync Server status pill
        if app_state.server_running:
            self.status_pill.set_status("SERVER ONLINE", "success")
            self.server_toggle_btn.setText("Stop Remote Access")
        else:
            self.status_pill.set_status("SERVER STOPPED", "danger")
            self.server_toggle_btn.setText("Start Remote Access")
