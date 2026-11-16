"""Shared pytest fixtures for NEXUS Remote test suites."""

import os
from pathlib import Path
import tempfile
import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.database.database import Base, DatabaseManager, db_manager
from app.database.models import PairedDevice, PermittedDirectory
from app.database.repositories.device_repo import DeviceRepository
from app.database.repositories.directory_repo import DirectoryRepository
from app.security.crypto import hash_sha256, generate_secure_token
from app.bootstrap import register_all_command_handlers


@pytest.fixture(scope="session", autouse=True)
def setup_command_handlers():
    """Ensure all command handlers are registered for all test sessions."""
    register_all_command_handlers()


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
