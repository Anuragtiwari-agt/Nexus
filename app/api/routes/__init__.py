"""API routes package initialization."""

from app.api.routes.discovery import router as discovery_router
from app.api.routes.pairing import router as pairing_router
from app.api.routes.files import router as files_router

__all__ = ["discovery_router", "pairing_router", "files_router"]
