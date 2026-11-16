"""Remote Mouse and Keyboard Input Service using Win32 SendInput with mouse_event fallback."""

import ctypes
from ctypes import wintypes
import logging
import sys
import time
from typing import Any, Dict, List, Optional

from app.core.application_state import app_state

logger = logging.getLogger(__name__)

# --- Win32 SendInput Structures and Constants ---

INPUT_MOUSE = 0
INPUT_KEYBOARD = 1
INPUT_HARDWARE = 2

# Mouse flags
MOUSEEVENTF_MOVE = 0x0001
MOUSEEVENTF_LEFTDOWN = 0x0002
MOUSEEVENTF_LEFTUP = 0x0004
MOUSEEVENTF_RIGHTDOWN = 0x0008
MOUSEEVENTF_RIGHTUP = 0x0010
MOUSEEVENTF_MIDDLEDOWN = 0x0020
MOUSEEVENTF_MIDDLEUP = 0x0040
MOUSEEVENTF_WHEEL = 0x0800
MOUSEEVENTF_HWHEEL = 0x1000
MOUSEEVENTF_ABSOLUTE = 0x8000

# Keyboard flags
KEYEVENTF_EXTENDEDKEY = 0x0001
KEYEVENTF_KEYUP = 0x0002
KEYEVENTF_UNICODE = 0x0004
KEYEVENTF_SCANCODE = 0x0008

# Common Virtual Key Codes
VK_MAP = {
    "backspace": 0x08,
    "tab": 0x09,
    "enter": 0x0D,
    "shift": 0x10,
    "ctrl": 0x11,
    "alt": 0x12,
    "pause": 0x13,
    "capslock": 0x14,
    "esc": 0x1B,
    "escape": 0x1B,
    "space": 0x20,
    "pageup": 0x21,
    "pagedown": 0x22,
    "end": 0x23,
    "home": 0x24,
    "left": 0x25,
    "up": 0x26,
    "right": 0x27,
    "down": 0x28,
    "delete": 0x2E,
    "win": 0x5B,
}

ULONG_PTR = ctypes.c_size_t


class MOUSEINPUT(ctypes.Structure):
    _fields_ = [
        ("dx", wintypes.LONG),
        ("dy", wintypes.LONG),
        ("mouseData", wintypes.DWORD),
        ("dwFlags", wintypes.DWORD),
        ("time", wintypes.DWORD),
        ("dwExtraInfo", ULONG_PTR),
    ]


class KEYBDINPUT(ctypes.Structure):
    _fields_ = [
        ("wVk", wintypes.WORD),
        ("wScan", wintypes.WORD),
        ("dwFlags", wintypes.DWORD),
        ("time", wintypes.DWORD),
        ("dwExtraInfo", ULONG_PTR),
    ]


class HARDWAREINPUT(ctypes.Structure):
    _fields_ = [
        ("uMsg", wintypes.DWORD),
        ("wParamL", wintypes.WORD),
        ("wParamH", wintypes.WORD),
    ]


class _INPUT_UNION(ctypes.Union):
    _fields_ = [
        ("mi", MOUSEINPUT),
        ("ki", KEYBDINPUT),
        ("hi", HARDWAREINPUT),
    ]


class INPUT(ctypes.Structure):
    _fields_ = [
        ("type", wintypes.DWORD),
        ("union", _INPUT_UNION),
    ]


