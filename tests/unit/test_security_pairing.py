"""Unit tests for pairing credentials, PIN generation, and approval workflows."""

from datetime import datetime, timedelta, timezone
import json
import pytest

from app.security.crypto import generate_pairing_pin, generate_secure_token, hash_sha256
from app.security.pairing import pairing_service
from app.database.database import db_manager
from app.database.models import PairingToken


def test_generate_pairing_pin_format():
    """PIN must always be exactly 6 decimal digits."""
    for _ in range(50):
        pin = generate_pairing_pin()
        assert len(pin) == 6
        assert pin.isdigit()


def test_generate_pairing_session_structure():
    """Pairing session must include token, pin, qr_payload, and unexpired TTL."""
    session = pairing_service.generate_pairing_session()
    assert "token" in session
    assert "pin" in session
    assert "qr_payload" in session
    assert len(session["pin"]) == 6

    qr_data = json.loads(session["qr_payload"])
    assert qr_data["v"] == "1.0"
    assert qr_data["pin"] == session["pin"]
    assert qr_data["token"] == session["token"]
    assert "fps" in qr_data
    assert "host" in qr_data


def test_pairing_validation_success():
    """Freshly generated token and PIN must validate successfully."""
    session = pairing_service.generate_pairing_session()
    valid, err = pairing_service.validate_pairing_credentials(session["token"], session["pin"])
    assert valid is True
    assert err is None


def test_pairing_validation_invalid_pin():
    """Incorrect PIN must fail validation."""
    session = pairing_service.generate_pairing_session()
    wrong_pin = "000000" if session["pin"] != "000000" else "111111"
    valid, err = pairing_service.validate_pairing_credentials(session["token"], wrong_pin)
    assert valid is False
    assert "Invalid" in err


def test_pairing_validation_expired_token():
    """Expired token must be rejected."""
    token = generate_secure_token(32)
    token_hash = hash_sha256(token)
    pin = "123456"
    past_expiry = datetime.now(timezone.utc) - timedelta(seconds=10)

    import uuid
    token_id = f"expired-{uuid.uuid4().hex}"
    with db_manager.get_session() as db_session:
        db_token = PairingToken(
            token_id=token_id,
            token_hash=token_hash,
            pin_code=pin,
            expires_at=past_expiry,
            is_used=False,
        )
        db_session.add(db_token)

    valid, err = pairing_service.validate_pairing_credentials(token, pin)
    assert valid is False
    assert "expired" in err.lower()


def test_pairing_approval_lifecycle():
    """Device registration, approval by user, secret issuance, and single-use invalidation."""
    session_info = pairing_service.generate_pairing_session()

    approval_id = pairing_service.register_pending_approval(
        token=session_info["token"],
        pin=session_info["pin"],
        client_id="mobile-pixel-99",
        client_name="Test Phone",
        public_key_pem="MOCK_PEM",
        client_ip="192.168.1.50",
    )
    assert approval_id in pairing_service.pending_approvals
    assert pairing_service.pending_approvals[approval_id]["status"] == "pending"

    # User approves
    secret = pairing_service.approve_pairing_request(approval_id)
    assert secret is not None
    assert len(secret) >= 32
    assert pairing_service.pending_approvals[approval_id]["status"] == "approved"

    # Once approved, token cannot be reused
    valid, err = pairing_service.validate_pairing_credentials(session_info["token"], session_info["pin"])
    assert valid is False


def test_pin_only_pairing_and_bruteforce_lockout():
    """PIN-only pairing succeeds without raw token, invalidates on approval, and locks after 5 failed guesses."""
    pairing_service._failed_attempts.clear()
    session_info = pairing_service.generate_pairing_session()

    valid, err, matched_hash = pairing_service.resolve_pairing_credentials(
        None, session_info["pin"], client_ip="10.0.0.55"
    )
    assert valid is True
    assert err is None
    assert matched_hash

    approval_id = pairing_service.register_pending_approval(
        token=None,
        pin=session_info["pin"],
        client_id="mobile-pin-only-1",
        client_name="PIN Phone",
        public_key_pem="MOCK_PEM",
        client_ip="10.0.0.55",
        token_hash=matched_hash,
    )
    assert pairing_service.approve_pairing_request(approval_id) is not None
    # Cannot reuse PIN once approved
    valid2, _, _ = pairing_service.resolve_pairing_credentials(None, session_info["pin"], client_ip="10.0.0.55")
    assert valid2 is False

    # Trigger 5 bad guesses from a distinct IP -> lockout on 6th attempt
    attacker_ip = "10.0.0.99"
    for _ in range(5):
        ok, msg, _ = pairing_service.resolve_pairing_credentials(None, "000000", client_ip=attacker_ip)
        assert ok is False
    ok_blocked, msg_blocked, _ = pairing_service.resolve_pairing_credentials(None, session_info["pin"], client_ip=attacker_ip)
    assert ok_blocked is False
    assert "Too many" in (msg_blocked or "")
    pairing_service._failed_attempts.clear()
