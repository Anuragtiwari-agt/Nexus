"""File transfer endpoints for sandboxed upload and download."""

import hashlib
import os
from pathlib import Path
from typing import Optional, Tuple
from fastapi import APIRouter, Header, HTTPException, Query, UploadFile, File
from fastapi.responses import StreamingResponse

from app.config import settings
from app.core.application_state import app_state
from app.core.event_manager import event_manager
from app.database.database import db_manager
from app.database.models import PairedDevice
from app.database.repositories.device_repo import DeviceRepository
from app.database.repositories.directory_repo import DirectoryRepository
from app.security.audit import audit_logger
from app.security.crypto import hash_sha256

router = APIRouter(prefix="/api/v1/files", tags=["Files"])


def authenticate_client(device_id: Optional[str], auth_token: Optional[str]) -> PairedDevice:
    if not device_id or not auth_token:
        raise HTTPException(status_code=401, detail="Missing X-Device-Id or X-Auth-Token headers.")

    with db_manager.get_session() as session:
        repo = DeviceRepository(session)
        device = repo.get_by_id(device_id)
        if not device or device.is_blocked:
            raise HTTPException(status_code=403, detail="Device unauthorized or revoked.")

        if hash_sha256(auth_token) != device.auth_token_hash:
            raise HTTPException(status_code=401, detail="Invalid authentication token.")

        if "files" not in device.get_permissions():
            raise HTTPException(status_code=403, detail="Device lacks 'files' permission.")

        return device


def is_path_safe_and_permitted(target_path_str: str, write_mode: bool = False) -> Tuple[bool, Path, Optional[str]]:
    try:
        target_path = Path(target_path_str).resolve()
    except Exception as e:
        return False, Path(), f"Invalid path syntax: {e}"

    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        permitted = repo.list_active()
        if not permitted:
            return False, target_path, "No directories are currently permitted for remote access."

        for item in permitted:
            root_path = Path(item.canonical_path).resolve()
            try:
                # Check if target_path is within root_path
                target_path.relative_to(root_path)
                # Found enclosing root
                if write_mode and item.is_read_only:
                    return False, target_path, "Directory is configured as read-only."
                return True, target_path, None
            except ValueError:
                continue

        return False, target_path, "Path is outside permitted directories (Sandboxed)."


@router.get("/download")
async def download_file(
    path: str = Query(..., description="Absolute canonical file path"),
    x_device_id: Optional[str] = Header(None),
    x_auth_token: Optional[str] = Header(None),
):
    """Securely streams a file from a permitted directory to an authorized client."""
    authenticate_client(x_device_id, x_auth_token)

    safe, file_path, reason = is_path_safe_and_permitted(path, write_mode=False)
    if not safe or not file_path.is_file():
        audit_logger.log(
            category="FILE",
            action="file.download_denied",
            status="DENIED",
            client_ip="remote",
            device_id=x_device_id,
            details={"path": path, "reason": reason or "File not found"},
        )
        raise HTTPException(status_code=403 if not safe else 404, detail=reason or "File not found.")

    file_size = file_path.stat().st_size
    transfer_id = app_state.record_transfer(
        direction="download",
        filename=file_path.name,
        path=str(file_path),
        total_bytes=file_size,
        transferred_bytes=0,
        status="IN_PROGRESS",
    )

    def iterfile():
        sent = 0
        try:
            with open(file_path, mode="rb") as f:
                while chunk := f.read(64 * 1024):
                    sent += len(chunk)
                    yield chunk
            app_state.record_transfer(
                direction="download",
                filename=file_path.name,
                path=str(file_path),
                total_bytes=file_size,
                transferred_bytes=sent,
                status="COMPLETED",
                transfer_id=transfer_id,
            )
            app_state.add_notification("Download Completed", f"Sent {file_path.name} to mobile client.", "info")
            event_manager.publish("transfer_completed", direction="download", filename=file_path.name)
        except Exception as exc:
            app_state.record_transfer(
                direction="download",
                filename=file_path.name,
                path=str(file_path),
                total_bytes=file_size,
                transferred_bytes=sent,
                status="FAILED",
                transfer_id=transfer_id,
                error=str(exc),
            )
            raise

    audit_logger.log(
        category="FILE",
        action="file.download_started",
        status="SUCCESS",
        client_ip="remote",
        device_id=x_device_id,
        details={"path": str(file_path), "size": file_size},
    )

    return StreamingResponse(
        iterfile(),
        media_type="application/octet-stream",
        headers={
            "Content-Disposition": f'attachment; filename="{file_path.name}"',
            "Content-Length": str(file_size),
        },
    )


@router.post("/upload")
async def upload_file(
    target_dir: str = Query(..., description="Destination directory in permitted scope"),
    expected_sha256: Optional[str] = Query(None, description="Expected SHA-256 checksum"),
    file: UploadFile = File(...),
    x_device_id: Optional[str] = Header(None),
    x_auth_token: Optional[str] = Header(None),
):
    """Securely uploads a file into a permitted directory with SHA-256 validation."""
    authenticate_client(x_device_id, x_auth_token)

    safe, dir_path, reason = is_path_safe_and_permitted(target_dir, write_mode=True)
    if not safe or not dir_path.is_dir():
        raise HTTPException(status_code=403 if not safe else 400, detail=reason or "Invalid target folder.")

    safe_filename = Path(file.filename or "uploaded_file").name
    dest_file = dir_path / safe_filename

    # Prevent escaping target dir
    safe_dest, final_dest, dest_reason = is_path_safe_and_permitted(str(dest_file), write_mode=True)
    if not safe_dest:
        raise HTTPException(status_code=403, detail="Destination path escape detected.")

    hasher = hashlib.sha256()
    bytes_written = 0

    try:
        with open(final_dest, "wb") as out_f:
            while chunk := await file.read(64 * 1024):
                bytes_written += len(chunk)
                if bytes_written > settings.max_upload_size_bytes:
                    raise HTTPException(status_code=413, detail="File exceeds maximum permitted size.")
                hasher.update(chunk)
                out_f.write(chunk)
    except Exception as e:
        if final_dest.exists():
            final_dest.unlink(missing_ok=True)
        raise HTTPException(status_code=500, detail=f"Upload failed: {e}")

    computed_hash = hasher.hexdigest().lower()
    if expected_sha256 and expected_sha256.lower() != computed_hash:
        final_dest.unlink(missing_ok=True)
        raise HTTPException(status_code=400, detail="SHA-256 integrity check failed.")

    audit_logger.log(
        category="FILE",
        action="file.upload_complete",
        status="SUCCESS",
        client_ip="remote",
        device_id=x_device_id,
        details={"path": str(final_dest), "size": bytes_written, "sha256": computed_hash},
    )
    app_state.record_transfer(
        direction="upload",
        filename=safe_filename,
        path=str(final_dest),
        total_bytes=bytes_written,
        transferred_bytes=bytes_written,
        status="COMPLETED",
    )
    app_state.add_notification("Upload Received", f"Received {safe_filename} into {dir_path.name}.", "success")
    event_manager.publish("transfer_completed", direction="upload", filename=safe_filename)

    return {
        "status": "success",
        "data": {
            "path": str(final_dest),
            "size": bytes_written,
            "sha256": computed_hash,
        },
    }
