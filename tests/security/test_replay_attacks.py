"""Security test for Replay Attack defense in the Command Dispatcher."""

import pytest
from app.api.schemas.protocol import CommandRequestEnvelope
from app.core.command_dispatcher import command_dispatcher


@pytest.mark.asyncio
async def test_replay_attack_rejected(sample_paired_device):
    dev, _ = sample_paired_device
    env = CommandRequestEnvelope(
        protocol_version="1.0",
        message_type="command",
        request_id="unique-request-id-replay-test",
        device_id=dev.device_id,
        action="system.get_metrics",
        payload={},
    )

    # First attempt: succeeds
    resp1 = await command_dispatcher.dispatch(env, client_ip="127.0.0.1", authenticated_device=dev)
    assert resp1.status == "success"

    # Second attempt with IDENTICAL request_id: must be rejected
    resp2 = await command_dispatcher.dispatch(env, client_ip="127.0.0.1", authenticated_device=dev)
    assert resp2.status == "error"
    assert resp2.error.code == "DUPLICATE_REQUEST_ID"
