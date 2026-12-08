"""Shared pytest fixtures for NEXUS Remote test suites."""

import os
from pathlib import Path
import shutil
import tempfile
import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.config import settings
from app.database.database import Base, DatabaseManager, db_manager
from app.database.models import PairedDevice, PermittedDirectory
from app.database.repositories.device_repo import DeviceRepository
from app.database.repositories.directory_repo import DirectoryRepository
from app.security.crypto import hash_sha256, generate_secure_token
from app.security.tls import tls_manager
from app.bootstrap import register_all_command_handlers

# Redirect test storage away from the user's live %LOCALAPPDATA%\NEXUSRemote directory
_TEST_DATA_DIR = Path(tempfile.mkdtemp(prefix="nexus_pytest_"))
settings.data_dir = _TEST_DATA_DIR
_isolated_db = DatabaseManager(db_url=f"sqlite:///{settings.db_path}")
db_manager.db_url = _isolated_db.db_url
db_manager.engine.dispose()
db_manager.engine = _isolated_db.engine
db_manager.SessionFactory = _isolated_db.SessionFactory
db_manager.create_all_tables()
tls_manager.cert_path = settings.tls_cert_path
tls_manager.key_path = settings.tls_key_path


@pytest.fixture(scope="session", autouse=True)
def setup_command_handlers():
    """Ensure all command handlers are registered for all test sessions."""
    register_all_command_handlers()
    yield
    db_manager.engine.dispose()
    shutil.rmtree(_TEST_DATA_DIR, ignore_errors=True)


@pytest.fixture
def temp_dir():
    """Creates a temporary directory for file sandboxing tests."""
    with tempfile.TemporaryDirectory() as tmp:
        yield Path(tmp)


@pytest.fixture
def in_memory_db():
    """Provides an isolated in-memory SQLite database for testing."""
    engine = create_engine("sqlite:///:memory:", echo=False)
    Base.metadata.create_all(bind=engine)
    TestingSessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
    session = TestingSessionLocal()
    try:
        yield session
    finally:
        session.close()


@pytest.fixture
def sample_paired_device():
    """Creates a pre-authorized test device in the application database."""
    secret = "test-secret-token-12345"
    device_id = "test-device-uuid-9999"
    secret_hash = hash_sha256(secret)

    with db_manager.get_session() as session:
        repo = DeviceRepository(session)
        dev = repo.create(
            device_id=device_id,
            device_name="Test Pixel 8",
            public_key_pem="-----BEGIN PUBLIC KEY-----\nMOCK\n-----END PUBLIC KEY-----",
            auth_token_hash=secret_hash,
            permissions_json='["system","input","files","apps","power","media","clipboard","screen"]',
        )
    return dev, secret
