"""Mouse and keyboard input package."""

from app.modules.mouse_keyboard.service import (
    input_service,
    handle_mouse_move,
    handle_mouse_click,
    handle_mouse_press,
    handle_mouse_release,
    handle_mouse_scroll,
    handle_key_press,
    handle_type_text,
)

__all__ = [
    "input_service",
    "handle_mouse_move",
    "handle_mouse_click",
    "handle_mouse_press",
    "handle_mouse_release",
    "handle_mouse_scroll",
    "handle_key_press",
    "handle_type_text",
]
