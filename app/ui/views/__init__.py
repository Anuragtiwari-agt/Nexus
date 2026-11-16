"""UI views package initialization."""

from app.ui.views.dashboard import DashboardView
from app.ui.views.pairing import PairingView
from app.ui.views.devices import DevicesView
from app.ui.views.system_monitor import SystemMonitorView
from app.ui.views.file_manager import FileManagerView
from app.ui.views.apps_view import ApplicationsView
from app.ui.views.logs_view import LogsView
from app.ui.views.settings_view import SettingsView
from app.ui.views.about_view import AboutView

__all__ = [
    "DashboardView",
    "PairingView",
    "DevicesView",
    "SystemMonitorView",
    "FileManagerView",
    "ApplicationsView",
    "LogsView",
    "SettingsView",
    "AboutView",
]
