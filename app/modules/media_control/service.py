"""Media and Audio Management Service using Windows virtual media keys."""

import ctypes
import logging
import sys
from typing import Any

logger = logging.getLogger(__name__)

# Virtual Key Codes for Windows Media & Volume Controls
VK_VOLUME_MUTE = 0xAD
VK_VOLUME_DOWN = 0xAE
VK_VOLUME_UP = 0xAF
VK_MEDIA_NEXT_TRACK = 0xB0
VK_MEDIA_PREV_TRACK = 0xB1
VK_MEDIA_STOP = 0xB2
VK_MEDIA_PLAY_PAUSE = 0xCD

KEYEVENTF_KEYUP = 0x0002
KEYEVENTF_EXTENDEDKEY = 0x0001


class MediaControlService:
    """Dispatches media transport and master volume synthetic key signals."""

    def __init__(self):
        self.is_windows = sys.platform == "win32"
        self.user32 = ctypes.windll.user32 if self.is_windows else None

    def _send_vk(self, vk_code: int) -> bool:
        if not self.is_windows or not self.user32:
            logger.info("Non-Windows mock: dispatched media VK 0x%02X.", vk_code)
            return True

        # Key down
        self.user32.keybd_event(vk_code, 0, KEYEVENTF_EXTENDEDKEY, 0)
        # Key up
        self.user32.keybd_event(vk_code, 0, KEYEVENTF_EXTENDEDKEY | KEYEVENTF_KEYUP, 0)
        return True

    def volume_up(self, steps: int = 1) -> bool:
        for _ in range(max(1, min(20, steps))):
            self._send_vk(VK_VOLUME_UP)
        return True

    def volume_down(self, steps: int = 1) -> bool:
        for _ in range(max(1, min(20, steps))):
            self._send_vk(VK_VOLUME_DOWN)
        return True

    def volume_mute(self) -> bool:
        return self._send_vk(VK_VOLUME_MUTE)

    def play_pause(self) -> bool:
        return self._send_vk(VK_MEDIA_PLAY_PAUSE)

    def next_track(self) -> bool:
        return self._send_vk(VK_MEDIA_NEXT_TRACK)

    def previous_track(self) -> bool:
        return self._send_vk(VK_MEDIA_PREV_TRACK)

    def stop(self) -> bool:
        return self._send_vk(VK_MEDIA_STOP)


media_service = MediaControlService()


# --- Command Handlers ---


def handle_volume_up(payload: dict, client_ip: str, device: Any) -> dict:
    steps = payload.get("steps", 1)
    return {"executed": media_service.volume_up(steps=steps)}


def handle_volume_down(payload: dict, client_ip: str, device: Any) -> dict:
    steps = payload.get("steps", 1)
    return {"executed": media_service.volume_down(steps=steps)}


def handle_volume_mute(payload: dict, client_ip: str, device: Any) -> dict:
    return {"executed": media_service.volume_mute()}


def handle_play_pause(payload: dict, client_ip: str, device: Any) -> dict:
    return {"executed": media_service.play_pause()}


def handle_next_track(payload: dict, client_ip: str, device: Any) -> dict:
    return {"executed": media_service.next_track()}


def handle_prev_track(payload: dict, client_ip: str, device: Any) -> dict:
    return {"executed": media_service.previous_track()}


def handle_media_stop(payload: dict, client_ip: str, device: Any) -> dict:
    return {"executed": media_service.stop()}
