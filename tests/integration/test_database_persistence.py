"""Integration tests for SQLite persistence layer and repositories."""

import pytest
from app.database.database import db_manager
from app.database.repositories.settings_repo import SettingsRepository
from app.database.repositories.audit_repo import AuditRepository
from app.database.repositories.directory_repo import DirectoryRepository
from app.database.repositories.session_repo import SessionRepository


def test_settings_repo_crud():
    with db_manager.get_session() as session:
        repo = SettingsRepository(session)
        repo.set("test_key", "test_value_123")
        val = repo.get("test_key")
        assert val == "test_value_123"

        repo.delete("test_key")
        assert repo.get("test_key") is None


def test_audit_repo_logging_and_search():
    with db_manager.get_session() as session:
        repo = AuditRepository(session)
        entry = repo.log(
            category="TEST",
            action="test.action",
            status="SUCCESS",
            client_ip="192.168.1.100",
            device_id="dev-test-1",
            details={"foo": "bar"},
        )
        assert entry.log_id is not None

        results = repo.search(keyword="test.action")
        assert len(results) >= 1
        assert results[0].action == "test.action"


def test_session_repo_lifecycle():
    import uuid
    sess_id = f"sess-{uuid.uuid4().hex[:8]}"
    dev_id = f"dev-{uuid.uuid4().hex[:8]}"

    with db_manager.get_session() as session:
        from app.database.repositories.device_repo import DeviceRepository
        dev_repo = DeviceRepository(session)
        dev_repo.create(dev_id, "Test Device", "MOCK", "MOCK_HASH", "[]")

        repo = SessionRepository(session)
        sess = repo.create(sess_id, dev_id, "127.0.0.1")
        assert sess.is_active is True

        repo.update_heartbeat(sess_id)
        repo.close(sess_id)

        closed_sess = repo.get_by_id(sess_id)
        assert closed_sess.is_active is False
