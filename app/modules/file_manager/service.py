"""Sandboxed File Manager Service enforcing directory boundaries and canonical paths."""

from datetime import datetime, timezone
import hashlib
import logging
import os
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository

logger = logging.getLogger(__name__)


class FileManagerService:
    """Manages secure file browsing, metadata, folder creation, deletion, and renaming."""

    @staticmethod
    def _validate_path(target_path_str: str, write_required: bool = False) -> Tuple[Path, bool]:
        """Resolves canonical path and verifies it resides inside an active permitted root.

        Returns (canonical_path, is_read_only).
        Raises PermissionError if path is outside sandbox or root is read-only when write is required.
        """
        try:
            target_path = Path(target_path_str).resolve()
        except Exception as e:
            raise ValueError(f"Invalid path specification: {e}")

        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            permitted = repo.list_active()
            if not permitted:
                raise PermissionError("No permitted directories have been configured on the desktop agent.")

            for item in permitted:
                root_path = Path(item.canonical_path).resolve()
                try:
                    target_path.relative_to(root_path)
                    # Inside this permitted root
                    if write_required and item.is_read_only:
                        raise PermissionError(f"Directory '{item.alias}' is configured as read-only.")
                    return target_path, item.is_read_only
                except ValueError:
                    continue

        raise PermissionError(f"Access denied: '{target_path_str}' is outside permitted directory boundaries.")

    def list_roots(self) -> List[Dict[str, Any]]:
        """Returns the list of user-configured permitted roots."""
        with db_manager.get_session() as session:
            repo = DirectoryRepository(session)
            items = repo.list_active()
            return [
                {
                    "id": item.id,
                    "alias": item.alias,
                    "path": item.canonical_path,
                    "is_read_only": item.is_read_only,
                }
                for item in items
            ]

    def list_directory(self, dir_path_str: str) -> Dict[str, Any]:
        """Lists contents of a permitted directory."""
        dir_path, is_ro = self._validate_path(dir_path_str, write_required=False)
        if not dir_path.is_dir():
            raise ValueError(f"Path is not a directory: {dir_path_str}")

        entries = []
        try:
            for item in sorted(dir_path.iterdir(), key=lambda p: (not p.is_dir(), p.name.lower())):
                try:
                    stat = item.stat()
                    entries.append(
                        {
                            "name": item.name,
                            "path": str(item),
                            "is_dir": item.is_dir(),
                            "size_bytes": stat.st_size if not item.is_dir() else 0,
                            "modified_at": datetime.fromtimestamp(stat.st_mtime, timezone.utc).isoformat(),
                        }
                    )
                except (PermissionError, FileNotFoundError):
                    continue
        except Exception as e:
            logger.error("Failed to read directory %s: %s", dir_path, e)
            raise

        return {
            "current_path": str(dir_path),
            "is_read_only": is_ro,
            "entries": entries,
            "count": len(entries),
        }

    def get_metadata(self, file_path_str: str) -> Dict[str, Any]:
        """Retrieves file metadata and SHA-256 for files under 50MB."""
        file_path, _ = self._validate_path(file_path_str, write_required=False)
        if not file_path.exists():
            raise FileNotFoundError(f"File not found: {file_path_str}")

        stat = file_path.stat()
        sha256 = None
        if file_path.is_file() and stat.st_size <= 50 * 1024 * 1024:
            hasher = hashlib.sha256()
            with open(file_path, "rb") as f:
                while chunk := f.read(64 * 1024):
                    hasher.update(chunk)
            sha256 = hasher.hexdigest()

        return {
            "name": file_path.name,
            "path": str(file_path),
            "is_dir": file_path.is_dir(),
            "size_bytes": stat.st_size,
            "created_at": datetime.fromtimestamp(stat.st_ctime, timezone.utc).isoformat(),
            "modified_at": datetime.fromtimestamp(stat.st_mtime, timezone.utc).isoformat(),
            "extension": file_path.suffix.lower(),
            "sha256": sha256,
        }

    def create_folder(self, parent_path_str: str, folder_name: str) -> Dict[str, Any]:
        """Creates a new folder inside a permitted directory."""
        if not folder_name or "/" in folder_name or "\\" in folder_name or ".." in folder_name:
            raise ValueError("Invalid folder name.")

        parent_path, _ = self._validate_path(parent_path_str, write_required=True)
        target = parent_path / folder_name
        self._validate_path(str(target), write_required=True)

        target.mkdir(parents=False, exist_ok=False)
        return {"created": True, "path": str(target)}

    def delete_item(self, target_path_str: str, confirm: bool = False) -> Dict[str, Any]:
        """Deletes a file or directory within permitted scope."""
        if not confirm:
            raise ValueError("Confirmation flag must be True to execute delete operation.")

        target_path, _ = self._validate_path(target_path_str, write_required=True)
        if not target_path.exists():
            raise FileNotFoundError(f"Item not found: {target_path_str}")

        if target_path.is_dir():
            target_path.rmdir()
        else:
            target_path.unlink()

        return {"deleted": True, "path": str(target_path)}

    def rename_item(self, source_path_str: str, new_name: str) -> Dict[str, Any]:
        """Renames a permitted file or folder."""
        if not new_name or "/" in new_name or "\\" in new_name or ".." in new_name:
            raise ValueError("Invalid new name.")

        source_path, _ = self._validate_path(source_path_str, write_required=True)
        target = source_path.parent / new_name
        self._validate_path(str(target), write_required=True)

        source_path.rename(target)
        return {"renamed": True, "new_path": str(target)}


file_service = FileManagerService()


# --- Command Handlers ---


def handle_file_list_roots(payload: dict, client_ip: str, device: Any) -> dict:
    return {"roots": file_service.list_roots()}


def handle_file_list_directory(payload: dict, client_ip: str, device: Any) -> dict:
    path = payload.get("path")
    if not path:
        raise ValueError("Must provide 'path' string.")
    return file_service.list_directory(path)


def handle_file_get_metadata(payload: dict, client_ip: str, device: Any) -> dict:
    path = payload.get("path")
    if not path:
        raise ValueError("Must provide 'path' string.")
    return file_service.get_metadata(path)


def handle_file_create_folder(payload: dict, client_ip: str, device: Any) -> dict:
    parent_path = payload.get("parent_path")
    folder_name = payload.get("folder_name")
    if not parent_path or not folder_name:
        raise ValueError("Must provide 'parent_path' and 'folder_name'.")
    return file_service.create_folder(parent_path, folder_name)


def handle_file_delete_item(payload: dict, client_ip: str, device: Any) -> dict:
    path = payload.get("path")
    confirm = payload.get("confirm", False)
    if not path:
        raise ValueError("Must provide 'path'.")
    return file_service.delete_item(path, confirm=confirm)


def handle_file_rename_item(payload: dict, client_ip: str, device: Any) -> dict:
    path = payload.get("path")
    new_name = payload.get("new_name")
    if not path or not new_name:
        raise ValueError("Must provide 'path' and 'new_name'.")
    return file_service.rename_item(path, new_name)