class InputManagerService:
    """Dispatches validated synthetic mouse and keyboard events via Win32 SendInput or fallback."""

    def __init__(self):
        self.is_windows = sys.platform == "win32"
        if self.is_windows:
            self.user32 = ctypes.windll.user32
            self.screen_width = self.user32.GetSystemMetrics(0) or 1920
            self.screen_height = self.user32.GetSystemMetrics(1) or 1080
        else:
            self.user32 = None
            self.screen_width = 1920
            self.screen_height = 1080

    def _send_inputs(self, inputs: List[INPUT]) -> bool:
        if not self.is_windows or not self.user32:
            logger.info("Non-Windows mock: processed %d synthetic inputs.", len(inputs))
            return True

        if app_state.emergency_cutoff_active:
            raise PermissionError("Input injection is currently disabled by local emergency cutoff.")

        n_inputs = len(inputs)
        input_array = (INPUT * n_inputs)(*inputs)
        sent = self.user32.SendInput(n_inputs, input_array, ctypes.sizeof(INPUT))
        if sent == n_inputs:
            return True

        # Fallback to mouse_event / keybd_event if SendInput is restricted in non-interactive sessions
        try:
            for inp in inputs:
                if inp.type == INPUT_MOUSE:
                    mi = inp.union.mi
                    self.user32.mouse_event(mi.dwFlags, mi.dx, mi.dy, mi.mouseData, 0)
                elif inp.type == INPUT_KEYBOARD:
                    ki = inp.union.ki
                    self.user32.keybd_event(ki.wVk, ki.wScan, ki.dwFlags, 0)
            return True
        except Exception as e:
            logger.error("Fallback input failed: %s", e)
            return False

    def mouse_move(self, dx: int = 0, dy: int = 0, x: Optional[int] = None, y: Optional[int] = None) -> bool:
        """Moves cursor either relatively or absolutely."""
        inp = INPUT()
        inp.type = INPUT_MOUSE

        if x is not None and y is not None:
            # Absolute coordinates [0, 65535]
            norm_x = max(0, min(65535, int((x * 65535) / max(1, self.screen_width))))
            norm_y = max(0, min(65535, int((y * 65535) / max(1, self.screen_height))))
            inp.union.mi.dx = norm_x
            inp.union.mi.dy = norm_y
            inp.union.mi.dwFlags = MOUSEEVENTF_MOVE | MOUSEEVENTF_ABSOLUTE
        else:
            # Relative delta
            inp.union.mi.dx = max(-2000, min(2000, int(dx)))
            inp.union.mi.dy = max(-2000, min(2000, int(dy)))
            inp.union.mi.dwFlags = MOUSEEVENTF_MOVE

        return self._send_inputs([inp])

    def mouse_button(self, button: str = "left", action: str = "click", double: bool = False) -> bool:
        """Handles click, down, up, or double-click for mouse buttons."""
        down_flag = MOUSEEVENTF_LEFTDOWN
        up_flag = MOUSEEVENTF_LEFTUP

        if button.lower() == "right":
            down_flag = MOUSEEVENTF_RIGHTDOWN
            up_flag = MOUSEEVENTF_RIGHTUP
        elif button.lower() == "middle":
            down_flag = MOUSEEVENTF_MIDDLEDOWN
            up_flag = MOUSEEVENTF_MIDDLEUP

        inputs = []
        if action == "down":
            inp = INPUT(type=INPUT_MOUSE)
            inp.union.mi.dwFlags = down_flag
            inputs.append(inp)
        elif action == "up":
            inp = INPUT(type=INPUT_MOUSE)
            inp.union.mi.dwFlags = up_flag
            inputs.append(inp)
        else:  # click or double
            inp_down = INPUT(type=INPUT_MOUSE)
            inp_down.union.mi.dwFlags = down_flag
            inp_up = INPUT(type=INPUT_MOUSE)
            inp_up.union.mi.dwFlags = up_flag
            inputs.extend([inp_down, inp_up])

            if double:
                inp_down2 = INPUT(type=INPUT_MOUSE)
                inp_down2.union.mi.dwFlags = down_flag
                inp_up2 = INPUT(type=INPUT_MOUSE)
                inp_up2.union.mi.dwFlags = up_flag
                inputs.extend([inp_down2, inp_up2])

        return self._send_inputs(inputs)

    def mouse_scroll(self, delta_x: int = 0, delta_y: int = 0) -> bool:
        """Scrolls vertically and/or horizontally."""
        inputs = []
        if delta_y != 0:
            inp = INPUT(type=INPUT_MOUSE)
            inp.union.mi.dwFlags = MOUSEEVENTF_WHEEL
            inp.union.mi.mouseData = int(delta_y)
            inputs.append(inp)
        if delta_x != 0:
            inp = INPUT(type=INPUT_MOUSE)
            inp.union.mi.dwFlags = MOUSEEVENTF_HWHEEL
            inp.union.mi.mouseData = int(delta_x)
            inputs.append(inp)
        return self._send_inputs(inputs)

    def key_press(self, vk_code: int, modifiers: Optional[List[str]] = None) -> bool:
        """Sends key press with optional modifier keys (ctrl, alt, shift, win)."""
        inputs: List[INPUT] = []
        mod_vks = []

        if modifiers:
            for mod in modifiers:
                vk = VK_MAP.get(mod.lower())
                if vk:
                    mod_vks.append(vk)
                    inp = INPUT(type=INPUT_KEYBOARD)
                    inp.union.ki.wVk = vk
                    inputs.append(inp)

        # Target key down
        inp_down = INPUT(type=INPUT_KEYBOARD)
        inp_down.union.ki.wVk = vk_code
        inputs.append(inp_down)

        # Target key up
        inp_up = INPUT(type=INPUT_KEYBOARD)
        inp_up.union.ki.wVk = vk_code
        inp_up.union.ki.dwFlags = KEYEVENTF_KEYUP
        inputs.append(inp_up)

        # Modifiers up in reverse order
        for vk in reversed(mod_vks):
            inp_mod_up = INPUT(type=INPUT_KEYBOARD)
            inp_mod_up.union.ki.wVk = vk
            inp_mod_up.union.ki.dwFlags = KEYEVENTF_KEYUP
            inputs.append(inp_mod_up)

        return self._send_inputs(inputs)

    def type_text(self, text: str) -> bool:
        """Types unicode string using KEYEVENTF_UNICODE."""
        inputs = []
        for char in text:
            code = ord(char)
            inp_down = INPUT(type=INPUT_KEYBOARD)
            inp_down.union.ki.wScan = code
            inp_down.union.ki.dwFlags = KEYEVENTF_UNICODE

            inp_up = INPUT(type=INPUT_KEYBOARD)
            inp_up.union.ki.wScan = code
            inp_up.union.ki.dwFlags = KEYEVENTF_UNICODE | KEYEVENTF_KEYUP

            inputs.extend([inp_down, inp_up])

        return self._send_inputs(inputs)


