"""Unit tests for the File Manager Sandbox and canonical path security."""

import os
from pathlib import Path
import pytest

from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository
from app.modules.file_manager.service import file_service


def test_file_sandbox_whitelist_enforcement(temp_dir):
    # Set up permitted root in db
    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        repo.add(alias="Test Sandbox", raw_path=str(temp_dir), is_read_only=False)

    # 1. Access inside permitted root must succeed
    test_file = temp_dir / "sample.txt"
    test_file.write_text("Hello from sandbox", encoding="utf-8")

    meta = file_service.get_metadata(str(test_file))
    assert meta["name"] == "sample.txt"
    assert meta["size_bytes"] == len("Hello from sandbox")

    # 2. Access outside permitted root must raise PermissionError
    forbidden_path = "C:\\Windows\\System32\\notepad.exe" if os.name == "nt" else "/etc/passwd"
    with pytest.raises(PermissionError) as exc_info:
        file_service.get_metadata(forbidden_path)
    assert "outside permitted" in str(exc_info.value).lower()


def test_file_sandbox_path_traversal_prevention(temp_dir):
    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        repo.add(alias="Test Sandbox", raw_path=str(temp_dir), is_read_only=False)

    # Attempt directory traversal out of temp_dir
    traversal_path = str(temp_dir / ".." / ".." / "boot.ini")
    with pytest.raises(PermissionError):
        file_service.get_metadata(traversal_path)


def test_file_sandbox_read_only_protection(temp_dir):
    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        repo.add(alias="RO Sandbox", raw_path=str(temp_dir), is_read_only=True)

    # Attempt folder creation in read-only sandbox
    with pytest.raises(PermissionError) as exc_info:
        file_service.create_folder(str(temp_dir), "IllegalSubfolder")
    assert "read-only" in str(exc_info.value).lower()
