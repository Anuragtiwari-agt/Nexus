"""Unit tests for JSON message envelopes and protocol schemas."""

import pytest
from pydantic import ValidationError
from app.api.schemas.protocol import (
    CommandRequestEnvelope,
    CommandResponseEnvelope,
    ProtocolErrorDetail,
)


def test_command_request_envelope_valid():
    raw = {
        "protocol_version": "1.0",
        "message_type": "command",
        "request_id": "req-1234",
        "device_id": "dev-5678",
        "action": "system.get_metrics",
        "payload": {"detail": True},
    }
    env = CommandRequestEnvelope.model_validate(raw)
    assert env.action == "system.get_metrics"
    assert env.payload["detail"] is True


def test_command_request_envelope_invalid_type():
    raw = {
        "protocol_version": "1.0",
        "message_type": "invalid_type",
        "request_id": "req-1",
        "device_id": "dev-1",
        "action": "system.get_metrics",
    }
    with pytest.raises(ValidationError):
        CommandRequestEnvelope.model_validate(raw)


def test_command_response_envelope_error():
    resp = CommandResponseEnvelope(
        protocol_version="1.0",
        request_id="req-1",
        status="error",
        error=ProtocolErrorDetail(code="TEST_ERR", message="Test error message"),
    )
    json_str = resp.model_dump_json()
    assert "TEST_ERR" in json_str
    assert "error" in json_str
