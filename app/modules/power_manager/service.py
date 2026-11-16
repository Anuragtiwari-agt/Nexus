"""Power Management Service for Lock, Sleep, Restart, and Shutdown."""

import ctypes
from datetime import datetime, timedelta, timezone
import logging
import sys
import time
from typing import Any, Dict, Optional
import uuid

logger = logging.getLogger(__name__)


class PowerManagerService:
    """Manages workstation locking, sleep, and challenge-authenticated power cuts."""

    def __init__(self):
        self.is_windows = sys.platform == "win32"
        self._active_challenges: Dict[str, Dict[str, Any]] = {}

    def lock_workstation(self) -> bool:
        """Immediately locks the Windows workstation."""
        if not self.is_windows:
            logger.info("Non-Windows mock: LockWorkStation() called.")
            return True
        return bool(ctypes.windll.user32.LockWorkStation())

    def sleep_workstation(self) -> bool:
        """Puts Windows to sleep."""
        if not self.is_windows:
            logger.info("Non-Windows mock: SetSuspendState(0, 1, 0) called.")
            return True
        # SetSuspendState(Hibernate, ForceCritical, DisableWakeEvent)
        return bool(ctypes.windll.powrprof.SetSuspendState(0, 1, 0))

    def request_challenge_token(self, operation: str, ttl_seconds: int = 15) -> Dict[str, Any]:
        """Generates a short-lived single-use confirmation token for destructive operations."""
        token = uuid.uuid4().hex
        expires_at = time.monotonic() + ttl_seconds
        self._active_challenges[token] = {
            "operation": operation,
            "expires_at": expires_at,
        }
        return {
            "challenge_token": token,
            "operation": operation,
            "expires_in_seconds": ttl_seconds,
            "message": f"Confirmation required. Submit this token with power.confirm_{operation} within {ttl_seconds}s.",
        }

    def verify_and_consume_challenge(self, token: str, expected_op: str) -> bool:
        challenge = self._active_challenges.pop(token, None)
        if not challenge:
            return False
        if time.monotonic() > challenge["expires_at"]:
            return False
        return challenge["operation"] == expected_op

    def execute_shutdown(self, restart: bool = False) -> bool:
        """Executes system shutdown or restart."""
        if not self.is_windows:
            logger.info("Non-Windows mock: System %s initiated.", "restart" if restart else "shutdown")
            return True

        # In Windows, we can use InitiateSystemShutdownEx or subprocess shutdown /s /t 0
        import subprocess
        flag = "/r" if restart else "/s"
        try:
            subprocess.run(["shutdown", flag, "/t", "0", "/f"], check=True)
            return True
        except Exception as e:
            logger.error("Failed to execute shutdown command: %s", e)
            return False


power_service = PowerManagerService()


# --- Command Handlers ---


def handle_power_lock(payload: dict, client_ip: str, device: Any) -> dict:
    success = power_service.lock_workstation()
    return {"executed": success, "action": "lock"}


def handle_power_sleep(payload: dict, client_ip: str, device: Any) -> dict:
    success = power_service.sleep_workstation()
    return {"executed": success, "action": "sleep"}


def handle_request_shutdown_token(payload: dict, client_ip: str, device: Any) -> dict:
    return power_service.request_challenge_token("shutdown")


def handle_request_restart_token(payload: dict, client_ip: str, device: Any) -> dict:
    return power_service.request_challenge_token("restart")


def handle_confirm_shutdown(payload: dict, client_ip: str, device: Any) -> dict:
    token = payload.get("challenge_token")
    if not token or not power_service.verify_and_consume_challenge(token, "shutdown"):
        raise PermissionError("Invalid or expired shutdown confirmation challenge token.")

    # Check if mock or real
    is_dry_run = payload.get("dry_run", False)
    if is_dry_run:
        return {"executed": True, "dry_run": True, "action": "shutdown"}

    success = power_service.execute_shutdown(restart=False)
    return {"executed": success, "action": "shutdown"}


def handle_confirm_restart(payload: dict, client_ip: str, device: Any) -> dict:
    token = payload.get("challenge_token")
    if not token or not power_service.verify_and_consume_challenge(token, "restart"):
        raise PermissionError("Invalid or expired restart confirmation challenge token.")

    is_dry_run = payload.get("dry_run", False)
    if is_dry_run:
        return {"executed": True, "dry_run": True, "action": "restart"}

    success = power_service.execute_shutdown(restart=True)
    return {"executed": success, "action": "restart"}
