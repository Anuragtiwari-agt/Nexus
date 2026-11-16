"""Unit tests for Power Management and destructive action challenge verification."""

import pytest
from app.modules.power_manager.service import (
    power_service,
    handle_power_lock,
    handle_confirm_shutdown,
)


def test_power_lock_safe_execution():
    """LockWorkstation should execute without challenge requirement."""
    res = handle_power_lock({}, "127.0.0.1", None)
    assert res["executed"] is True
    assert res["action"] == "lock"


def test_power_shutdown_challenge_lifecycle():
    """Shutdown requires valid challenge token."""
    # 1. Request challenge
    challenge = power_service.request_challenge_token("shutdown", ttl_seconds=10)
    token = challenge["challenge_token"]
    assert token is not None

    # 2. Confirm shutdown with dry_run
    res = handle_confirm_shutdown({"challenge_token": token, "dry_run": True}, "127.0.0.1", None)
    assert res["executed"] is True
    assert res["dry_run"] is True

    # 3. Reusing the token must fail
    with pytest.raises(PermissionError):
        handle_confirm_shutdown({"challenge_token": token, "dry_run": True}, "127.0.0.1", None)
