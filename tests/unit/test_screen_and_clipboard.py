"""Unit tests for Screen Capture and Clipboard services."""

import pytest
from app.modules.screen_capture.service import screen_service
from app.modules.clipboard.service import clipboard_service


def test_screen_capture_generates_jpeg():
    result = screen_service.capture_frame_base64(quality=50, max_width=640, max_height=360)
    assert result["format"] == "jpeg"
    assert result["width"] <= 640
    assert result["height"] <= 360
    assert len(result["image_base64"]) > 100
    assert result["size_bytes"] > 0


def test_clipboard_set_and_get():
    test_str = "NEXUS-Remote-Test-Clipboard-12345"
    success = clipboard_service.set_text(test_str)
    assert success is True

    retrieved = clipboard_service.get_text()
    assert retrieved == test_str


def test_clipboard_oversized_text_rejected():
    oversized = "A" * (70 * 1024)  # 70 KB > 64 KB limit
    with pytest.raises(ValueError):
        clipboard_service.set_text(oversized)
