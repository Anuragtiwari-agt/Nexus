"""Integration tests for the central Command Dispatcher."""

import pytest
from app.api.schemas.protocol import CommandRequestEnvelope
from app.core.command_dispatcher import command_dispatcher
from app.database.models import PairedDevice


@pytest.mark.asyncio
async def test_dispatch_system_metrics_success(sample_paired_device):
    dev, _ = sample_paired_device
    env = CommandRequestEnvelope(
        protocol_version="1.0",
        message_type="command",
        request_id="disp-req-1",
        device_id=dev.device_id,
        action="system.get_metrics",
        payload={},
    )
    resp = await command_dispatcher.dispatch(env, client_ip="127.0.0.1", authenticated_device=dev)
    assert resp.status == "success"
    assert "cpu_percent" in resp.data


@pytest.mark.asyncio
async def test_dispatch_permission_denied():
    dev = PairedDevice(
        device_id="unprivileged-device",
        device_name="Restricted",
        permissions_json='["system"]',  # No power permission
        is_blocked=False,
    )
    env = CommandRequestEnvelope(
        protocol_version="1.0",
        message_type="command",
        request_id="disp-req-2",
        device_id="unprivileged-device",
        action="power.lock",
        payload={},
    )
    resp = await command_dispatcher.dispatch(env, client_ip="127.0.0.1", authenticated_device=dev)
    assert resp.status == "error"
    assert resp.error.code == "PERMISSION_DENIED"


@pytest.mark.asyncio
async def test_dispatch_action_not_found(sample_paired_device):
    dev, _ = sample_paired_device
    env = CommandRequestEnvelope(
        protocol_version="1.0",
        message_type="command",
        request_id="disp-req-3",
        device_id=dev.device_id,
        action="nonexistent.action",
        payload={},
    )
    resp = await command_dispatcher.dispatch(env, client_ip="127.0.0.1", authenticated_device=dev)
    assert resp.status == "error"
    assert resp.error.code == "ACTION_NOT_FOUND"
