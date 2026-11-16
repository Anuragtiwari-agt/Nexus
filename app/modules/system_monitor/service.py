"""System Monitoring Service using psutil and Windows APIs."""

import asyncio
from datetime import datetime, timezone
import logging
import socket
import sys
import time
from typing import Any, Dict, Optional
import psutil

from app.api.schemas.protocol import ProtocolEventEnvelope
from app.api.websocket import connection_manager
from app.core.application_state import app_state, TelemetrySnapshot

logger = logging.getLogger(__name__)


class SystemMonitorService:
    """Collects real-time hardware and OS metrics without blocking the UI."""

    def __init__(self):
        self._last_net_io = psutil.net_io_counters()
        self._last_net_time = time.monotonic()
        self._boot_time = psutil.boot_time()
        self._is_monitoring = False
        self._monitor_task: Optional[asyncio.Task] = None

    def get_metrics_snapshot(self) -> Dict[str, Any]:
        """Gathers non-blocking instantaneous system metrics snapshot."""
        # 1. CPU metrics
        cpu_percent = psutil.cpu_percent(interval=None)
        cpu_count = psutil.cpu_count(logical=True) or 1

        # 2. RAM metrics
        mem = psutil.virtual_memory()
        ram_total_gb = round(mem.total / (1024**3), 2)
        ram_used_gb = round((mem.total - mem.available) / (1024**3), 2)
        ram_percent = mem.percent

        # 3. Primary Disk metrics
        try:
            disk = psutil.disk_usage("C:\\" if sys.platform == "win32" else "/")
            disk_total_gb = round(disk.total / (1024**3), 2)
            disk_used_gb = round(disk.used / (1024**3), 2)
            disk_percent = disk.percent
        except Exception:
            disk_total_gb = disk_used_gb = disk_percent = 0.0

        # 4. Network I/O delta
        now = time.monotonic()
        time_delta = max(0.001, now - self._last_net_time)
        cur_net = psutil.net_io_counters()
        sent_kbps = round(((cur_net.bytes_sent - self._last_net_io.bytes_sent) / time_delta) / 1024, 1)
        recv_kbps = round(((cur_net.bytes_recv - self._last_net_io.bytes_recv) / time_delta) / 1024, 1)
        self._last_net_io = cur_net
        self._last_net_time = now

        # 5. Battery info
        battery = psutil.sensors_battery()
        battery_percent = battery.percent if battery else None
        battery_charging = battery.power_plugged if battery else None

        # 6. Uptime & OS
        uptime_seconds = int(time.time() - self._boot_time)
        computer_name = socket.gethostname()
        if sys.platform == "win32":
            win_ver = sys.getwindowsversion()
            os_version = f"Windows {win_ver.major} Build {win_ver.build}"
        else:
            os_version = sys.platform

        snapshot = TelemetrySnapshot(
            cpu_percent=cpu_percent,
            cpu_count=cpu_count,
            ram_total_gb=ram_total_gb,
            ram_used_gb=ram_used_gb,
            ram_percent=ram_percent,
            disk_total_gb=disk_total_gb,
            disk_used_gb=disk_used_gb,
            disk_percent=disk_percent,
            net_sent_kbps=max(0.0, sent_kbps),
            net_recv_kbps=max(0.0, recv_kbps),
            battery_percent=battery_percent,
            battery_charging=battery_charging,
            uptime_seconds=uptime_seconds,
            computer_name=computer_name,
            os_version=os_version,
            timestamp=datetime.now(timezone.utc).isoformat(),
        )

        app_state.update_telemetry(snapshot)
        return app_state.get_telemetry_dict()

    async def start_telemetry_loop(self) -> None:
        """Background coroutine that polls metrics at 1Hz and streams to subscribers."""
        self._is_monitoring = True
        logger.info("Starting background telemetry loop (1Hz)...")

        while self._is_monitoring:
            try:
                metrics = await asyncio.to_thread(self.get_metrics_snapshot)
                if connection_manager.telemetry_subscribers:
                    event = ProtocolEventEnvelope(
                        protocol_version="1.0",
                        message_type="event",
                        event_type="telemetry.update",
                        data=metrics,
                    )
                    await connection_manager.broadcast_event(event)
            except Exception as e:
                logger.error("Error in telemetry monitoring loop: %s", e)

            await asyncio.sleep(1.0)

    def stop_telemetry_loop(self) -> None:
        self._is_monitoring = False


system_monitor_service = SystemMonitorService()


# Command Handler registration
def handle_get_metrics(payload: dict, client_ip: str, device: Any) -> dict:
    return system_monitor_service.get_metrics_snapshot()
