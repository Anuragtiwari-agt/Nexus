"""Device pairing REST endpoints."""

from fastapi import APIRouter, HTTPException, Request
from app.api.schemas.protocol import (
    PairingRequestSchema,
    PairingResponseSchema,
)
from app.core.event_manager import event_manager
from app.security.pairing import pairing_service
from app.security.audit import audit_logger

router = APIRouter(prefix="/api/v1/pairing", tags=["Pairing"])


@router.post("/request", response_model=PairingResponseSchema)
async def request_pairing(body: PairingRequestSchema, request: Request):
    """Receives initial pairing request from a mobile client that scanned the QR code."""
    client_ip = request.client.host if request.client else "unknown"

    # Validate pairing credentials (supports QR token+PIN as well as PIN-only manual lookup)
    valid, error_msg, matched_hash = pairing_service.resolve_pairing_credentials(
        body.token, body.pin, client_ip=client_ip
    )
    if not valid:
        audit_logger.log(
            category="AUTH",
            action="pairing.request",
            status="DENIED",
            client_ip=client_ip,
            device_id=body.client_id,
            details={"error": error_msg},
        )
        status_code = 429 if error_msg and "Too many" in error_msg else 400
        raise HTTPException(status_code=status_code, detail=error_msg)

    # Register as pending approval
    approval_id = pairing_service.register_pending_approval(
        token=body.token,
        pin=body.pin,
        client_id=body.client_id,
        client_name=body.client_name,
        public_key_pem=body.public_key_pem,
        client_ip=client_ip,
        token_hash=matched_hash,
    )

    audit_logger.log(
        category="AUTH",
        action="pairing.pending",
        status="PENDING",
        client_ip=client_ip,
        device_id=body.client_id,
        details={"client_name": body.client_name, "approval_id": approval_id},
    )

    # Trigger internal event for PySide6 GUI to pop up approval dialog
    event_manager.publish(
        "pairing_approval_requested",
        approval_id=approval_id,
        client_name=body.client_name,
        client_id=body.client_id,
        client_ip=client_ip,
    )

    return PairingResponseSchema(
        status="pending_approval",
        message="Pairing request presented on desktop screen. Awaiting user authorization.",
        approval_id=approval_id,
    )


@router.get("/status/{approval_id}", response_model=PairingResponseSchema)
async def check_pairing_status(approval_id: str):
    """Poll endpoint for mobile clients awaiting user desktop authorization."""
    req = pairing_service.pending_approvals.get(approval_id)
    if not req:
        raise HTTPException(status_code=404, detail="Pairing request not found or expired.")

    status = req["status"]
    if status == "pending":
        return PairingResponseSchema(
            status="pending_approval",
            message="Awaiting user confirmation on desktop screen.",
            approval_id=approval_id,
        )
    elif status == "approved":
        return PairingResponseSchema(
            status="approved",
            message="Pairing approved by desktop user.",
            approval_id=approval_id,
            data={
                "device_secret": req["device_secret"],
                "client_id": req["client_id"],
            },
        )
    else:
        return PairingResponseSchema(
            status="rejected",
            message="Pairing request was declined by the desktop user.",
            approval_id=approval_id,
        )
