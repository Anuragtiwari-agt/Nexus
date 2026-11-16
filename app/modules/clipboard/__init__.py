"""Clipboard package."""

from app.modules.clipboard.service import (
    clipboard_service,
    handle_clipboard_get,
    handle_clipboard_set,
)

__all__ = ["clipboard_service", "handle_clipboard_get", "handle_clipboard_set"]
