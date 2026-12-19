"""Redesigned Liquid Glass System Dashboard View."""

from datetime import datetime, timezone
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
from app.database.database import db_manager
from app.database.repositories.audit_repo import AuditRepository
from app.database.repositories.device_repo import DeviceRepository
from app.api.websocket import connection_manager
from app.security.pairing import get_local_lan_ip
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import (
    GlassButton,
    GlassCard,
    GlassMetricCard,
    GlassSessionCard,
    GlassStatusIndicator,
    StatCard,
    StatusPill,
)


class DashboardView(QWidget):
    """Liquid Glass main system status, telemetry, session, and quick-action center."""

    navigate_requested = Signal(int)

    def __init__(self, server_runner, parent=None):
        super().__init__(parent)
        self.server_runner = server_runner
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)

        self._init_ui()

        self.timer = QTimer(self)
        self.timer.timeout.connect(self.update_telemetry)
        self.timer.start(1000)
        self.update_telemetry()

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)

        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        scroll.setFrameShape(QFrame.Shape.NoFrame)

        container = QWidget()
        main_layout = QVBoxLayout(container)
        main_layout.setContentsMargins(6, 6, 10, 16)
        main_layout.setSpacing(16)

        p = glass_theme.palette

        # A. Welcome Header Card
        welcome_card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=p.primary_accent)
        w_layout = QHBoxLayout(welcome_card)
        w_layout.setContentsMargins(18, 14, 18, 14)
        w_layout.setSpacing(12)

        w_text = QVBoxLayout()
        w_text.setSpacing(2)
        self.welcome_title = QLabel("Welcome to NEXUS Remote")
        self.welcome_title.setStyleSheet(f"font-size: 20px; font-weight: 800; color: {p.text_primary}; background: transparent;")
        self.welcome_sub = QLabel("Detecting workstation environment...")
        self.welcome_sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        w_text.addWidget(self.welcome_title)
        w_text.addWidget(self.welcome_sub)
        w_layout.addLayout(w_text, 1)

        self.lan_pill = GlassStatusIndicator("LAN CHECK", "info")
        self.inet_pill = GlassStatusIndicator("INTERNET --", "muted")
        self.sec_pill = GlassStatusIndicator("TLS 1.3 PINNED", "success")
        self.refresh_btn = GlassButton("↻ Refresh", variant="secondary")
        self.refresh_btn.clicked.connect(self.update_telemetry)

        w_layout.addWidget(self.lan_pill)
        w_layout.addWidget(self.inet_pill)
        w_layout.addWidget(self.sec_pill)
        w_layout.addWidget(self.refresh_btn)
        main_layout.addWidget(welcome_card)

        # B. Prominent Main System Status Card
        hero = GlassCard(level=GlassLevel.ELEVATED, radius=20, accent_color=p.primary_accent)
        hero_layout = QHBoxLayout(hero)
        hero_layout.setContentsMargins(20, 18, 20, 18)
        hero_layout.setSpacing(18)

        # Refined PC Illustration Badge
        pc_badge = QLabel("💻")
        pc_badge.setFixedSize(64, 64)
        pc_badge.setAlignment(Qt.AlignmentFlag.AlignCenter)
        pc_badge.setStyleSheet(
            f"background: rgba(67, 200, 255, 0.18); border: 1px solid rgba(67, 200, 255, 0.45); "
            f"border-radius: 18px; font-size: 28px;"
        )
        hero_layout.addWidget(pc_badge)

        hero_info = QVBoxLayout()
        hero_info.setSpacing(4)
        hero_top = QHBoxLayout()
        self.host_info_label = QLabel("Host: Detecting...")
        self.host_info_label.setStyleSheet(f"font-size: 16px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        self.status_pill = StatusPill("SERVER STOPPED", "danger")
        hero_top.addWidget(self.host_info_label)
        hero_top.addSpacing(10)
        hero_top.addWidget(self.status_pill)
        hero_top.addStretch()
        hero_info.addLayout(hero_top)

        self.host_meta_label = QLabel("Windows Edition • Agent v2.0.2 • LAN Accessibility Ready")
        self.host_meta_label.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        self.fingerprint_label = QLabel("TLS SHA-256: Generating...")
        self.fingerprint_label.setStyleSheet(f"font-size: 11px; font-family: 'Cascadia Mono', Consolas, monospace; color: {p.text_muted}; background: transparent;")
        hero_info.addWidget(self.host_meta_label)
        hero_info.addWidget(self.fingerprint_label)
        hero_layout.addLayout(hero_info, 1)

        # Agent Actions
        actions_col = QVBoxLayout()
        actions_col.setSpacing(8)
        row1 = QHBoxLayout()
        row1.setSpacing(8)

        self.server_toggle_btn = GlassButton("Start Remote Access", variant="primary")
        self.server_toggle_btn.clicked.connect(self.toggle_server)
        self.restart_btn = GlassButton("Restart Agent", variant="secondary")
        self.restart_btn.clicked.connect(self.restart_server)
        row1.addWidget(self.server_toggle_btn)
        row1.addWidget(self.restart_btn)
        actions_col.addLayout(row1)

        row2 = QHBoxLayout()
        row2.setSpacing(8)
        self.emergency_btn = GlassButton("Emergency Cutoff", variant="danger")
        self.emergency_btn.clicked.connect(self.toggle_emergency)
        conn_settings_btn = GlassButton("Network Settings", variant="ghost")
        conn_settings_btn.clicked.connect(lambda: self.navigate_requested.emit(6))
        row2.addWidget(self.emergency_btn)
        row2.addWidget(conn_settings_btn)
        actions_col.addLayout(row2)

        hero_layout.addLayout(actions_col)
        main_layout.addWidget(hero)

        # C. Hardware Telemetry (6 Metric Cards with live sparklines)
        tel_hdr = QLabel("LIVE HARDWARE TELEMETRY")
        tel_hdr.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;")
        main_layout.addWidget(tel_hdr)

        grid = QGridLayout()
        grid.setSpacing(14)

        self.card_cpu = GlassMetricCard("CPU UTILIZATION", "0%", "Detecting CPU...", p.primary_accent, show_progress=True, show_chart=True)
        self.card_ram = GlassMetricCard("MEMORY (RAM)", "0 GB", "Usage: 0%", p.success, show_progress=True, show_chart=True)
        self.card_disk = GlassMetricCard("PRIMARY STORAGE (C:)", "0 GB", "Free: --", p.warning, show_progress=True, show_chart=False)
        self.card_gpu = GlassMetricCard("GRAPHICS (GPU)", "Detecting...", "Host display adapter", p.purple_accent, show_progress=False, show_chart=False)
        self.card_net = GlassMetricCard("NETWORK I/O", "0 KB/s", "Tx: 0 | Rx: 0", p.secondary_accent, show_progress=False, show_chart=True)
        self.card_battery = GlassMetricCard("POWER / BATTERY", "AC Power", "Checking battery...", p.success, show_progress=True, show_chart=False)

        self.card_sessions = StatCard("ACTIVE SESSIONS", "0", "Limit: 1", p.primary_accent)
        self.card_paired = StatCard("AUTHORIZED DEVICES", "0", "Paired identities", p.secondary_accent)
        self.card_uptime = StatCard("SYSTEM UPTIME", "0m", "Continuous host run", p.purple_accent)

        grid.addWidget(self.card_cpu, 0, 0)
        grid.addWidget(self.card_ram, 0, 1)
        grid.addWidget(self.card_disk, 0, 2)
        grid.addWidget(self.card_gpu, 1, 0)
        grid.addWidget(self.card_net, 1, 1)
        grid.addWidget(self.card_battery, 1, 2)
        grid.addWidget(self.card_sessions, 2, 0)
        grid.addWidget(self.card_paired, 2, 1)
        grid.addWidget(self.card_uptime, 2, 2)
        main_layout.addLayout(grid)

        # D & E. Quick Actions + Active Sessions Side-by-Side
        mid_row = QHBoxLayout()
        mid_row.setSpacing(14)

        # Quick Actions Card
        qa_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        qa_layout = QVBoxLayout(qa_card)
        qa_layout.setContentsMargins(18, 16, 18, 16)
        qa_layout.setSpacing(10)
        qa_title = QLabel("QUICK ACTIONS")
        qa_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;")
        qa_layout.addWidget(qa_title)

        qa_grid = QGridLayout()
        qa_grid.setSpacing(10)
        quick_specs = [
            ("Pair New Device", p.primary_accent, 8),
            ("Remote Control", p.secondary_accent, 1),
            ("Screen Mirroring", p.purple_accent, 2),
            ("Open File Manager", p.warning, 3),
            ("Security Center", p.error, 7),
            ("System Analytics", p.primary_accent, 4),
        ]
        for idx, (lbl, accent, target_idx) in enumerate(quick_specs):
            tile = GlassCard(level=GlassLevel.INTERACTIVE, radius=14, accent_color=accent, interactive=True)
            t_lay = QVBoxLayout(tile)
            t_lay.setContentsMargins(14, 12, 14, 12)
            t_lbl = QLabel(lbl)
            t_lbl.setStyleSheet(f"font-size: 13px; font-weight: 600; color: {p.text_primary}; background: transparent;")
            t_sub = QLabel("Open module →")
            t_sub.setStyleSheet(f"font-size: 11px; color: {accent}; background: transparent;")
            t_lay.addWidget(t_lbl)
            t_lay.addWidget(t_sub)
            tile.clicked.connect(lambda route=target_idx: self.navigate_requested.emit(route))
            qa_grid.addWidget(tile, idx // 2, idx % 2)
        qa_layout.addLayout(qa_grid)
        mid_row.addWidget(qa_card, 1)

        # Active Sessions Card
        sess_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        self.sess_layout = QVBoxLayout(sess_card)
        self.sess_layout.setContentsMargins(18, 16, 18, 16)
        self.sess_layout.setSpacing(10)
        sess_hdr = QHBoxLayout()
        s_title = QLabel("ACTIVE REMOTE SESSIONS")
        s_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;")
        manage_btn = GlassButton("Manage →", variant="ghost")
        manage_btn.clicked.connect(lambda: self.navigate_requested.emit(1))
        sess_hdr.addWidget(s_title)
        sess_hdr.addStretch()
        sess_hdr.addWidget(manage_btn)
        self.sess_layout.addLayout(sess_hdr)

        self.sessions_container = QVBoxLayout()
        self.sessions_container.setSpacing(8)
        self.sess_layout.addLayout(self.sessions_container)
        self.sess_layout.addStretch()
        mid_row.addWidget(sess_card, 1)

        main_layout.addLayout(mid_row)

        # F. Recent Activities Card
        act_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        act_layout = QVBoxLayout(act_card)
        act_layout.setContentsMargins(18, 16, 18, 16)
        act_layout.setSpacing(8)
        act_hdr = QHBoxLayout()
        a_title = QLabel("RECENT SECURITY & CONTROL ACTIVITY")
        a_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;")
        logs_btn = GlassButton("Full Audit Trail →", variant="ghost")
        logs_btn.clicked.connect(lambda: self.navigate_requested.emit(10))
        act_hdr.addWidget(a_title)
        act_hdr.addStretch()
        act_hdr.addWidget(logs_btn)
        act_layout.addLayout(act_hdr)

        self.recent_container = QVBoxLayout()
        self.recent_container.setSpacing(6)
        act_layout.addLayout(self.recent_container)
        main_layout.addWidget(act_card)

        scroll.setWidget(container)
        outer.addWidget(scroll)

    def toggle_server(self):
        if app_state.server_running:
            self.server_runner.stop()
            self.status_pill.set_status("SERVER STOPPED", "danger")
            self.server_toggle_btn.setText("Start Remote Access")
            self.server_toggle_btn.set_variant("primary")
        else:
            self.server_runner.start()
            self.status_pill.set_status("SERVER ONLINE", "success")
            self.server_toggle_btn.setText("Stop Remote Access")
            self.server_toggle_btn.set_variant("danger")

    def restart_server(self):
        if app_state.server_running:
            self.server_runner.stop()
        self.server_runner.start()
        self.update_telemetry()

    def toggle_emergency(self):
        active = not app_state.emergency_cutoff_active
        app_state.set_emergency_cutoff(active)
        if active:
            self.emergency_btn.setText("Cutoff Active (Resume)")
            self.emergency_btn.set_variant("warning")
        else:
            self.emergency_btn.setText("Emergency Cutoff")
            self.emergency_btn.set_variant("danger")

    def _clear_layout(self, layout: QVBoxLayout) -> None:
        while layout.count():
            item = layout.takeAt(0)
            w = item.widget()
            if w is not None:
                w.deleteLater()

    def _refresh_sessions_and_activity(self) -> None:
        p = glass_theme.palette
        self._clear_layout(self.sessions_container)
        sessions = app_state.get_active_sessions()
        if not sessions:
            empty = QLabel(
                f"No active mobile session right now ({app_state.paired_devices_count} paired devices on record)."
            )
            empty.setWordWrap(True)
            empty.setStyleSheet(f"color: {p.text_muted}; font-size: 12px; padding: 10px 0px; background: transparent;")
            self.sessions_container.addWidget(empty)
        else:
            now = datetime.now(timezone.utc)
            for s in sessions[:3]:
                dt = s.get("connected_at")
                mins = int((now - dt).total_seconds() // 60) if dt else 0
                s["duration_text"] = f"{mins}m active"
                card = GlassSessionCard(s, is_active=True)
                card.disconnect_clicked.connect(connection_manager.disconnect_session_sync)
                card.revoke_clicked.connect(self._revoke_device)
                self.sessions_container.addWidget(card)

        self._clear_layout(self.recent_container)
        try:
            with db_manager.get_session() as db:
                entries = AuditRepository(db).list_recent(limit=5)
                rows = [
                    (
                        e.timestamp.strftime("%H:%M:%S UTC"),
                        e.category,
                        e.action,
                        e.status,
                        e.client_ip,
                    )
                    for e in entries
                ]
        except Exception:
            rows = []

        if not rows:
            lbl = QLabel("No recent pairing, session, or file events recorded yet.")
            lbl.setStyleSheet(f"color: {p.text_muted}; font-size: 12px; background: transparent;")
            self.recent_container.addWidget(lbl)
        else:
            for ts, cat, act, status, ip in rows:
                row_w = QWidget()
                rl = QHBoxLayout(row_w)
                rl.setContentsMargins(4, 2, 4, 2)
                left = QLabel(f"{ts}  •  {cat} • {act} ({ip})")
                left.setStyleSheet(f"color: {p.text_primary}; font-size: 12px; background: transparent;")
                color = p.success if status == "SUCCESS" else (p.error if status in ("DENIED", "FAILED") else p.warning)
                right = QLabel(status)
                right.setStyleSheet(f"color: {color}; font-size: 11px; font-weight: 700; background: transparent;")
                rl.addWidget(left, 1)
                rl.addWidget(right)
                self.recent_container.addWidget(row_w)

    def _revoke_device(self, device_id: str) -> None:
        with db_manager.get_session() as db:
            DeviceRepository(db).set_blocked(device_id, True)
            app_state.update_paired_count(len(DeviceRepository(db).list_all()))
        for s in app_state.get_active_sessions():
            if s.get("device_id") == device_id:
                connection_manager.disconnect_session_sync(s["session_id"])
        self.update_telemetry()

    def update_telemetry(self):
        data = app_state.get_telemetry_dict()
        lan_ip = data.get("lan_ip") or get_local_lan_ip()
        host_name = data["computer_name"] or "Localhost"
        os_ver = data["os_version"] or "Windows"

        self.welcome_title.setText(f"Welcome back — {host_name}")
        self.welcome_sub.setText(f"{os_ver}  •  Desktop Agent v{settings.version}  •  Protocol v{settings.protocol_version}")

        if lan_ip and not lan_ip.startswith("127."):
            self.lan_pill.set_status(f"LAN {lan_ip}", "info")
        else:
            self.lan_pill.set_status("LAN OFFLINE", "warning")

        inet = data.get("internet_connected")
        if inet is True:
            self.inet_pill.set_status("INTERNET ONLINE", "success")
        elif inet is False:
            self.inet_pill.set_status("LAN ONLY", "warning")
        else:
            self.inet_pill.set_status("CHECKING NET", "muted")

        self.host_info_label.setText(f"{host_name}  ({lan_ip}:{app_state.server_port})")
        self.host_meta_label.setText(
            f"{os_ver}  •  Paired: {app_state.paired_devices_count}  •  Adapter: {data.get('net_adapter') or 'Active'}"
        )
        if app_state.tls_fingerprint:
            self.fingerprint_label.setText(f"TLS SHA-256: {app_state.tls_fingerprint[:35]}...")

        cpu_pct = data["cpu_percent"]
        freq_txt = f" • {int(data['cpu_freq_mhz'])} MHz" if data.get("cpu_freq_mhz") else ""
        cpu_model = data.get("cpu_model") or f"{data['cpu_count']} logical cores"
        self.card_cpu.set_value(
            f"{cpu_pct:.1f}%",
            f"{cpu_model[:36]} ({data['cpu_count']} cores{freq_txt})",
            progress=cpu_pct,
            chart_point=cpu_pct,
        )

        ram_pct = data["ram_percent"]
        self.card_ram.set_value(
            f"{data['ram_used_gb']} / {data['ram_total_gb']} GB",
            f"{ram_pct}% used • {data.get('ram_available_gb', 0)} GB free",
            progress=ram_pct,
            chart_point=ram_pct,
        )

        disk_pct = data["disk_percent"]
        self.card_disk.set_value(
            f"{data['disk_used_gb']} / {data['disk_total_gb']} GB",
            f"{disk_pct}% used • {data.get('disk_free_gb', 0)} GB available",
            progress=disk_pct,
        )

        gpu_name = data.get("gpu_model") or "N/A"
        self.card_gpu.set_value(
            gpu_name[:22] + ("..." if len(gpu_name) > 22 else ""),
            f"{gpu_name} • Util/Temp: Host N/A",
        )

        total_net = data["net_sent_kbps"] + data["net_recv_kbps"]
        self.card_net.set_value(
            f"{total_net:.1f} KB/s",
            f"↑ {data['net_sent_kbps']:.1f} KB/s  |  ↓ {data['net_recv_kbps']:.1f} KB/s",
            chart_point=total_net,
        )

        if data["battery_percent"] is not None:
            plugged = "Charging" if data["battery_charging"] else "On Battery"
            secs = data.get("battery_secs_left")
            rem = f" • {secs // 3600}h {(secs % 3600) // 60}m left" if secs and not data["battery_charging"] else ""
            self.card_battery.set_value(
                f"{data['battery_percent']:.0f}%",
                f"{plugged}{rem}",
                progress=data["battery_percent"],
            )
        else:
            self.card_battery.set_value("Desktop AC", "AC Power Connected", progress=100)

        self.card_sessions.set_value(str(app_state.active_sessions_count), f"Concurrency limit: {settings.max_concurrent_sessions}")
        self.card_paired.set_value(str(app_state.paired_devices_count), "Approved mobile identities")

        mins = data["uptime_seconds"] // 60
        hours = mins // 60
        days = hours // 24
        self.card_uptime.set_value(f"{days}d {hours % 24}h {mins % 60}m", "System continuous runtime")

        if app_state.server_running:
            self.status_pill.set_status("SERVER ONLINE", "success")
            self.server_toggle_btn.setText("Stop Remote Access")
            self.server_toggle_btn.set_variant("danger")
        else:
            self.status_pill.set_status("SERVER STOPPED", "danger")
            self.server_toggle_btn.setText("Start Remote Access")
            self.server_toggle_btn.set_variant("primary")

        self._refresh_sessions_and_activity()
