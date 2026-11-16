"""Unit tests for synthetic Input and Media control services."""

import pytest
from app.core.application_state import app_state
from app.modules.mouse_keyboard.service import (
    input_service,
    handle_mouse_move,
    handle_type_text,
)
from app.modules.media_control.service import (
    media_service,
    handle_volume_up,
    handle_play_pause,
)


def test_mouse_move_relative_and_absolute():
    # Relative move
    res1 = handle_mouse_move({"mode": "relative", "dx": 10, "dy": -5}, "127.0.0.1", None)
    assert res1["executed"] is True

    # Absolute move
    res2 = handle_mouse_move({"mode": "absolute", "x": 500, "y": 300}, "127.0.0.1", None)
    assert res2["executed"] is True


def test_type_text():
    res = handle_type_text({"text": "Test Typing 123"}, "127.0.0.1", None)
    assert res["executed"] is True
    assert res["characters"] == len("Test Typing 123")


def test_emergency_cutoff_blocks_input():
    app_state.set_emergency_cutoff(True)
    try:
        with pytest.raises(PermissionError):
            input_service.mouse_move(dx=5, dy=5)
    finally:
        app_state.set_emergency_cutoff(False)


def test_media_control_dispatch():
    res1 = handle_volume_up({"steps": 2}, "127.0.0.1", None)
    assert res1["executed"] is True

    res2 = handle_play_pause({}, "127.0.0.1", None)
    assert res2["executed"] is True
