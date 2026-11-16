"""Repository for PermittedDirectory operations."""

from datetime import datetime, timezone
import os
from typing import List, Optional
from sqlalchemy.orm import Session
from app.database.models import PermittedDirectory


class DirectoryRepository:
    """Handles whitelist of directories accessible to the File Manager."""

    def __init__(self, session: Session):
        self.session = session

    def list_all(self) -> List[PermittedDirectory]:
        return self.session.query(PermittedDirectory).all()

    def list_active(self) -> List[PermittedDirectory]:
        return self.session.query(PermittedDirectory).filter(PermittedDirectory.is_active == True).all()

    def get_by_path(self, path: str) -> Optional[PermittedDirectory]:
        canonical = os.path.realpath(os.path.abspath(path))
        return (
            self.session.query(PermittedDirectory)
            .filter(PermittedDirectory.canonical_path == canonical)
            .first()
        )

    def add(self, alias: str, raw_path: str, is_read_only: bool = False) -> PermittedDirectory:
        canonical = os.path.realpath(os.path.abspath(raw_path))
        existing = self.get_by_path(canonical)
        if existing:
            existing.alias = alias
            existing.is_read_only = is_read_only
            existing.is_active = True
            return existing

        entry = PermittedDirectory(
            alias=alias,
            canonical_path=canonical,
            is_read_only=is_read_only,
            is_active=True,
            created_at=datetime.now(timezone.utc),
        )
        self.session.add(entry)
        return entry

    def remove(self, entry_id: int) -> bool:
        entry = self.session.query(PermittedDirectory).filter(PermittedDirectory.id == entry_id).first()
        if entry:
            self.session.delete(entry)
            return True
        return False

    def toggle_active(self, entry_id: int, is_active: bool) -> bool:
        entry = self.session.query(PermittedDirectory).filter(PermittedDirectory.id == entry_id).first()
        if entry:
            entry.is_active = is_active
            return True
        return False
