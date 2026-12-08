"""Integration tests for FastAPI REST endpoints using httpx AsyncClient."""

import pytest
from httpx import AsyncClient, ASGITransport

from app.api.server import create_app
from app.security.pairing import pairing_service


@pytest.mark.asyncio
async def test_discovery_info_endpoint():
    app = create_app()
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        resp = await client.get("/api/v1/discovery/info")
        assert resp.status_code == 200
        data = resp.json()
        assert data["status"] == "success"
        assert "agent_name" in data["data"]
        assert "tls_fingerprint_sha256" in data["data"]


@pytest.mark.asyncio
async def test_pairing_request_and_approval_flow():
    app = create_app()
    transport = ASGITransport(app=app)

    # 1. Generate active pairing session on desktop
    session_info = pairing_service.generate_pairing_session()

    async with AsyncClient(transport=transport, base_url="http://test") as client:
        # 2. Client posts pairing request
        payload = {
            "token": session_info["token"],
            "pin": session_info["pin"],
            "client_name": "Integration Test Phone",
            "client_id": "phone-integration-id-777",
            "public_key_pem": "MOCK_KEY",
        }
        post_resp = await client.post("/api/v1/pairing/request", json=payload)
        assert post_resp.status_code == 200
        body = post_resp.json()
        assert body["status"] == "pending_approval"
        approval_id = body["approval_id"]

        # 3. Poll status -> pending
        status_resp = await client.get(f"/api/v1/pairing/status/{approval_id}")
        assert status_resp.status_code == 200
        assert status_resp.json()["status"] == "pending_approval"

        # 4. Desktop user approves
        pairing_service.approve_pairing_request(approval_id)

        # 5. Poll status -> approved with secret
        status_resp2 = await client.get(f"/api/v1/pairing/status/{approval_id}")
        assert status_resp2.status_code == 200
        assert status_resp2.json()["status"] == "approved"
        assert "device_secret" in status_resp2.json()["data"]


@pytest.mark.asyncio
async def test_pin_only_pairing_request_flow():
    app = create_app()
    transport = ASGITransport(app=app)
    pairing_service._failed_attempts.clear()
    session_info = pairing_service.generate_pairing_session()

    async with AsyncClient(transport=transport, base_url="http://test") as client:
        post_resp = await client.post(
            "/api/v1/pairing/request",
            json={
                "pin": session_info["pin"],
                "client_name": "PIN Only Phone",
                "client_id": "phone-pin-only-888",
                "public_key_pem": "MOCK_KEY",
            },
        )
        assert post_resp.status_code == 200
        approval_id = post_resp.json()["approval_id"]
        pairing_service.approve_pairing_request(approval_id)

        status_resp = await client.get(f"/api/v1/pairing/status/{approval_id}")
        assert status_resp.status_code == 200
        assert status_resp.json()["status"] == "approved"
        assert "device_secret" in status_resp.json()["data"]
