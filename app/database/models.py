"""SQLAlchemy declarative ORM models for NEXUS Remote."""

from datetime import datetime, timezone
import json
from typing import List
from sqlalchemy import (
    Column,
    String,
    Integer,
    Boolean,
    DateTime,
    Text,
    ForeignKey,
    Index,
)
from sqlalchemy.orm import relationship
from app.database.database import Base


def utc_now() -> datetime:
    """Returns current UTC datetime."""
    return datetime.now(timezone.utc)


class PairedDevice(Base):
    """Stores paired and authorized client devices."""

    __tablename__ = "paired_devices"

    device_id = Column(String(64), primary_key=True, index=True)
    device_name = Column(String(128), nullable=False)
    client_type = Column(String(32), nullable=False, default="android")
    public_key_pem = Column(Text, nullable=False)
    auth_token_hash = Column(String(128), nullable=False)
    permissions_json = Column(
        Text,
        nullable=False,
        default='["system","input","files","apps","power","media","clipboard"]',
    )
    is_blocked = Column(Boolean, nullable=False, default=False)
    created_at = Column(DateTime, nullable=False, default=utc_now)
    last_seen_at = Column(DateTime, nullable=True)

    sessions = relationship("ActiveSession", back_populates="device", cascade="all, delete-orphan")

    def get_permissions(self) -> List[str]:
        try:
            return json.loads(self.permissions_json)
        except Exception:
            return []

    def set_permissions(self, perms: List[str]) -> None:
        self.permissions_json = json.dumps(perms)


class ActiveSession(Base):
    """Tracks active client WebSocket sessions."""

    __tablename__ = "active_sessions"

    session_id = Column(String(36), primary_key=True)
    device_id = Column(
        String(64), ForeignKey("paired_devices.device_id", ondelete="CASCADE"), nullable=False, index=True
    )
    client_ip = Column(String(45), nullable=False)
    connected_at = Column(DateTime, nullable=False, default=utc_now)
    last_heartbeat = Column(DateTime, nullable=False, default=utc_now)
    is_active = Column(Boolean, nullable=False, default=True)

    device = relationship("PairedDevice", back_populates="sessions")


class PairingToken(Base):
    """Stores ephemeral pairing tokens and PINs."""

    __tablename__ = "pairing_tokens"

    token_id = Column(String(36), primary_key=True)
    token_hash = Column(String(64), nullable=False, unique=True, index=True)
    pin_code = Column(String(6), nullable=False, index=True)
    expires_at = Column(DateTime, nullable=False)
    is_used = Column(Boolean, nullable=False, default=False)
    client_metadata = Column(Text, nullable=True)


class AuditLog(Base):
    """Immutable audit log for security and operational events."""

    __tablename__ = "audit_logs"

    log_id = Column(Integer, primary_key=True, autoincrement=True)
    timestamp = Column(DateTime, nullable=False, default=utc_now, index=True)
    device_id = Column(String(64), nullable=True, index=True)
    client_ip = Column(String(45), nullable=False)
    category = Column(String(32), nullable=False, index=True)  # AUTH, INPUT, FILE, SYSTEM, POWER, APP
    action = Column(String(64), nullable=False)
    status = Column(String(16), nullable=False)  # SUCCESS, DENIED, FAILED, WARNING
    details_json = Column(Text, nullable=True)

    __table_args__ = (
        Index("idx_audit_timestamp_category", "timestamp", "category"),
    )


class AppSetting(Base):
    """Key-value application settings with DPAPI encryption support."""

    __tablename__ = "app_settings"

    key = Column(String(64), primary_key=True)
    value = Column(Text, nullable=False)
    is_encrypted = Column(Boolean, nullable=False, default=False)
    updated_at = Column(DateTime, nullable=False, default=utc_now, onupdate=utc_now)


class PermittedDirectory(Base):
    """Whitelist of directories permitted for remote file management."""

    __tablename__ = "permitted_directories"

    id = Column(Integer, primary_key=True, autoincrement=True)
    alias = Column(String(64), nullable=False)
    canonical_path = Column(Text, nullable=False, unique=True)
    is_read_only = Column(Boolean, nullable=False, default=False)
    is_active = Column(Boolean, nullable=False, default=True)
    created_at = Column(DateTime, nullable=False, default=utc_now)
