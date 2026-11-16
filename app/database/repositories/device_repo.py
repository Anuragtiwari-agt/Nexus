"""Repository for PairedDevice operations."""

from datetime import datetime, timezone
from typing import List, Optional
from sqlalchemy.orm import Session
from app.database.models import PairedDevice


class DeviceRepository:
    """Handles CRUD operations for PairedDevice."""

    def __init__(self, session: Session):
        self.session = session

    def get_by_id(self, device_id: str) -> Optional[PairedDevice]:
        return self.session.query(PairedDevice).filter(PairedDevice.device_id == device_id).first()

    def list_all(self) -> List[PairedDevice]:
        return self.session.query(PairedDevice).order_by(PairedDevice.created_at.desc()).all()

    def create(
        self,
        device_id: str,
        device_name: str,
        public_key_pem: str,
        auth_token_hash: str,
        permissions_json: str,
        client_type: str = "android",
    ) -> PairedDevice:
        existing = self.get_by_id(device_id)
        if existing:
            existing.device_name = device_name
            existing.public_key_pem = public_key_pem
            existing.auth_token_hash = auth_token_hash
            existing.permissions_json = permissions_json
            existing.client_type = client_type
            existing.is_blocked = False
            return existing

        device = PairedDevice(
            device_id=device_id,
            device_name=device_name,
            client_type=client_type,
            public_key_pem=public_key_pem,
            auth_token_hash=auth_token_hash,
            permissions_json=permissions_json,
            is_blocked=False,
            created_at=datetime.now(timezone.utc),
        )
        self.session.add(device)
        return device

    def update_permissions(self, device_id: str, permissions_json: str) -> bool:
        device = self.get_by_id(device_id)
        if device:
            device.permissions_json = permissions_json
            return True
        return False

    def set_blocked(self, device_id: str, is_blocked: bool) -> bool:
        device = self.get_by_id(device_id)
        if device:
            device.is_blocked = is_blocked
            return True
        return False

    def update_last_seen(self, device_id: str) -> None:
        device = self.get_by_id(device_id)
        if device:
            device.last_seen_at = datetime.now(timezone.utc)

    def delete(self, device_id: str) -> bool:
        device = self.get_by_id(device_id)
        if device:
            self.session.delete(device)
            return True
        return False
