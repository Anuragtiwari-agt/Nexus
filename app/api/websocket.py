"""WebSocket Connection Manager and real-time control gateway."""

import asyncio
from datetime import datetime, timezone
import json
import logging
from typing import Any, Dict, Optional, Set
from fastapi import WebSocket, WebSocketDisconnect
from pydantic import ValidationError

from app.api.schemas.protocol import (
    CommandRequestEnvelope,
    CommandResponseEnvelope,
    ProtocolErrorDetail,
    ProtocolEventEnvelope,
)
from app.config import settings
from app.core.application_state import app_state
from app.database.database import db_manager
from app.database.models import PairedDevice
from app.database.repositories.device_repo import DeviceRepository
from app.database.repositories.session_repo import SessionRepository
from app.security.audit import audit_logger
from app.security.crypto import hash_sha256

logger = logging.getLogger(__name__)


class WebSocketConnectionManager:
    """Manages active WebSocket sessions, authentication handshakes, and broadcasts."""

    def __init__(self):
        self.active_connections: Dict[WebSocket, Dict[str, Any]] = {}
        self.telemetry_subscribers: Set[WebSocket] = set()
        self._lock = asyncio.Lock()

    async def connect(self, websocket: WebSocket) -> None:
        await websocket.accept()
        async with self._lock:
            self.active_connections[websocket] = {
                "device_id": None,
                "session_id": None,
                "device": None,
                "authenticated": False,
                "last_heartbeat": asyncio.get_event_loop().time(),
                "client_ip": websocket.client.host if websocket.client else "unknown",
            }
        app_state.update_sessions_count(len(self.active_connections))
        logger.info("New WebSocket connection accepted from %s", websocket.client)

    async def disconnect(self, websocket: WebSocket) -> None:
        async with self._lock:
            conn_info = self.active_connections.pop(websocket, None)
            self.telemetry_subscribers.discard(websocket)

        if conn_info and conn_info.get("session_id"):
            session_id = conn_info["session_id"]
            try:
                with db_manager.get_session() as db_session:
                    repo = SessionRepository(db_session)
                    repo.close(session_id)
            except Exception as e:
                logger.error("Failed to close session %s in db: %s", session_id, e)

        app_state.update_sessions_count(len(self.active_connections))
        logger.info("WebSocket disconnected.")

    async def handle_handshake(
        self, websocket: WebSocket, envelope: CommandRequestEnvelope
    ) -> CommandResponseEnvelope:
        """Processes the mandatory initial auth.handshake command."""
        client_ip = websocket.client.host if websocket.client else "unknown"
        device_id = envelope.device_id
        payload = envelope.payload
        auth_token = payload.get("auth_token", "")

        with db_manager.get_session() as db_session:
            repo = DeviceRepository(db_session)
            device = repo.get_by_id(device_id)

            if not device:
                audit_logger.log_auth_failure(client_ip, device_id, "Device not found / unapproved")
                return CommandResponseEnvelope(
                    protocol_version=envelope.protocol_version,
                    request_id=envelope.request_id,
                    status="error",
                    error=ProtocolErrorDetail(
                        code="UNAUTHORIZED",
                        message="Device is not recognized or not paired.",
                    ),
                )

            if device.is_blocked:
                audit_logger.log_auth_failure(client_ip, device_id, "Device is revoked")
                return CommandResponseEnvelope(
                    protocol_version=envelope.protocol_version,
                    request_id=envelope.request_id,
                    status="error",
                    error=ProtocolErrorDetail(
                        code="DEVICE_REVOKED",
                        message="This device has been revoked by the desktop administrator.",
                    ),
                )

            # Validate auth_token hash
            provided_hash = hash_sha256(auth_token)
            if provided_hash != device.auth_token_hash:
                audit_logger.log_auth_failure(client_ip, device_id, "Invalid device secret token")
                return CommandResponseEnvelope(
                    protocol_version=envelope.protocol_version,
                    request_id=envelope.request_id,
                    status="error",
                    error=ProtocolErrorDetail(
                        code="INVALID_CREDENTIALS",
                        message="Authentication token verification failed.",
                    ),
                )

            # Clean up any lingering stale sockets from the same device_id before creating the new session
            stale_sockets = [
                ws for ws, info in self.active_connections.items()
                if ws is not websocket and info.get("device_id") == device_id
            ]
            for stale_ws in stale_sockets:
                logger.info("Replacing stale session for device %s.", device_id)
                stale_info = self.active_connections.pop(stale_ws, None)
                self.telemetry_subscribers.discard(stale_ws)
                if stale_info and stale_info.get("session_id"):
                    try:
                        SessionRepository(db_session).close(stale_info["session_id"])
                    except Exception:
                        pass
                try:
                    await stale_ws.close(code=4000, reason="Replaced by newer session")
                except Exception:
                    pass

            # Register session in DB
            import uuid
            session_id = str(uuid.uuid4())
            sess_repo = SessionRepository(db_session)
            sess_repo.create(session_id, device_id, client_ip)

            async with self._lock:
                if websocket in self.active_connections:
                    self.active_connections[websocket].update(
                        {
                            "device_id": device_id,
                            "session_id": session_id,
                            "device": device,
                            "authenticated": True,
                            "client_ip": client_ip,
                        }
                    )

            audit_logger.log_auth_success(client_ip, device_id, device.device_name)

            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=envelope.request_id,
                status="success",
                data={
                    "session_id": session_id,
                    "device_name": device.device_name,
                    "permissions": device.get_permissions(),
                    "server_time": datetime.now(timezone.utc).isoformat(),
                },
            )

    async def broadcast_event(self, event_envelope: ProtocolEventEnvelope) -> None:
        """Sends an event envelope to all active subscribers."""
        msg_text = event_envelope.model_dump_json()
        dead_connections = []
        for ws in list(self.telemetry_subscribers):
            try:
                await ws.send_text(msg_text)
            except Exception:
                dead_connections.append(ws)

        for ws in dead_connections:
            self.telemetry_subscribers.discard(ws)

    async def send_response(self, websocket: WebSocket, response: CommandResponseEnvelope) -> None:
        await websocket.send_text(response.model_dump_json())


connection_manager = WebSocketConnectionManager()
