"""NEXUS Remote Liquid Glass Desktop Main Window."""

import ctypes
import sys

from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtWidgets import (
    QFrame,
    QHBoxLayout,
    QLabel,
    QMainWindow,
    QStackedWidget,
    QVBoxLayout,
    QWidget,
)

from app.config import settings
from app.core.application_state import app_state
from app.core.event_manager import event_manager
from app.security.pairing import get_local_lan_ip
from app.security.tls import tls_manager
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.tray_manager import create_tray_icon_pixmap
from app.ui.views import (
    AboutView,
    ApplicationsView,
    DashboardView,
    DevicesView,
    FileManagerView,
    LogsView,
    NetworkView,
    PairingView,
    RemoteControlView,
    ScreenMirrorView,
    SecurityView,
    SettingsView,
    SystemMonitorView,
)
from app.ui.widgets import (
    GlassBackdropWidget,
    GlassButton,
    GlassCard,
    GlassNotification,
    GlassSidebar,
    GlassStatusIndicator,
    GlassTopBar,
)


NAV_ROUTES = [
    ("⊞", "Dashboard", 0, "System control center, hardware telemetry, and live agent overview"),
    ("⌖", "Remote Control", 1, "Connected mobile controllers, permissions, and input cutoff"),
    ("▣", "Screen Mirroring", 2, "Live desktop preview, FPS/quality encoding, and WebRTC transport"),
    ("▤", "File Manager", 3, "Whitelisted folders and mobile file upload/download transfers"),
    ("⚡", "System Analytics", 4, "Live CPU, RAM, GPU, network sparklines and mounted drives"),
    ("❖", "Applications", 5, "Approved application launcher and active desktop window control"),
    ("⇅", "Network", 6, "Local interfaces, LAN vs Internet state, and TLS WebSocket binding"),
    ("🛡", "Security", 7, "Zero-trust TLS pinning, auth audit metrics, and device revocation"),
    ("⚲", "Device Pairing", 8, "Dynamic QR enrollment, 6-digit PIN, and approval requests"),
    ("💻", "Connected Devices", 9, "Paired controllers, permission scopes, blocking & revocation"),
    ("☰", "Activity Logs", 10, "Searchable security, input, file, and system event audit trail"),
    ("⚙", "Settings", 11, "General, Liquid Glass appearance, network, security, and storage"),
]


def _apply_windows_titlebar_theme(window: QWidget, dark: bool) -> None:
    """Sets Windows 10/11 DWM dark title bar attribute when supported."""
    if sys.platform != "win32":
        return
    try:
        hwnd = int(window.winId())
        val = ctypes.c_int(1 if dark else 0)
        ctypes.windll.dwmapi.DwmSetWindowAttribute(
            hwnd, 20, ctypes.byref(val), ctypes.sizeof(val)
        )
    except Exception:
        pass


