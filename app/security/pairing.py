"""Pairing Service handling ephemeral PINs, QR tokens, and approval workflows."""

from datetime import datetime, timedelta, timezone
import json
import logging
import socket
from typing import Any, Dict, Optional, Tuple
import uuid

from app.config import settings
from app.database.database import db_manager
from app.database.models import PairingToken
from app.database.repositories.device_repo import DeviceRepository
from app.security.crypto import (
    generate_pairing_pin,
    generate_secure_token,
    hash_sha256,
)
from app.security.tls import tls_manager

logger = logging.getLogger(__name__)


def get_local_lan_ip() -> str:
    """Detects primary local LAN IP address."""
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        # Doesn't even need to be reachable
        s.connect(("8.8.8.8", 1))
        ip = s.getsockname()[0]
    except Exception:
        ip = "127.0.0.1"
    finally:
        s.close()
    return ip


class PairingService:
    """Manages PIN, token generation, QR code payload, and device pairing validation."""

    def __init__(self):
        self.pending_approvals: Dict[str, Dict[str, Any]] = {}

    def generate_pairing_session(self) -> Dict[str, Any]:
        """Creates an ephemeral pairing token and 6-digit PIN (valid for 180 seconds).

        Returns session dictionary with QR payload string.
        """
        token = generate_secure_token(32)
        token_hash = hash_sha256(token)
        pin = generate_pairing_pin()
        expires_at = datetime.now(timezone.utc) + timedelta(seconds=settings.pairing_timeout_seconds)
        token_id = str(uuid.uuid4())

        with db_manager.get_session() as session:
            db_token = PairingToken(
                token_id=token_id,
                token_hash=token_hash,
                pin_code=pin,
                expires_at=expires_at,
                is_used=False,
            )
            session.add(db_token)

        _, _, fingerprint = tls_manager.get_or_create_certificate()
        lan_ip = get_local_lan_ip()
        hostname = socket.gethostname()

        qr_data = {
            "v": settings.protocol_version,
            "host": lan_ip,
            "port": settings.port,
            "fps": fingerprint,
            "token": token,
            "pin": pin,
            "pc": hostname,
            "exp": expires_at.isoformat(),
        }

        return {
            "token_id": token_id,
            "token": token,
            "pin": pin,
            "expires_at": expires_at.isoformat(),
            "ttl_seconds": settings.pairing_timeout_seconds,
            "qr_payload": json.dumps(qr_data),
            "fingerprint": fingerprint,
            "lan_ip": lan_ip,
            "port": settings.port,
            "hostname": hostname,
        }

    def validate_pairing_credentials(self, raw_token: str, pin: str) -> Tuple[bool, Optional[str]]:
        """Validates that token and PIN match an unexpired, unused database record."""
        token_hash = hash_sha256(raw_token)
        now = datetime.now(timezone.utc)

        with db_manager.get_session() as session:
            record = (
                session.query(PairingToken)
                .filter(
                    PairingToken.token_hash == token_hash,
                    PairingToken.pin_code == pin,
                    PairingToken.is_used == False,
                )
                .first()
            )
            if not record:
                return False, "Invalid pairing token or PIN code."

            # Normalize record.expires_at to UTC timezone-aware for safe comparison
            exp = record.expires_at
            if exp.tzinfo is None:
                exp = exp.replace(tzinfo=timezone.utc)

            if exp <= now:
                return False, "Pairing token has expired. Please refresh the QR code on desktop."

            return True, None

    def register_pending_approval(
        self,
        token: str,
        pin: str,
        client_id: str,
        client_name: str,
        public_key_pem: str,
        client_ip: str,
    ) -> str:
        """Registers a verified pairing request awaiting desktop user visual approval."""
        approval_id = f"req-{uuid.uuid4().hex[:8]}"
        self.pending_approvals[approval_id] = {
            "token": token,
            "pin": pin,
            "client_id": client_id,
            "client_name": client_name,
            "public_key_pem": public_key_pem,
            "client_ip": client_ip,
            "requested_at": datetime.now(timezone.utc),
            "status": "pending",  # pending, approved, rejected
            "device_secret": None,
        }
        return approval_id

    def approve_pairing_request(
        self, approval_id: str, granted_permissions: Optional[list] = None
    ) -> Optional[str]:
        """User clicked 'Approve' on desktop UI. Creates device record and issues secret."""
        req = self.pending_approvals.get(approval_id)
        if not req or req["status"] != "pending":
            return None

        # Invalidate the token so it cannot be used again
        token_hash = hash_sha256(req["token"])
        with db_manager.get_session() as session:
            record = (
                session.query(PairingToken)
                .filter(PairingToken.token_hash == token_hash)
                .first()
            )
            if record:
                record.is_used = True

            # Generate permanent secret
            device_secret = generate_secure_token(32)
            secret_hash = hash_sha256(device_secret)

            perms = granted_permissions or [
                "system",
                "input",
                "files",
                "apps",
                "power",
                "media",
                "clipboard",
                "screen",
            ]

            repo = DeviceRepository(session)
            repo.create(
                device_id=req["client_id"],
                device_name=req["client_name"],
                public_key_pem=req["public_key_pem"],
                auth_token_hash=secret_hash,
                permissions_json=json.dumps(perms),
            )

        req["status"] = "approved"
        req["device_secret"] = device_secret
        logger.info("Device '%s' (%s) approved successfully.", req["client_name"], req["client_id"])
        return device_secret

    def reject_pairing_request(self, approval_id: str) -> bool:
        """User clicked 'Reject' on desktop UI."""
        req = self.pending_approvals.get(approval_id)
        if not req:
            return False
        req["status"] = "rejected"
        return True


pairing_service = PairingService()
