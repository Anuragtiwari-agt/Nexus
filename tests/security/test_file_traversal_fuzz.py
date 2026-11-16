"""Security Penetration test: Path Traversal fuzzing against File Manager sandbox."""

import pytest
from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository
from app.modules.file_manager.service import file_service

ATTACK_PAYLOADS = [
    "../../../../../../../../Windows/System32/cmd.exe",
    "..\\..\\..\\..\\..\\..\\..\\..\\Windows\\System32\\cmd.exe",
    "....//....//....//Windows/System32",
    "/etc/shadow",
    "/etc/passwd",
    "C:\\Windows\\System32\\config\\SAM",
    "C:/Windows/win.ini",
    "\\..\\..\\Windows",
    "./././../../../../boot.ini",
]


def test_path_traversal_fuzzing(temp_dir):
    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        repo.add(alias="Fuzz Sandbox", raw_path=str(temp_dir), is_read_only=False)

    for payload in ATTACK_PAYLOADS:
        with pytest.raises((PermissionError, ValueError, FileNotFoundError)):
            file_service.get_metadata(payload)
