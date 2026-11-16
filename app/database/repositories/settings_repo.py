"""Repository for AppSetting operations."""

from datetime import datetime, timezone
from typing import Optional
from sqlalchemy.orm import Session
from app.database.models import AppSetting


class SettingsRepository:
    """Handles persistent key-value configuration."""

    def __init__(self, session: Session):
        self.session = session

    def get(self, key: str) -> Optional[str]:
        setting = self.session.query(AppSetting).filter(AppSetting.key == key).first()
        return setting.value if setting else None

    def set(self, key: str, value: str, is_encrypted: bool = False) -> AppSetting:
        setting = self.session.query(AppSetting).filter(AppSetting.key == key).first()
        if setting:
            setting.value = value
            setting.is_encrypted = is_encrypted
            setting.updated_at = datetime.now(timezone.utc)
        else:
            setting = AppSetting(
                key=key,
                value=value,
                is_encrypted=is_encrypted,
                updated_at=datetime.now(timezone.utc),
            )
            self.session.add(setting)
        self.session.flush()
        return setting

    def delete(self, key: str) -> bool:
        setting = self.session.query(AppSetting).filter(AppSetting.key == key).first()
        if setting:
            self.session.delete(setting)
            self.session.flush()
            return True
        return False
