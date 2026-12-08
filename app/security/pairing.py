"""Pairing Service handling ephemeral PINs, QR tokens, and approval workflows."""

from datetime import datetime, timedelta, timezone
import ipaddress
import json
import logging
import socket
import time
from typing import Any, Dict, List, Optional, Tuple
import uuid

from app.config import settings
from app.core.application_state import app_state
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


def get_all_local_ips() -> List[str]:
    """Returns non-loopback local IPv4 addresses sorted with private LAN subnets first."""
    ips: List[str] = []
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        try:
            s.connect(("8.8.8.8", 1))
            primary = s.getsockname()[0]
            if primary and not primary.startswith("127."):
                ips.append(primary)
        finally:
            s.close()
    except Exception:
        pass

    try:
        hostname = socket.gethostname()
        for candidate in socket.gethostbyname_ex(hostname)[2]:
            if candidate.startswith("127.") or candidate in ips:
                continue
            try:
                ip_obj = ipaddress.ip_address(candidate)
                if isinstance(ip_obj, ipaddress.IPv4Address):
                    ips.append(candidate)
            except ValueError:
                pass
    except Exception:
        pass

    # Prefer typical Wi-Fi/LAN RFC-1918 addresses (192.168.*, 10.*) over link-local / virtual ranges
    def _rank(ip: str) -> Tuple[int, str]:
        if ip.startswith("192.168."):
            return (0, ip)
        if ip.startswith("10."):
            return (1, ip)
        if ip.startswith("169.254."):
            return (3, ip)
        return (2, ip)

    ips.sort(key=_rank)
    return ips or ["127.0.0.1"]


def get_local_lan_ip() -> str:
    """Detects primary local LAN IP address."""
    return get_all_local_ips()[0]


class PairingService:
    """Manages PIN, token generation, QR code payload, and device pairing validation."""

    MAX_FAILED_ATTEMPTS_PER_WINDOW = 5
    FAILURE_WINDOW_SECONDS = 180.0

    def __init__(self):
        self.pending_approvals: Dict[str, Dict[str, Any]] = {}
        self._failed_attempts: Dict[str, List[float]] = {}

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

    def _is_ip_rate_limited(self, client_ip: str) -> bool:
        now_mono = time.monotonic()
        recent = [
            ts for ts in self._failed_attempts.get(client_ip, [])
            if now_mono - ts < self.FAILURE_WINDOW_SECONDS
        ]
        self._failed_attempts[client_ip] = recent
        return len(recent) >= self.MAX_FAILED_ATTEMPTS_PER_WINDOW

    def _record_failure(self, client_ip: str) -> None:
        now_mono = time.monotonic()
        recent = [
            ts for ts in self._failed_attempts.get(client_ip, [])
            if now_mono - ts < self.FAILURE_WINDOW_SECONDS
        ]
        recent.append(now_mono)
        self._failed_attempts[client_ip] = recent

    def _clear_failures(self, client_ip: str) -> None:
        self._failed_attempts.pop(client_ip, None)

    def resolve_pairing_credentials(
        self,
        raw_token: Optional[str],
        pin: str,
        client_ip: str = "unknown",
    ) -> Tuple[bool, Optional[str], Optional[str]]:
        """Validates QR token+PIN or PIN-only pairing and returns (valid, error_msg, matched_token_hash)."""
        clean_pin = (pin or "").strip()
        clean_token = (raw_token or "").strip()

        if self._is_ip_rate_limited(client_ip):
            return (
                False,
                "Too many failed pairing attempts. Please wait 3 minutes or refresh the QR/PIN on desktop.",
                None,
            )

        if len(clean_pin) != 6 or not clean_pin.isdigit():
            self._record_failure(client_ip)
            return False, "PIN must be a 6-digit number.", None

        now = datetime.now(timezone.utc)
        with db_manager.get_session() as session:
            query = session.query(PairingToken).filter(
                PairingToken.pin_code == clean_pin,
                PairingToken.is_used == False,
            )
            if clean_token:
                token_hash = hash_sha256(clean_token)
                record = query.filter(PairingToken.token_hash == token_hash).first()
            else:
                record = query.order_by(PairingToken.expires_at.desc()).first()

            if not record:
                self._record_failure(client_ip)
                return False, "Invalid pairing token or PIN code.", None

            # Normalize record.expires_at to UTC timezone-aware for safe comparison
            exp = record.expires_at
            if exp.tzinfo is None:
                exp = exp.replace(tzinfo=timezone.utc)

            if exp <= now:
                return False, "Pairing token has expired. Please refresh the QR code on desktop.", None

            self._clear_failures(client_ip)
            return True, None, record.token_hash

    def validate_pairing_credentials(
        self,
        raw_token: Optional[str],
        pin: str,
        client_ip: str = "unknown",
    ) -> Tuple[bool, Optional[str]]:
        """Validates that token (if provided) and PIN match an unexpired, unused database record."""
        valid, error_msg, _ = self.resolve_pairing_credentials(raw_token, pin, client_ip=client_ip)
        return valid, error_msg

    def register_pending_approval(
        self,
        token: Optional[str],
        pin: str,
        client_id: str,
        client_name: str,
        public_key_pem: str,
        client_ip: str,
        token_hash: Optional[str] = None,
    ) -> str:
        """Registers a verified pairing request awaiting desktop user visual approval."""
        approval_id = f"req-{uuid.uuid4().hex[:8]}"
        resolved_hash = token_hash or (hash_sha256(token) if token else "")
        self.pending_approvals[approval_id] = {
            "token": token or "",
            "token_hash": resolved_hash,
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
        token_hash = req.get("token_hash") or (hash_sha256(req["token"]) if req.get("token") else "")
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
            session.flush()
            app_state.update_paired_count(len(repo.list_all()))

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
