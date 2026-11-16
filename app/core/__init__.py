"""Core package initialization."""

from app.core.application_state import app_state, TelemetrySnapshot
from app.core.event_manager import event_manager
from app.core.command_dispatcher import command_dispatcher

__all__ = [
    "app_state",
    "TelemetrySnapshot",
    "event_manager",
    "command_dispatcher",
]
