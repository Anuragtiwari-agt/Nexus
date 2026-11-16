"""Power manager package."""

from app.modules.power_manager.service import (
    power_service,
    handle_power_lock,
    handle_power_sleep,
    handle_request_shutdown_token,
    handle_request_restart_token,
    handle_confirm_shutdown,
    handle_confirm_restart,
)

__all__ = [
    "power_service",
    "handle_power_lock",
    "handle_power_sleep",
    "handle_request_shutdown_token",
    "handle_request_restart_token",
    "handle_confirm_shutdown",
    "handle_confirm_restart",
]
