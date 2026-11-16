"""Unit tests for Role-Based Access Control (RBAC) and permission gatekeeping."""

import pytest
from app.database.models import PairedDevice
from app.security.rbac import gatekeeper


def test_rbac_allowed_action():
    dev = PairedDevice(
        device_id="dev-1",
        device_name="Test Device",
        permissions_json='["system", "input", "files"]',
        is_blocked=False,
    )
    assert gatekeeper.is_action_allowed(dev, "system.get_metrics") is True
    assert gatekeeper.is_action_allowed(dev, "input.mouse_click") is True
    assert gatekeeper.is_action_allowed(dev, "file.list_roots") is True


def test_rbac_disallowed_action():
    dev = PairedDevice(
        device_id="dev-2",
        device_name="Restricted Device",
        permissions_json='["system"]',
        is_blocked=False,
    )
    # Lacks power and input permissions
    assert gatekeeper.is_action_allowed(dev, "system.get_metrics") is True
    assert gatekeeper.is_action_allowed(dev, "power.lock") is False
    assert gatekeeper.is_action_allowed(dev, "input.mouse_move") is False


def test_rbac_revoked_device():
    dev = PairedDevice(
        device_id="dev-3",
        device_name="Revoked Device",
        permissions_json='["system", "input", "power"]',
        is_blocked=True,  # REVOKED
    )
    assert gatekeeper.is_action_allowed(dev, "system.get_metrics") is False
    assert gatekeeper.is_action_allowed(dev, "input.mouse_click") is False
    assert gatekeeper.is_action_allowed(dev, "power.lock") is False
