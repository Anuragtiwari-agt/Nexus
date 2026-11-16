"""Screen capture package."""

from app.modules.screen_capture.service import (
    screen_service,
    handle_capture_frame,
)

__all__ = ["screen_service", "handle_capture_frame"]
