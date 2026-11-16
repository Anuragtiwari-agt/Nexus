"""App manager package."""

from app.modules.app_manager.service import (
    app_manager_service,
    handle_app_list_running,
    handle_app_list_approved,
    handle_app_launch,
    handle_app_window_action,
)

__all__ = [
    "app_manager_service",
    "handle_app_list_running",
    "handle_app_list_approved",
    "handle_app_launch",
    "handle_app_window_action",
]
