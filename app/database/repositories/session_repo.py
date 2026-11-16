"""Repository for ActiveSession operations."""

from datetime import datetime, timezone
from typing import List, Optional
from sqlalchemy.orm import Session
from app.database.models import ActiveSession


class SessionRepository:
    """Handles CRUD operations for ActiveSession."""

    def __init__(self, session: Session):
        self.session = session

    def create(self, session_id: str, device_id: str, client_ip: str) -> ActiveSession:
        act_session = ActiveSession(
            session_id=session_id,
            device_id=device_id,
            client_ip=client_ip,
            connected_at=datetime.now(timezone.utc),
            last_heartbeat=datetime.now(timezone.utc),
            is_active=True,
        )
        self.session.add(act_session)
        self.session.flush()
        return act_session

    def get_by_id(self, session_id: str) -> Optional[ActiveSession]:
        return self.session.query(ActiveSession).filter(ActiveSession.session_id == session_id).first()

    def list_active(self) -> List[ActiveSession]:
        return self.session.query(ActiveSession).filter(ActiveSession.is_active == True).all()

    def update_heartbeat(self, session_id: str) -> bool:
        session = self.get_by_id(session_id)
        if session and session.is_active:
            session.last_heartbeat = datetime.now(timezone.utc)
            return True
        return False

    def close(self, session_id: str) -> bool:
        session = self.get_by_id(session_id)
        if session:
            session.is_active = False
            return True
        return False

    def close_all_for_device(self, device_id: str) -> int:
        sessions = (
            self.session.query(ActiveSession)
            .filter(ActiveSession.device_id == device_id, ActiveSession.is_active == True)
            .all()
        )
        for s in sessions:
            s.is_active = False
        return len(sessions)

    def close_all(self) -> int:
        sessions = (
            self.session.query(ActiveSession)
            .filter(ActiveSession.is_active == True)
            .all()
        )
        for s in sessions:
            s.is_active = False
        return len(sessions)
