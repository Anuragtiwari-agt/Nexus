"""Central Command Dispatcher for routing protocol commands to registered services."""

import asyncio
from collections import OrderedDict
from datetime import datetime, timezone
import inspect
import logging
import time
from typing import Any, Callable, Coroutine, Dict, Optional, Tuple

from app.api.schemas.protocol import (
    CommandRequestEnvelope,
    CommandResponseEnvelope,
    ProtocolErrorDetail,
)
from app.database.database import db_manager
from app.database.models import PairedDevice
from app.database.repositories.device_repo import DeviceRepository
from app.security.audit import audit_logger
from app.security.rbac import gatekeeper
from app.security.rate_limiter import rate_limiter

logger = logging.getLogger(__name__)


class ReplayProtector:
    """Tracks seen request_ids to prevent replay attacks within a sliding time window."""

    def __init__(self, ttl_seconds: float = 60.0, max_entries: int = 10000):
        self.ttl = ttl_seconds
        self.max_entries = max_entries
        self.seen_requests: OrderedDict[str, float] = OrderedDict()

    def is_replay_and_record(self, request_id: str) -> bool:
        now = time.monotonic()

        # Evict expired entries
        while self.seen_requests:
            first_key, first_time = next(iter(self.seen_requests.items()))
            if now - first_time > self.ttl:
                self.seen_requests.popitem(last=False)
            else:
                break

        if request_id in self.seen_requests:
            return True

        # Evict oldest if reaching capacity
        if len(self.seen_requests) >= self.max_entries:
            self.seen_requests.popitem(last=False)

        self.seen_requests[request_id] = now
        return False


class CommandDispatcher:
    """Validates, authorizes, and dispatches JSON protocol commands to services."""

    def __init__(self):
        self._handlers: Dict[str, Callable[..., Any]] = {}
        self.replay_protector = ReplayProtector()

    def register_handler(self, action: str, handler: Callable[..., Any]) -> None:
        """Registers a handler function or coroutine for a specific action string."""
        self._handlers[action] = handler
        logger.debug("Registered handler for action: %s", action)

    def is_action_supported(self, action: str) -> bool:
        return action in self._handlers

    async def dispatch(
        self,
        envelope: CommandRequestEnvelope,
        client_ip: str,
        authenticated_device: Optional[PairedDevice] = None,
    ) -> CommandResponseEnvelope:
        """Dispatches an envelope through authentication, rate limiting, and execution."""
        request_id = envelope.request_id
        action = envelope.action

        # 1. Replay attack check
        if self.replay_protector.is_replay_and_record(request_id):
            audit_logger.log(
                category="SECURITY",
                action=action,
                status="DENIED",
                client_ip=client_ip,
                device_id=envelope.device_id,
                details={"reason": "Duplicate request_id (replay detected)"},
            )
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(
                    code="DUPLICATE_REQUEST_ID",
                    message="Duplicate request ID rejected by replay protector.",
                ),
            )

        # 2. Rate limiting check
        rate_key = envelope.device_id or client_ip
        if not rate_limiter.is_allowed(rate_key):
            audit_logger.log(
                category="SECURITY",
                action=action,
                status="DENIED",
                client_ip=client_ip,
                device_id=envelope.device_id,
                details={"reason": "Rate limit exceeded"},
            )
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(
                    code="RATE_LIMIT_EXCEEDED",
                    message="Client rate limit exceeded. Please throttle requests.",
                ),
            )

        # 3. RBAC authorization check
        if authenticated_device:
            if not gatekeeper.is_action_allowed(authenticated_device, action):
                audit_logger.log(
                    category="SECURITY",
                    action=action,
                    status="DENIED",
                    client_ip=client_ip,
                    device_id=envelope.device_id,
                    details={"reason": "Permission denied for action"},
                )
                return CommandResponseEnvelope(
                    protocol_version=envelope.protocol_version,
                    request_id=request_id,
                    status="error",
                    error=ProtocolErrorDetail(
                        code="PERMISSION_DENIED",
                        message=f"Device lacks permission for '{action}'.",
                    ),
                )
        elif action != "auth.handshake":
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(
                    code="UNAUTHENTICATED",
                    message="Session is unauthenticated. Complete auth.handshake first.",
                ),
            )

        # 4. Handler resolution
        handler = self._handlers.get(action)
        if not handler:
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(
                    code="ACTION_NOT_FOUND",
                    message=f"Action '{action}' is not supported by this agent.",
                ),
            )

        # 5. Handler execution
        try:
            if inspect.iscoroutinefunction(handler):
                result = await handler(envelope.payload, client_ip=client_ip, device=authenticated_device)
            else:
                result = await asyncio.to_thread(
                    handler, envelope.payload, client_ip=client_ip, device=authenticated_device
                )

            # Update device last_seen_at
            if authenticated_device:
                with db_manager.get_session() as session:
                    repo = DeviceRepository(session)
                    repo.update_last_seen(authenticated_device.device_id)

            audit_logger.log_command(
                action=action,
                status="SUCCESS",
                client_ip=client_ip,
                device_id=envelope.device_id,
            )

            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="success",
                data=result if isinstance(result, dict) else {"result": result},
            )
        except PermissionError as pe:
            audit_logger.log_command(
                action=action,
                status="DENIED",
                client_ip=client_ip,
                device_id=envelope.device_id,
                details={"error": str(pe)},
            )
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(code="PERMISSION_DENIED", message=str(pe)),
            )
        except ValueError as ve:
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(code="INVALID_ARGUMENT", message=str(ve)),
            )
        except Exception as e:
            logger.error("Unhandled error executing action '%s': %s", action, e, exc_info=True)
            audit_logger.log_command(
                action=action,
                status="FAILED",
                client_ip=client_ip,
                device_id=envelope.device_id,
                details={"error": str(e)},
            )
            return CommandResponseEnvelope(
                protocol_version=envelope.protocol_version,
                request_id=request_id,
                status="error",
                error=ProtocolErrorDetail(
                    code="INTERNAL_ERROR",
                    message=f"Execution error while processing '{action}': {str(e)}",
                ),
            )


command_dispatcher = CommandDispatcher()
