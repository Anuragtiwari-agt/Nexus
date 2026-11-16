"""Application and Window Management Service using Windows APIs."""

import ctypes
from ctypes import wintypes
import logging
import subprocess
import sys
from typing import Any, Dict, List, Optional
import psutil

logger = logging.getLogger(__name__)

# Window actions & Win32 constants
SW_HIDE = 0
SW_SHOWNORMAL = 1
SW_SHOWMINIMIZED = 2
SW_MAXIMIZE = 3
SW_SHOW = 5
SW_MINIMIZE = 6
SW_RESTORE = 9

WM_CLOSE = 0x0010

# Approved Applications Registry for safe remote launching
APPROVED_APPLICATIONS: Dict[str, Dict[str, str]] = {
    "notepad": {
        "name": "Notepad",
        "command": "notepad.exe",
        "description": "Windows Text Editor",
    },
    "calculator": {
        "name": "Calculator",
        "command": "calc.exe",
        "description": "Windows Calculator",
    },
    "paint": {
        "name": "Paint",
        "command": "mspaint.exe",
        "description": "Microsoft Paint",
    },
    "cmd": {
        "name": "Command Prompt",
        "command": "cmd.exe",
        "description": "Windows Command Prompt",
    },
    "taskmgr": {
        "name": "Task Manager",
        "command": "taskmgr.exe",
        "description": "Windows Task Manager",
    },
    "explorer": {
        "name": "File Explorer",
        "command": "explorer.exe",
        "description": "Windows Explorer",
    },
}


class AppManagerService:
    """Enumerates visible windows, controls window states, and launches approved apps."""

    def __init__(self):
        self.is_windows = sys.platform == "win32"
        self.user32 = ctypes.windll.user32 if self.is_windows else None

    def list_running_apps(self) -> List[Dict[str, Any]]:
        """Lists active top-level visible desktop windows."""
        if not self.is_windows or not self.user32:
            return [
                {
                    "hwnd": 1001,
                    "title": "Mock Application Window",
                    "process_name": "mock.exe",
                    "pid": 1234,
                    "memory_mb": 45.2,
                }
            ]

        results: List[Dict[str, Any]] = []

        # WNDENUMPROC callback
        WNDENUMPROC = ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HWND, wintypes.LPARAM)

        def enum_proc(hwnd, lparam):
            if not self.user32.IsWindowVisible(hwnd):
                return True

            length = self.user32.GetWindowTextLengthW(hwnd)
            if length == 0:
                return True

            buff = ctypes.create_unicode_buffer(length + 1)
            self.user32.GetWindowTextW(hwnd, buff, length + 1)
            title = buff.value.strip()

            if not title or title == "Program Manager":
                return True

            pid = wintypes.DWORD()
            self.user32.GetWindowThreadProcessId(hwnd, ctypes.byref(pid))

            process_name = "unknown"
            mem_mb = 0.0
            try:
                proc = psutil.Process(pid.value)
                process_name = proc.name()
                mem_mb = round(proc.memory_info().rss / (1024 * 1024), 1)
            except (psutil.NoSuchProcess, psutil.AccessDenied):
                pass

            results.append(
                {
                    "hwnd": int(hwnd),
                    "title": title,
                    "process_name": process_name,
                    "pid": pid.value,
                    "memory_mb": mem_mb,
                }
            )
            return True

        self.user32.EnumWindows(WNDENUMPROC(enum_proc), 0)
        return results

    def control_window(self, hwnd: int, action: str) -> bool:
        """Executes minimize, maximize, restore, or close on a window handle."""
        if not self.is_windows or not self.user32:
            logger.info("Non-Windows mock: control_window(%d, '%s')", hwnd, action)
            return True

        action = action.lower()
        if action == "minimize":
            return bool(self.user32.ShowWindow(hwnd, SW_MINIMIZE))
        elif action == "maximize":
            return bool(self.user32.ShowWindow(hwnd, SW_MAXIMIZE))
        elif action == "restore":
            return bool(self.user32.ShowWindow(hwnd, SW_RESTORE))
        elif action == "close":
            return bool(self.user32.PostMessageW(hwnd, WM_CLOSE, 0, 0))
        else:
            raise ValueError(f"Unknown window action: '{action}'. Use minimize, maximize, restore, or close.")

    def list_approved_apps(self) -> List[Dict[str, Any]]:
        return [
            {"id": app_id, "name": info["name"], "description": info["description"]}
            for app_id, info in APPROVED_APPLICATIONS.items()
        ]

    def launch_approved_app(self, app_id: str) -> Dict[str, Any]:
        """Safely launches an application from the approved registry."""
        app_info = APPROVED_APPLICATIONS.get(app_id.lower())
        if not app_info:
            raise PermissionError(
                f"Application '{app_id}' is not in the approved applications registry. Arbitrary execution is forbidden."
            )

        if not self.is_windows:
            return {"launched": True, "app_id": app_id, "pid": 9999}

        proc = subprocess.Popen(app_info["command"], shell=False)
        return {"launched": True, "app_id": app_id, "pid": proc.pid}


app_manager_service = AppManagerService()


# --- Command Handlers ---


def handle_app_list_running(payload: dict, client_ip: str, device: Any) -> dict:
    return {"apps": app_manager_service.list_running_apps()}


def handle_app_list_approved(payload: dict, client_ip: str, device: Any) -> dict:
    return {"approved_apps": app_manager_service.list_approved_apps()}


def handle_app_launch(payload: dict, client_ip: str, device: Any) -> dict:
    app_id = payload.get("app_id")
    if not app_id:
        raise ValueError("Must provide 'app_id'.")
    return app_manager_service.launch_approved_app(app_id)


def handle_app_window_action(payload: dict, client_ip: str, device: Any) -> dict:
    hwnd = payload.get("hwnd")
    action = payload.get("action")
    if hwnd is None or not action:
        raise ValueError("Must provide 'hwnd' integer and 'action' string.")
    success = app_manager_service.control_window(int(hwnd), str(action))
    return {"executed": success, "hwnd": hwnd, "action": action}
