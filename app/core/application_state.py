"""Application state management for NEXUS Remote."""

from dataclasses import dataclass
from datetime import datetime, timezone
import threading
import uuid
from typing import Any, Dict, List, Optional


@dataclass
class TelemetrySnapshot:
    cpu_percent: float = 0.0
    cpu_count: int = 1
    cpu_model: str = ""
    cpu_freq_mhz: float = 0.0
    ram_total_gb: float = 0.0
    ram_used_gb: float = 0.0
    ram_available_gb: float = 0.0
    ram_percent: float = 0.0
    disk_total_gb: float = 0.0
    disk_used_gb: float = 0.0
    disk_free_gb: float = 0.0
    disk_percent: float = 0.0
    gpu_model: str = ""
    net_sent_kbps: float = 0.0
    net_recv_kbps: float = 0.0
    net_adapter: str = ""
    lan_ip: str = ""
    internet_connected: Optional[bool] = None
    battery_percent: Optional[float] = None
    battery_charging: Optional[bool] = None
    battery_secs_left: Optional[int] = None
    uptime_seconds: int = 0
    computer_name: str = ""
    os_version: str = ""
    timestamp: str = ""


class ApplicationState:
    """Thread-safe global state for the desktop agent."""

    def __init__(self):
        self._lock = threading.Lock()
        self.server_running: bool = False
        self.server_host: str = "0.0.0.0"
        self.server_port: int = 8443
        self.tls_fingerprint: str = ""
        self.active_sessions_count: int = 0
        self.paired_devices_count: int = 0
        self.emergency_cutoff_active: bool = False
        self.latest_telemetry: TelemetrySnapshot = TelemetrySnapshot()

        self._active_sessions: Dict[str, Dict[str, Any]] = {}
        self._transfers: Dict[str, Dict[str, Any]] = {}
        self._notifications: List[Dict[str, Any]] = []
        self.screen_stream_config: Dict[str, Any] = {
            "enabled": True,
            "monitor_index": 0,
            "resolution": "1280x720",
            "fps": 10,
            "quality": 70,
            "last_capture_at": "",
            "last_size_bytes": 0,
        }

    def set_server_running(self, running: bool, host: str = "", port: int = 8443, fingerprint: str = "") -> None:
        with self._lock:
            self.server_running = running
            if host:
                self.server_host = host
            self.server_port = port
            if fingerprint:
                self.tls_fingerprint = fingerprint

    def update_sessions_count(self, count: int) -> None:
        with self._lock:
            self.active_sessions_count = count

    def update_paired_count(self, count: int) -> None:
        with self._lock:
            self.paired_devices_count = count

    def set_emergency_cutoff(self, active: bool) -> None:
        with self._lock:
            self.emergency_cutoff_active = active

    def update_telemetry(self, snapshot: TelemetrySnapshot) -> None:
        with self._lock:
            self.latest_telemetry = snapshot

    def upsert_session(
        self,
        session_id: str,
        device_id: str,
        device_name: str,
        client_ip: str,
        permissions: List[str],
        connection_type: str = "Local Wi-Fi (LAN)",
    ) -> None:
        with self._lock:
            self._active_sessions[session_id] = {
                "session_id": session_id,
                "device_id": device_id,
                "device_name": device_name,
                "client_ip": client_ip,
                "permissions": list(permissions),
                "connection_type": connection_type,
                "connected_at": datetime.now(timezone.utc),
                "status": "Authenticated",
            }
            self.active_sessions_count = len(self._active_sessions)

    def remove_session(self, session_id: str) -> None:
        with self._lock:
            self._active_sessions.pop(session_id, None)
            self.active_sessions_count = len(self._active_sessions)

    def get_active_sessions(self) -> List[Dict[str, Any]]:
        with self._lock:
            return [dict(item) for item in self._active_sessions.values()]

    def record_transfer(
        self,
        direction: str,
        filename: str,
        path: str,
        total_bytes: int,
        transferred_bytes: int,
        status: str,
        transfer_id: Optional[str] = None,
        speed_kbps: float = 0.0,
        error: Optional[str] = None,
    ) -> str:
        tid = transfer_id or str(uuid.uuid4())
        with self._lock:
            self._transfers[tid] = {
                "id": tid,
                "direction": direction,
                "filename": filename,
                "path": path,
                "total_bytes": max(0, total_bytes),
                "transferred_bytes": max(0, transferred_bytes),
                "status": status,
                "speed_kbps": round(speed_kbps, 1),
                "error": error,
                "updated_at": datetime.now(timezone.utc),
            }
            if len(self._transfers) > 100:
                oldest_key = next(iter(self._transfers))
                self._transfers.pop(oldest_key, None)
        return tid

    def get_transfers(self) -> List[Dict[str, Any]]:
        with self._lock:
            items = list(self._transfers.values())
            items.sort(key=lambda x: x["updated_at"], reverse=True)
            return [dict(x) for x in items]

    def update_screen_config(self, **kwargs: Any) -> None:
        with self._lock:
            self.screen_stream_config.update(kwargs)

    def get_screen_config(self) -> Dict[str, Any]:
        with self._lock:
            return dict(self.screen_stream_config)

    def add_notification(self, title: str, message: str, level: str = "info") -> None:
        with self._lock:
            self._notifications.insert(
                0,
                {
                    "id": str(uuid.uuid4()),
                    "title": title,
                    "message": message,
                    "level": level,
                    "timestamp": datetime.now(timezone.utc),
                },
            )
            del self._notifications[50:]

    def get_notifications(self) -> List[Dict[str, Any]]:
        with self._lock:
            return [dict(n) for n in self._notifications]

    def clear_notifications(self) -> None:
        with self._lock:
            self._notifications.clear()

    def get_telemetry_dict(self) -> Dict[str, Any]:
        with self._lock:
            t = self.latest_telemetry
            return {
                "cpu_percent": t.cpu_percent,
                "cpu_count": t.cpu_count,
                "cpu_model": t.cpu_model,
                "cpu_freq_mhz": t.cpu_freq_mhz,
                "ram_total_gb": t.ram_total_gb,
                "ram_used_gb": t.ram_used_gb,
                "ram_available_gb": t.ram_available_gb,
                "ram_percent": t.ram_percent,
                "disk_total_gb": t.disk_total_gb,
                "disk_used_gb": t.disk_used_gb,
                "disk_free_gb": t.disk_free_gb,
                "disk_percent": t.disk_percent,
                "gpu_model": t.gpu_model,
                "net_sent_kbps": t.net_sent_kbps,
                "net_recv_kbps": t.net_recv_kbps,
                "net_adapter": t.net_adapter,
                "lan_ip": t.lan_ip,
                "internet_connected": t.internet_connected,
                "battery_percent": t.battery_percent,
                "battery_charging": t.battery_charging,
                "battery_secs_left": t.battery_secs_left,
                "uptime_seconds": t.uptime_seconds,
                "computer_name": t.computer_name,
                "os_version": t.os_version,
                "timestamp": t.timestamp or datetime.now(timezone.utc).isoformat(),
            }


app_state = ApplicationState()
