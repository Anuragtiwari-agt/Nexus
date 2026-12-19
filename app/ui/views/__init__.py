"""UI views package initialization."""

from app.ui.views.about_view import AboutView
from app.ui.views.apps_view import ApplicationsView
from app.ui.views.dashboard import DashboardView
from app.ui.views.devices import DevicesView
from app.ui.views.file_manager import FileManagerView
from app.ui.views.logs_view import LogsView
from app.ui.views.network_view import NetworkView
from app.ui.views.pairing import PairingView
from app.ui.views.remote_control_view import RemoteControlView
from app.ui.views.screen_mirror_view import ScreenMirrorView
from app.ui.views.security_view import SecurityView
from app.ui.views.settings_view import SettingsView
from app.ui.views.system_monitor import SystemMonitorView

__all__ = [
    "DashboardView",
    "RemoteControlView",
    "ScreenMirrorView",
    "FileManagerView",
    "SystemMonitorView",
    "ApplicationsView",
    "NetworkView",
    "SecurityView",
    "PairingView",
    "DevicesView",
    "LogsView",
    "SettingsView",
    "AboutView",
]