class ContextualInspectorPanel(GlassCard):
    """Collapsible right contextual summary panel with live endpoints, TLS & alerts."""

    open_pairing_requested = Signal()
    open_security_requested = Signal()

    def __init__(self, parent=None):
        super().__init__(level=GlassLevel.BACKGROUND, radius=18, parent=parent)
        self.setFixedWidth(262)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(16, 16, 16, 16)
        layout.setSpacing(12)

        p = glass_theme.palette
        hdr = QLabel("CONTEXTUAL INSPECTOR")
        hdr.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.primary_accent}; background: transparent;"
        )
        layout.addWidget(hdr)

        self.agent_pill = GlassStatusIndicator("AGENT STANDBY", "danger")
        layout.addWidget(self.agent_pill)

        # Endpoint Card
        ep_card = GlassCard(level=GlassLevel.STANDARD, radius=14)
        epl = QVBoxLayout(ep_card)
        epl.setContentsMargins(12, 10, 12, 10)
        epl.setSpacing(4)
        ep_t = QLabel("HTTPS / WSS ENDPOINT")
        ep_t.setStyleSheet(f"font-size: 10px; font-weight: 700; color: {p.text_muted}; background: transparent;")
        self.ep_val = QLabel("--")
        self.ep_val.setWordWrap(True)
        self.ep_val.setStyleSheet(f"font-size: 12px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        self.fp_val = QLabel("SHA256: --")
        self.fp_val.setWordWrap(True)
        self.fp_val.setStyleSheet(f"font-size: 10px; font-family: Consolas; color: {p.text_secondary}; background: transparent;")
        epl.addWidget(ep_t)
        epl.addWidget(self.ep_val)
        epl.addWidget(self.fp_val)
        layout.addWidget(ep_card)

        # Sessions & Notifications
        notif_hdr = QLabel("RECENT ALERTS")
        notif_hdr.setStyleSheet(
            f"font-size: 10px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_muted}; background: transparent;"
        )
        layout.addWidget(notif_hdr)

        self.alerts_container = QVBoxLayout()
        self.alerts_container.setSpacing(6)
        self.empty_alerts = QLabel("No alerts yet.")
        self.empty_alerts.setStyleSheet(f"font-size: 11px; color: {p.text_muted}; background: transparent;")
        self.alerts_container.addWidget(self.empty_alerts)
        layout.addLayout(self.alerts_container)

        layout.addStretch()

        pair_btn = GlassButton("Pair Mobile Device", variant="primary")
        pair_btn.clicked.connect(self.open_pairing_requested.emit)
        sec_btn = GlassButton("Security Center", variant="secondary")
        sec_btn.clicked.connect(self.open_security_requested.emit)
        layout.addWidget(pair_btn)
        layout.addWidget(sec_btn)

    def refresh(self):
        p = glass_theme.palette
        if app_state.emergency_cutoff_active:
            self.agent_pill.set_status("EMERGENCY CUTOFF", "danger")
        elif app_state.server_running:
            self.agent_pill.set_status(
                f"ONLINE ({app_state.active_sessions_count} SESS)", "success"
            )
        else:
            self.agent_pill.set_status("SERVER STOPPED", "muted")

        proto = "https" if settings.enable_tls else "http"
        ip = get_local_lan_ip()
        self.ep_val.setText(f"{proto}://{ip}:{settings.port}")
        try:
            _, _, fp = tls_manager.get_or_create_certificate()
            self.fp_val.setText(f"SHA256: {fp[:22]}...")
        except Exception:
            self.fp_val.setText("TLS Disabled / Pending")

        while self.alerts_container.count():
            item = self.alerts_container.takeAt(0)
            w = item.widget()
            if w and w is not self.empty_alerts:
                w.deleteLater()

        notes = app_state.get_notifications()[:4]
        if not notes:
            self.empty_alerts.show()
            self.alerts_container.addWidget(self.empty_alerts)
        else:
            self.empty_alerts.hide()
            for n in notes:
                card = GlassCard(level=GlassLevel.STANDARD, radius=10)
                cl = QVBoxLayout(card)
                cl.setContentsMargins(10, 8, 10, 8)
                cl.setSpacing(2)
                t = QLabel(str(n.get("title", "Event")))
                t.setStyleSheet(f"font-size: 11px; font-weight: 700; color: {p.text_primary}; background: transparent;")
                m = QLabel(str(n.get("message", ""))[:68])
                m.setWordWrap(True)
                m.setStyleSheet(f"font-size: 10px; color: {p.text_secondary}; background: transparent;")
                cl.addWidget(t)
                cl.addWidget(m)
                self.alerts_container.addWidget(card)


class MainWindow(QMainWindow):
    """Liquid Glass Desktop Application Shell preserving full tray & server integration."""

    _toast_signal = Signal(str, str, str)

    def __init__(self, server_runner=None):
        super().__init__()
        self.server_runner = server_runner
        self.is_quitting = False

        glass_theme.load_from_db()

        self.setWindowTitle(f"{settings.app_name} — Liquid Glass Agent (v{settings.version})")
        self.setWindowIcon(create_tray_icon_pixmap())
        self.resize(1340, 840)
        self.setMinimumSize(1020, 680)

        self._init_ui()
        self._apply_theme()

        glass_theme.theme_changed.connect(self._apply_theme)
        self._toast_signal.connect(self._show_toast)
        self._subscribe_events()

        self._chrome_timer = QTimer(self)
        self._chrome_timer.timeout.connect(self._sync_chrome_state)
        self._chrome_timer.start(1500)
        self._sync_chrome_state()

    def _init_ui(self):
        self.backdrop = GlassBackdropWidget(self)
        self.setCentralWidget(self.backdrop)

        shell_layout = QHBoxLayout(self.backdrop)
        shell_layout.setContentsMargins(14, 14, 14, 14)
        shell_layout.setSpacing(14)

        # Region 1: Floating Left GlassSidebar (11 primary routes; Settings at 11, About via ?)
        sidebar_specs = [(icon, title, idx) for icon, title, idx, _ in NAV_ROUTES[:-1]]
        self.sidebar = GlassSidebar(sidebar_specs)
        self.sidebar.route_selected.connect(self.switch_view)
        self.sidebar.settings_clicked.connect(lambda: self.switch_view(11))
        self.sidebar.help_clicked.connect(lambda: self.switch_view(12))
        shell_layout.addWidget(self.sidebar)

        # Region 2: Center Work Area (GlassTopBar + QStackedWidget)
        center_col = QWidget()
        center_col.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        center_layout = QVBoxLayout(center_col)
        center_layout.setContentsMargins(0, 0, 0, 0)
        center_layout.setSpacing(12)

        self.top_bar = GlassTopBar()
        self.top_bar.refresh_clicked.connect(self._refresh_current_view)
        self.top_bar.notifications_clicked.connect(self._toggle_inspector)
        self.top_bar.inspector_toggled.connect(self._toggle_inspector)
        center_layout.addWidget(self.top_bar)

        self.stacked_widget = QStackedWidget()
        self.stacked_widget.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)

        # Instantiate all 13 Views in exact route order
        self.dashboard_view = DashboardView(server_runner=self.server_runner)           # 0
        self.remote_control_view = RemoteControlView()                                  # 1
        self.screen_mirror_view = ScreenMirrorView()                                    # 2
        self.file_manager_view = FileManagerView()                                      # 3
        self.system_monitor_view = SystemMonitorView()                                  # 4
        self.apps_view = ApplicationsView()                                             # 5
        self.network_view = NetworkView()                                               # 6
        self.security_view = SecurityView()                                             # 7
        self.pairing_view = PairingView()                                               # 8
        self.devices_view = DevicesView()                                               # 9
        self.logs_view = LogsView()                                                     # 10
        self.settings_view = SettingsView()                                             # 11
        self.about_view = AboutView()                                                   # 12

        # Cross-view navigation signals
        self.dashboard_view.navigate_requested.connect(self.switch_view)
        self.remote_control_view.open_logs_requested.connect(lambda: self.switch_view(10))
        self.network_view.open_settings_requested.connect(lambda: self.switch_view(11))
        self.security_view.open_devices_requested.connect(lambda: self.switch_view(9))
        self.security_view.open_logs_requested.connect(lambda: self.switch_view(10))
        self.pairing_view.pairing_attention_needed.connect(self._focus_pairing_view)
        self.settings_view.settings_saved.connect(
            lambda msg: self._toast_signal.emit("Settings Saved", msg, "success")
        )

        for v in (
            self.dashboard_view,
            self.remote_control_view,
            self.screen_mirror_view,
            self.file_manager_view,
            self.system_monitor_view,
            self.apps_view,
            self.network_view,
            self.security_view,
            self.pairing_view,
            self.devices_view,
            self.logs_view,
            self.settings_view,
            self.about_view,
        ):
            self.stacked_widget.addWidget(v)

        center_layout.addWidget(self.stacked_widget, stretch=1)
        shell_layout.addWidget(center_col, stretch=1)

        # Region 3: Optional Contextual Inspector Panel (toggleable from TopBar)
        self.inspector_panel = ContextualInspectorPanel()
        self.inspector_panel.open_pairing_requested.connect(lambda: self.switch_view(8))
        self.inspector_panel.open_security_requested.connect(lambda: self.switch_view(7))
        self.inspector_panel.setVisible(False)
        shell_layout.addWidget(self.inspector_panel)

        # Floating Glass Notification Toast Overlay
        self.toast = GlassNotification(self)
        self.toast.hide()

        self.switch_view(0)

    def _subscribe_events(self):
        event_manager.subscribe(
            "pairing_approval_requested",
            lambda p: self._toast_signal.emit(
                "Pairing Request",
                f"{p.get('client_name', 'Device')} ({p.get('client_ip', '')}) awaits approval",
                "warning",
            ),
        )
        event_manager.subscribe(
            "session_started",
            lambda p: self._toast_signal.emit(
                "Session Connected",
                f"{p.get('device_name', 'Controller')} connected via {p.get('transport', 'WSS')}",
                "success",
            ),
        )
        event_manager.subscribe(
            "session_disconnected",
            lambda p: self._toast_signal.emit(
                "Session Disconnected",
                f"{p.get('device_name', 'Controller')} ended session",
                "info",
            ),
        )
        event_manager.subscribe(
            "transfer_completed",
            lambda p: self._toast_signal.emit(
                "Transfer Complete",
                f"{p.get('direction', '').upper()} • {p.get('filename', '')}",
                "info",
            ),
        )

    def _show_toast(self, title: str, message: str, level: str):
        self.toast.show_message(title, message, level=level)
        self._position_toast()

    def _position_toast(self):
        margin = 22
        x = max(margin, self.width() - self.toast.width() - margin)
        y = max(margin, self.height() - self.toast.height() - margin)
        self.toast.move(x, y)
        self.toast.raise_()

    def resizeEvent(self, event):
        super().resizeEvent(event)
        if hasattr(self, "toast") and self.toast.isVisible():
            self._position_toast()

    def _apply_theme(self):
        self.setStyleSheet(glass_theme.build_stylesheet())
        _apply_windows_titlebar_theme(self, glass_theme.palette.is_dark)
        if hasattr(self, "backdrop"):
            self.backdrop.update()
        self.update()

    def _toggle_inspector(self):
        self.inspector_panel.setVisible(not self.inspector_panel.isVisible())

    def _refresh_current_view(self):
        idx = self.stacked_widget.currentIndex()
        w = self.stacked_widget.widget(idx)
        for method_name in (
            "update_telemetry",
            "refresh_sessions",
            "refresh_preview",
            "refresh_directories",
            "refresh_metrics",
            "refresh_running_apps",
            "refresh_network",
            "refresh_security",
            "refresh_pairing_session",
            "refresh_devices_table",
            "refresh_logs",
            "load_from_state",
        ):
            fn = getattr(w, method_name, None)
            if callable(fn):
                fn()
                break
        self._sync_chrome_state()

    def _sync_chrome_state(self):
        if app_state.emergency_cutoff_active:
            self.sidebar.sidebar_status.set_status("CUTOFF ACTIVE", "danger")
        elif app_state.server_running:
            self.sidebar.sidebar_status.set_status(
                f"ONLINE • {app_state.active_sessions_count}", "success"
            )
        else:
            self.sidebar.sidebar_status.set_status("AGENT READY", "info")

        if self.inspector_panel.isVisible():
            self.inspector_panel.refresh()

    def _focus_pairing_view(self):
        self.switch_view(8)
        if self.isMinimized() or not self.isVisible():
            self.showNormal()
        self.raise_()
        self.activateWindow()

    def switch_view(self, index: int):
        if index < 0 or index >= self.stacked_widget.count():
            return
        self.stacked_widget.setCurrentIndex(index)
        self.sidebar.set_active_index(index)

        if index == 12:
            self.top_bar.set_header(
                "About NEXUS Remote",
                f"Desktop Agent v{settings.version} • Liquid Glass Edition",
            )
        elif index < len(NAV_ROUTES):
            _, title, _, subtitle = NAV_ROUTES[index]
            self.top_bar.set_header(title, subtitle)

        if index == 1:
            self.remote_control_view.refresh_sessions()
        elif index == 2:
            self.screen_mirror_view.refresh_status()
        elif index == 3:
            self.file_manager_view.refresh_directories()
            self.file_manager_view.refresh_transfers()
        elif index == 6:
            self.network_view.refresh_network()
        elif index == 7:
            self.security_view.refresh_security()
        elif index == 9:
            self.devices_view.refresh_devices_table()
        elif index == 10:
            self.logs_view.refresh_logs()

    def closeEvent(self, event):
        if self.is_quitting or not glass_theme.minimize_to_tray:
            event.accept()
        else:
            event.ignore()
            self.hide()


GlassMainWindow = MainWindow
