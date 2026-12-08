"""Application configuration settings for NEXUS Remote."""

from pathlib import Path
import os
import sys
from pydantic_settings import BaseSettings
from pydantic import Field


def get_default_data_dir() -> Path:
    """Returns the default application data directory in LocalAppData or user home."""
    if sys.platform == "win32":
        local_app_data = os.environ.get("LOCALAPPDATA")
        if local_app_data:
            base = Path(local_app_data) / "NEXUSRemote"
            base.mkdir(parents=True, exist_ok=True)
            return base
    base = Path.home() / ".nexus_remote"
    base.mkdir(parents=True, exist_ok=True)
    return base


class Settings(BaseSettings):
    """Configuration settings with environment variable override support."""

    app_name: str = "NEXUS Remote"
    version: str = "1.1.0-beta.1"
    protocol_version: str = "1.0"

    # Server Networking
    host: str = Field(default="0.0.0.0", alias="NEXUS_SERVER_HOST")
    port: int = Field(default=8443, alias="NEXUS_SERVER_PORT")
    enable_tls: bool = Field(default=True, alias="NEXUS_ENABLE_TLS")

    # Storage & Persistence
    data_dir: Path = Field(default_factory=get_default_data_dir)
    db_filename: str = "nexus_remote.db"

    # Security & Pairing
    pairing_timeout_seconds: int = Field(default=180, alias="NEXUS_PAIRING_TIMEOUT_SECONDS")
    max_concurrent_sessions: int = Field(default=1, alias="NEXUS_MAX_CONCURRENT_SESSIONS")
    input_rate_limit_per_second: int = Field(default=120, alias="NEXUS_INPUT_RATE_LIMIT")
    heartbeat_interval_seconds: int = 5
    heartbeat_timeout_seconds: int = 15

    # File Manager
    max_upload_size_bytes: int = 2 * 1024 * 1024 * 1024  # 2 GB

    # Logging
    log_level: str = Field(default="INFO", alias="NEXUS_LOG_LEVEL")

    @property
    def db_path(self) -> Path:
        return self.data_dir / self.db_filename

    @property
    def tls_cert_path(self) -> Path:
        cert_dir = self.data_dir / "certificates"
        cert_dir.mkdir(parents=True, exist_ok=True)
        return cert_dir / "server.crt"

    @property
    def tls_key_path(self) -> Path:
        cert_dir = self.data_dir / "certificates"
        cert_dir.mkdir(parents=True, exist_ok=True)
        return cert_dir / "server.key"

    @property
    def logs_dir(self) -> Path:
        log_dir = self.data_dir / "logs"
        log_dir.mkdir(parents=True, exist_ok=True)
        return log_dir


settings = Settings()
