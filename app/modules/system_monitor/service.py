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
from app.security.pairing import get_local_lan_ip

logger = logging.getLogger(__name__)


def _read_registry_value(root_key: Any, subkey: str, value_name: str) -> str:
    if sys.platform != "win32":
        return ""
    try:
        import winreg
        with winreg.OpenKey(root_key, subkey) as key:
            val, _ = winreg.QueryValueEx(key, value_name)
            return str(val).strip()
    except Exception:
        return ""


def _detect_cpu_model() -> str:
    if sys.platform == "win32":
        import winreg
        name = _read_registry_value(
            winreg.HKEY_LOCAL_MACHINE,
            r"HARDWARE\DESCRIPTION\System\CentralProcessor\0",
            "ProcessorNameString",
        )
        if name:
            return name
    return "Windows x64 CPU"


def _detect_gpu_model() -> str:
    if sys.platform == "win32":
        import winreg
        for idx in ("0000", "0001", "0002"):
            name = _read_registry_value(
                winreg.HKEY_LOCAL_MACHINE,
                rf"SYSTEM\CurrentControlSet\Control\Class\{{4d36e968-e325-11ce-bfc1-08002be10318}}\{idx}",
                "DriverDesc",
            )
            if name and "basic display" not in name.lower():
                return name
    return "N/A"


def _detect_adapter_for_ip(lan_ip: str) -> str:
    try:
        addrs = psutil.net_if_addrs()
        stats = psutil.net_if_stats()
        for iface, iface_addrs in addrs.items():
            for a in iface_addrs:
                if a.address == lan_ip:
                    return iface
        for iface, st in stats.items():
            if st.isup and "loopback" not in iface.lower():
                return iface
    except Exception:
        pass
    return "Network Adapter"


def _check_internet_reachability() -> bool:
    """Quick non-DNS TCP reachability probe (1.1.1.1:443) with short timeout."""
    try:
        with socket.create_connection(("1.1.1.1", 443), timeout=0.6):
            return True
    except OSError:
        return False


class SystemMonitorService:
    """Collects real-time hardware and OS metrics without blocking the UI."""

    def __init__(self):
        self._last_net_io = psutil.net_io_counters()
        self._last_net_time = time.monotonic()
        self._boot_time = psutil.boot_time()
        self._is_monitoring = False
        self._monitor_task: Optional[asyncio.Task] = None
        self._cpu_model = _detect_cpu_model()
        self._gpu_model = _detect_gpu_model()
        self._last_net_probe_at = 0.0
        self._cached_internet: Optional[bool] = None

    def get_metrics_snapshot(self) -> Dict[str, Any]:
        """Gathers non-blocking instantaneous system metrics snapshot."""
        # 1. CPU metrics
        cpu_percent = psutil.cpu_percent(interval=None)
        cpu_count = psutil.cpu_count(logical=True) or 1
        try:
            freq = psutil.cpu_freq()
            cpu_freq_mhz = round(freq.current, 0) if freq and freq.current else 0.0
        except Exception:
            cpu_freq_mhz = 0.0

        # 2. RAM metrics
        mem = psutil.virtual_memory()
        ram_total_gb = round(mem.total / (1024**3), 2)
        ram_used_gb = round((mem.total - mem.available) / (1024**3), 2)
        ram_available_gb = round(mem.available / (1024**3), 2)
        ram_percent = mem.percent

        # 3. Primary Disk metrics
        try:
            disk = psutil.disk_usage("C:\\" if sys.platform == "win32" else "/")
            disk_total_gb = round(disk.total / (1024**3), 2)
            disk_used_gb = round(disk.used / (1024**3), 2)
            disk_free_gb = round(disk.free / (1024**3), 2)
            disk_percent = disk.percent
        except Exception:
            disk_total_gb = disk_used_gb = disk_free_gb = disk_percent = 0.0

        # 4. Network I/O delta & adapter info
        now = time.monotonic()
        time_delta = max(0.001, now - self._last_net_time)
        cur_net = psutil.net_io_counters()
        sent_kbps = round(((cur_net.bytes_sent - self._last_net_io.bytes_sent) / time_delta) / 1024, 1)
        recv_kbps = round(((cur_net.bytes_recv - self._last_net_io.bytes_recv) / time_delta) / 1024, 1)
        self._last_net_io = cur_net
        self._last_net_time = now

        lan_ip = get_local_lan_ip()
        net_adapter = _detect_adapter_for_ip(lan_ip)

        if now - self._last_net_probe_at >= 20.0:
            self._last_net_probe_at = now
            self._cached_internet = _check_internet_reachability()

        # 5. Battery info
        battery = psutil.sensors_battery()
        battery_percent = battery.percent if battery else None
        battery_charging = battery.power_plugged if battery else None
        battery_secs_left = (
            int(battery.secsleft)
            if battery and battery.secsleft not in (psutil.POWER_TIME_UNLIMITED, psutil.POWER_TIME_UNKNOWN, -1, -2)
            else None
        )

        # 6. Uptime & OS
        uptime_seconds = int(time.time() - self._boot_time)
        computer_name = socket.gethostname()
        if sys.platform == "win32":
            win_ver = sys.getwindowsversion()
            os_label = "Windows 11" if win_ver.build >= 22000 else f"Windows {win_ver.major}"
            os_version = f"{os_label} (Build {win_ver.build})"
        else:
            os_version = sys.platform

        snapshot = TelemetrySnapshot(
            cpu_percent=cpu_percent,
            cpu_count=cpu_count,
            cpu_model=self._cpu_model,
            cpu_freq_mhz=cpu_freq_mhz,
            ram_total_gb=ram_total_gb,
            ram_used_gb=ram_used_gb,
            ram_available_gb=ram_available_gb,
            ram_percent=ram_percent,
            disk_total_gb=disk_total_gb,
            disk_used_gb=disk_used_gb,
            disk_free_gb=disk_free_gb,
            disk_percent=disk_percent,
            gpu_model=self._gpu_model,
            net_sent_kbps=max(0.0, sent_kbps),
            net_recv_kbps=max(0.0, recv_kbps),
            net_adapter=net_adapter,
            lan_ip=lan_ip,
            internet_connected=self._cached_internet,
            battery_percent=battery_percent,
            battery_charging=battery_charging,
            battery_secs_left=battery_secs_left,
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
