"""Audit logging service for security, authentication, and command events."""

import logging
from typing import Any, Dict, Optional
from app.database.database import db_manager
from app.database.repositories.audit_repo import AuditRepository

logger = logging.getLogger(__name__)


class AuditLogger:
    """Centralized service for immutable security and audit logging."""

    @staticmethod
    def log(
        category: str,
        action: str,
        status: str,
        client_ip: str,
        device_id: Optional[str] = None,
        details: Optional[Dict[str, Any]] = None,
    ) -> None:
        try:
            with db_manager.get_session() as session:
                repo = AuditRepository(session)
                repo.log(
                    category=category,
                    action=action,
                    status=status,
                    client_ip=client_ip,
                    device_id=device_id,
                    details=details,
                )
            logger.info(
                "AUDIT [%s] %s -> %s (Device: %s, IP: %s)",
                category,
                action,
                status,
                device_id or "unauthenticated",
                client_ip,
            )
        except Exception as e:
            logger.error("Failed to write audit log entry: %s", e)

    @classmethod
    def log_auth_success(cls, client_ip: str, device_id: str, client_name: str) -> None:
        cls.log(
            category="AUTH",
            action="auth.handshake",
            status="SUCCESS",
            client_ip=client_ip,
            device_id=device_id,
            details={"client_name": client_name},
        )

    @classmethod
    def log_auth_failure(cls, client_ip: str, device_id: Optional[str], reason: str) -> None:
        cls.log(
            category="AUTH",
            action="auth.handshake",
            status="FAILED",
            client_ip=client_ip,
            device_id=device_id,
            details={"reason": reason},
        )

    @classmethod
    def log_command(
        cls,
        action: str,
        status: str,
        client_ip: str,
        device_id: str,
        details: Optional[Dict[str, Any]] = None,
    ) -> None:
        category = action.split(".")[0].upper() if "." in action else "GENERAL"
        cls.log(
            category=category,
            action=action,
            status=status,
            client_ip=client_ip,
            device_id=device_id,
            details=details,
        )


audit_logger = AuditLogger()
