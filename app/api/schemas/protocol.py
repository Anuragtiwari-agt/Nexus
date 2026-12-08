"""Pydantic v2 schemas for the versioned NEXUS Remote protocol."""

from datetime import datetime, timezone
from typing import Any, Dict, List, Literal, Optional
from pydantic import BaseModel, Field


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


class CommandRequestEnvelope(BaseModel):
    """Uniform command envelope received from mobile clients."""

    protocol_version: str = Field(default="1.0")
    message_type: Literal["command"] = "command"
    request_id: str
    device_id: str
    action: str
    timestamp: str = Field(default_factory=utc_now_iso)
    payload: Dict[str, Any] = Field(default_factory=dict)


class ProtocolErrorDetail(BaseModel):
    code: str
    message: str
    details: Optional[Dict[str, Any]] = None


class CommandResponseEnvelope(BaseModel):
    """Uniform response envelope returned to mobile clients."""

    protocol_version: str = Field(default="1.0")
    message_type: Literal["response"] = "response"
    request_id: str
    status: Literal["success", "error"]
    data: Optional[Dict[str, Any]] = None
    error: Optional[ProtocolErrorDetail] = None
    timestamp: str = Field(default_factory=utc_now_iso)


class ProtocolEventEnvelope(BaseModel):
    """Uniform event envelope broadcasted to subscribed clients."""

    protocol_version: str = Field(default="1.0")
    message_type: Literal["event"] = "event"
    event_type: str
    timestamp: str = Field(default_factory=utc_now_iso)
    data: Dict[str, Any] = Field(default_factory=dict)


class PairingRequestSchema(BaseModel):
    token: Optional[str] = None
    pin: str
    client_name: str
    client_id: str
    public_key_pem: str


class PairingResponseSchema(BaseModel):
    status: Literal["pending_approval", "approved", "rejected", "error"]
    message: str
    approval_id: Optional[str] = None
    data: Optional[Dict[str, Any]] = None
