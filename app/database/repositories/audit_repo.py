"""Repository for AuditLog operations."""

from datetime import datetime, timezone
import json
from typing import Any, Dict, List, Optional
from sqlalchemy.orm import Session
from app.database.models import AuditLog


class AuditRepository:
    """Handles logging and querying of audit events."""

    def __init__(self, session: Session):
        self.session = session

    def log(
        self,
        category: str,
        action: str,
        status: str,
        client_ip: str,
        device_id: Optional[str] = None,
        details: Optional[Dict[str, Any]] = None,
    ) -> AuditLog:
        details_str = json.dumps(details) if details else None
        entry = AuditLog(
            timestamp=datetime.now(timezone.utc),
            category=category,
            action=action,
            status=status,
            client_ip=client_ip,
            device_id=device_id,
            details_json=details_str,
        )
        self.session.add(entry)
        self.session.flush()
        return entry

    def list_recent(self, limit: int = 100, category: Optional[str] = None) -> List[AuditLog]:
        query = self.session.query(AuditLog)
        if category:
            query = query.filter(AuditLog.category == category)
        return query.order_by(AuditLog.timestamp.desc()).limit(limit).all()

    def search(
        self,
        keyword: Optional[str] = None,
        device_id: Optional[str] = None,
        category: Optional[str] = None,
        status: Optional[str] = None,
        limit: int = 100,
    ) -> List[AuditLog]:
        query = self.session.query(AuditLog)
        if device_id:
            query = query.filter(AuditLog.device_id == device_id)
        if category:
            query = query.filter(AuditLog.category == category)
        if status:
            query = query.filter(AuditLog.status == status)
        if keyword:
            query = query.filter(
                (AuditLog.action.contains(keyword))
                | (AuditLog.details_json.contains(keyword))
                | (AuditLog.client_ip.contains(keyword))
            )
        return query.order_by(AuditLog.timestamp.desc()).limit(limit).all()
