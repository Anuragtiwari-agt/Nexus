"""Application state management for NEXUS Remote."""

from dataclasses import dataclass, field
from datetime import datetime, timezone
import threading
from typing import Any, Dict, Optional


@dataclass
class TelemetrySnapshot:
    cpu_percent: float = 0.0
    cpu_count: int = 1
    ram_total_gb: float = 0.0
    ram_used_gb: float = 0.0
    ram_percent: float = 0.0
    disk_total_gb: float = 0.0
    disk_used_gb: float = 0.0
    disk_percent: float = 0.0
    net_sent_kbps: float = 0.0
    net_recv_kbps: float = 0.0
    battery_percent: Optional[float] = None
    battery_charging: Optional[bool] = None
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

    def get_telemetry_dict(self) -> Dict[str, Any]:
        with self._lock:
            t = self.latest_telemetry
            return {
                "cpu_percent": t.cpu_percent,
                "cpu_count": t.cpu_count,
                "ram_total_gb": t.ram_total_gb,
                "ram_used_gb": t.ram_used_gb,
                "ram_percent": t.ram_percent,
                "disk_total_gb": t.disk_total_gb,
                "disk_used_gb": t.disk_used_gb,
                "disk_percent": t.disk_percent,
                "net_sent_kbps": t.net_sent_kbps,
                "net_recv_kbps": t.net_recv_kbps,
                "battery_percent": t.battery_percent,
                "battery_charging": t.battery_charging,
                "uptime_seconds": t.uptime_seconds,
                "computer_name": t.computer_name,
                "os_version": t.os_version,
                "timestamp": t.timestamp or datetime.now(timezone.utc).isoformat(),
            }


app_state = ApplicationState()
