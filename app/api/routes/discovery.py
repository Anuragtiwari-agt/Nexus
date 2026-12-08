"""Discovery endpoints for advertising agent capabilities."""

import socket
import sys
from fastapi import APIRouter
from app.config import settings
from app.core.application_state import app_state
from app.security.pairing import get_all_local_ips, get_local_lan_ip
from app.security.tls import tls_manager

router = APIRouter(prefix="/api/v1/discovery", tags=["Discovery"])


@router.get("/info")
async def get_discovery_info():
    """Returns host agent details, TLS certificate fingerprint, and pairing readiness."""
    _, _, fingerprint = tls_manager.get_or_create_certificate()
    lan_ip = get_local_lan_ip()
    hostname = socket.gethostname()

    return {
        "status": "success",
        "data": {
            "agent_name": settings.app_name,
            "version": settings.version,
            "protocol_version": settings.protocol_version,
            "hostname": hostname,
            "os": f"Windows {sys.getwindowsversion().major} (Build {sys.getwindowsversion().build})",
            "lan_ip": lan_ip,
            "all_lan_ips": get_all_local_ips(),
            "port": settings.port,
            "tls_fingerprint_sha256": fingerprint,
            "pairing_mode_active": True,
            "active_sessions": app_state.active_sessions_count,
        },
    }
