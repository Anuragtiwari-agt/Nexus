"""Integration test for WebSocket real-time control gateway lifecycle."""

import pytest
from starlette.testclient import TestClient

from app.api.server import create_app
from app.core.application_state import app_state


def test_websocket_handshake_and_command_execution(sample_paired_device):
    dev, secret = sample_paired_device
    app = create_app()
    client = TestClient(app)

    with client.websocket_connect("/ws/v1/control") as ws:
        # 1. Unauthenticated command must be rejected
        unauth_cmd = {
            "protocol_version": "1.0",
            "message_type": "command",
            "request_id": "ws-req-unauth",
            "device_id": dev.device_id,
            "action": "system.get_metrics",
            "payload": {},
        }
        ws.send_json(unauth_cmd)
        resp1 = ws.receive_json()
        assert resp1["status"] == "error"
        assert resp1["error"]["code"] == "UNAUTHENTICATED"

        # 2. Handshake with valid credentials
        handshake_cmd = {
            "protocol_version": "1.0",
            "message_type": "command",
            "request_id": "ws-req-auth",
            "device_id": dev.device_id,
            "action": "auth.handshake",
            "payload": {"auth_token": secret},
        }
        ws.send_json(handshake_cmd)
        resp2 = ws.receive_json()
        assert resp2["status"] == "success"
        assert "session_id" in resp2["data"]

        # 3. Authenticated command execution
        metrics_cmd = {
            "protocol_version": "1.0",
            "message_type": "command",
            "request_id": "ws-req-metrics",
            "device_id": dev.device_id,
            "action": "system.get_metrics",
            "payload": {},
        }
        ws.send_json(metrics_cmd)
        resp3 = ws.receive_json()
        assert resp3["status"] == "success"
        assert "cpu_percent" in resp3["data"]

        # 4. Telemetry subscription
        sub_cmd = {
            "protocol_version": "1.0",
            "message_type": "command",
            "request_id": "ws-req-sub",
            "device_id": dev.device_id,
            "action": "system.subscribe_telemetry",
            "payload": {},
        }
        ws.send_json(sub_cmd)
        resp4 = ws.receive_json()
        assert resp4["status"] == "success"
        assert resp4["data"]["subscribed"] is True

        # 5. Emergency cutoff test
        app_state.set_emergency_cutoff(True)
        try:
            input_cmd = {
                "protocol_version": "1.0",
                "message_type": "command",
                "request_id": "ws-req-input",
                "device_id": dev.device_id,
                "action": "input.mouse_move",
                "payload": {"dx": 10, "dy": 10},
            }
            ws.send_json(input_cmd)
            resp5 = ws.receive_json()
            assert resp5["status"] == "error"
            assert resp5["error"]["code"] == "EMERGENCY_CUTOFF_ACTIVE"
        finally:
            app_state.set_emergency_cutoff(False)