input_service = InputManagerService()


# --- Command Handlers ---


def handle_mouse_move(payload: dict, client_ip: str, device: Any) -> dict:
    mode = payload.get("mode", "relative")
    if mode == "absolute":
        x = payload.get("x", 0)
        y = payload.get("y", 0)
        success = input_service.mouse_move(x=x, y=y)
    else:
        dx = payload.get("dx", 0)
        dy = payload.get("dy", 0)
        success = input_service.mouse_move(dx=dx, dy=dy)
    return {"executed": success}


def handle_mouse_click(payload: dict, client_ip: str, device: Any) -> dict:
    button = payload.get("button", "left")
    double = payload.get("double", False)
    success = input_service.mouse_button(button=button, action="click", double=double)
    return {"executed": success}


def handle_mouse_press(payload: dict, client_ip: str, device: Any) -> dict:
    button = payload.get("button", "left")
    success = input_service.mouse_button(button=button, action="down")
    return {"executed": success}


def handle_mouse_release(payload: dict, client_ip: str, device: Any) -> dict:
    button = payload.get("button", "left")
    success = input_service.mouse_button(button=button, action="up")
    return {"executed": success}


def handle_mouse_scroll(payload: dict, client_ip: str, device: Any) -> dict:
    delta_x = payload.get("delta_x", 0)
    delta_y = payload.get("delta_y", 0)
    success = input_service.mouse_scroll(delta_x=delta_x, delta_y=delta_y)
    return {"executed": success}


def handle_key_press(payload: dict, client_ip: str, device: Any) -> dict:
    vk_code = payload.get("vk_code")
    key_name = payload.get("key")
    if vk_code is None and key_name:
        vk_code = VK_MAP.get(key_name.lower())
    if vk_code is None:
        raise ValueError("Must provide 'vk_code' integer or recognized 'key' string.")

    modifiers = payload.get("modifiers", [])
    success = input_service.key_press(vk_code=int(vk_code), modifiers=modifiers)
    return {"executed": success}


def handle_type_text(payload: dict, client_ip: str, device: Any) -> dict:
    text = payload.get("text", "")
    if not text:
        return {"executed": True, "characters": 0}
    success = input_service.type_text(text)
    return {"executed": success, "characters": len(text)}
