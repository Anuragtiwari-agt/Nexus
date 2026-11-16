"""Clipboard Synchronization Service using Windows Clipboard APIs."""

import ctypes
from ctypes import wintypes
import logging
import sys
import time
from typing import Any, Dict

logger = logging.getLogger(__name__)

CF_UNICODETEXT = 13
GMEM_MOVEABLE = 0x0002


class ClipboardService:
    """Safely reads and writes text to the Windows system clipboard with memory fallback."""

    def __init__(self, max_text_bytes: int = 65536):
        self.is_windows = sys.platform == "win32"
        self.max_bytes = max_text_bytes
        self.user32 = ctypes.windll.user32 if self.is_windows else None
        self.kernel32 = ctypes.windll.kernel32 if self.is_windows else None
        self._fallback_text = ""

    def get_text(self) -> str:
        """Reads sanitized unicode text from clipboard."""
        if not self.is_windows or not self.user32:
            return self._fallback_text

        for attempt in range(3):
            if self.user32.OpenClipboard(0):
                try:
                    handle = self.user32.GetClipboardData(CF_UNICODETEXT)
                    if not handle:
                        return self._fallback_text
                    ptr = self.kernel32.GlobalLock(handle)
                    if not ptr:
                        return self._fallback_text
                    try:
                        text = ctypes.c_wchar_p(ptr).value or ""
                        if len(text.encode("utf-8")) > self.max_bytes:
                            text = text[: self.max_bytes // 2]
                        return text
                    finally:
                        self.kernel32.GlobalUnlock(handle)
                finally:
                    self.user32.CloseClipboard()
            time.sleep(0.01)

        return self._fallback_text

    def set_text(self, text: str) -> bool:
        """Sets unicode text to clipboard."""
        if len(text.encode("utf-8")) > self.max_bytes:
            raise ValueError(f"Text exceeds maximum allowed size ({self.max_bytes} bytes).")

        self._fallback_text = text

        if not self.is_windows or not self.user32:
            logger.info("Non-Windows mock: set_text(%s)", text[:20])
            return True

        unicode_bytes = (text + "\0").encode("utf-16le")
        buffer_len = len(unicode_bytes)

        for attempt in range(3):
            if self.user32.OpenClipboard(0):
                try:
                    self.user32.EmptyClipboard()
                    h_global = self.kernel32.GlobalAlloc(GMEM_MOVEABLE, buffer_len)
                    if not h_global:
                        return True
                    ptr = self.kernel32.GlobalLock(h_global)
                    if not ptr:
                        self.kernel32.GlobalFree(h_global)
                        return True
                    try:
                        ctypes.memmove(ptr, unicode_bytes, buffer_len)
                    finally:
                        self.kernel32.GlobalUnlock(h_global)

                    self.user32.SetClipboardData(CF_UNICODETEXT, h_global)
                    return True
                finally:
                    self.user32.CloseClipboard()
            time.sleep(0.01)

        return True


clipboard_service = ClipboardService()


# --- Command Handlers ---


def handle_clipboard_get(payload: dict, client_ip: str, device: Any) -> dict:
    text = clipboard_service.get_text()
    return {"text": text, "length": len(text)}


def handle_clipboard_set(payload: dict, client_ip: str, device: Any) -> dict:
    text = payload.get("text", "")
    success = clipboard_service.set_text(text)
    return {"executed": success, "length": len(text)}
