"""FastAPI Server configuration, WebSocket endpoint, and lifecycle management."""

import asyncio
from contextlib import asynccontextmanager
import json
import logging
import threading
from typing import Optional
from fastapi import FastAPI, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware
import uvicorn

from app.api.routes import discovery_router, pairing_router, files_router
from app.api.schemas.protocol import (
    CommandRequestEnvelope,
    CommandResponseEnvelope,
    ProtocolErrorDetail,
    ProtocolEventEnvelope,
)
from app.api.websocket import connection_manager
from app.config import settings
from app.core.application_state import app_state
from app.core.command_dispatcher import command_dispatcher
from app.database.database import db_manager
from app.security.tls import tls_manager

logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Initializes database tables, certificates, and background services on server startup."""
    from app.modules.system_monitor import system_monitor_service

    logger.info("Initializing NEXUS Remote API Server...")
    db_manager.create_all_tables()
    cert_path, key_path, fingerprint = tls_manager.get_or_create_certificate()
    app_state.set_server_running(True, host=settings.host, port=settings.port, fingerprint=fingerprint)
    telemetry_task = asyncio.create_task(system_monitor_service.start_telemetry_loop())
    try:
        yield
    finally:
        logger.info("Shutting down NEXUS Remote API Server...")
        system_monitor_service.stop_telemetry_loop()
        telemetry_task.cancel()
        try:
            await telemetry_task
        except asyncio.CancelledError:
            pass
        app_state.set_server_running(False)


def create_app() -> FastAPI:
    """Builds and configures the FastAPI application instance."""
    app = FastAPI(
        title=settings.app_name,
        version=settings.version,
        description="NEXUS Remote - Host Agent API for Remote Management",
        lifespan=lifespan,
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    app.include_router(discovery_router)
    app.include_router(pairing_router)
    app.include_router(files_router)

    @app.websocket("/ws/v1/control")
    async def websocket_control_endpoint(websocket: WebSocket):
        await connection_manager.connect(websocket)
        client_ip = websocket.client.host if websocket.client else "unknown"

        try:
            while True:
                raw_text = await websocket.receive_text()
                try:
                    raw_data = json.loads(raw_text)
                    envelope = CommandRequestEnvelope.model_validate(raw_data)
                except Exception as e:
                    err_resp = CommandResponseEnvelope(
                        protocol_version=settings.protocol_version,
                        request_id="malformed-json",
                        status="error",
                        error=ProtocolErrorDetail(
                            code="INVALID_MESSAGE_FORMAT",
                            message=f"Failed to parse command envelope: {str(e)}",
                        ),
                    )
                    await websocket.send_text(err_resp.model_dump_json())
                    continue

                conn_state = connection_manager.active_connections.get(websocket)
                is_auth = conn_state.get("authenticated", False) if conn_state else False
                device = conn_state.get("device", None) if conn_state else None

                # 1. Check for initial handshake
                if not is_auth:
                    if envelope.action == "auth.handshake":
                        resp = await connection_manager.handle_handshake(websocket, envelope)
                        await websocket.send_text(resp.model_dump_json())
                        continue
                    else:
                        err_resp = CommandResponseEnvelope(
                            protocol_version=envelope.protocol_version,
                            request_id=envelope.request_id,
                            status="error",
                            error=ProtocolErrorDetail(
                                code="UNAUTHENTICATED",
                                message="Must complete auth.handshake before issuing commands.",
                            ),
                        )
                        await websocket.send_text(err_resp.model_dump_json())
                        continue

                # 2. Check emergency cutoff toggle
                if app_state.emergency_cutoff_active and envelope.action.startswith("input."):
                    err_resp = CommandResponseEnvelope(
                        protocol_version=envelope.protocol_version,
                        request_id=envelope.request_id,
                        status="error",
                        error=ProtocolErrorDetail(
                            code="EMERGENCY_CUTOFF_ACTIVE",
                            message="Remote input is temporarily suspended by the local user.",
                        ),
                    )
                    await websocket.send_text(err_resp.model_dump_json())
                    continue

                # 3. Handle telemetry subscription requests
                if envelope.action == "system.subscribe_telemetry":
                    connection_manager.telemetry_subscribers.add(websocket)
                    resp = CommandResponseEnvelope(
                        protocol_version=envelope.protocol_version,
                        request_id=envelope.request_id,
                        status="success",
                        data={"subscribed": True, "cadence_ms": 1000},
                    )
                    await websocket.send_text(resp.model_dump_json())
                    continue
                elif envelope.action == "system.unsubscribe_telemetry":
                    connection_manager.telemetry_subscribers.discard(websocket)
                    resp = CommandResponseEnvelope(
                        protocol_version=envelope.protocol_version,
                        request_id=envelope.request_id,
                        status="success",
                        data={"subscribed": False},
                    )
                    await websocket.send_text(resp.model_dump_json())
                    continue

                # 4. Dispatch standard command
                response_envelope = await command_dispatcher.dispatch(
                    envelope=envelope,
                    client_ip=client_ip,
                    authenticated_device=device,
                )
                await websocket.send_text(response_envelope.model_dump_json())

        except WebSocketDisconnect:
            await connection_manager.disconnect(websocket)
        except Exception as e:
            logger.error("Unexpected error in websocket session: %s", e, exc_info=True)
            await connection_manager.disconnect(websocket)

    return app


class ServerRunner:
    """Controls the background Uvicorn server thread for the PySide6 desktop GUI."""

    def __init__(self, host: str | None = None, port: int | None = None, enable_tls: bool = True):
        self.host = host or settings.host
        self.port = port or settings.port
        self.enable_tls = enable_tls
        self.app = create_app()
        self.server: Optional[uvicorn.Server] = None
        self._thread: Optional[threading.Thread] = None
        self._stop_event = threading.Event()

    def start(self) -> None:
        """Starts the server in a dedicated daemon thread."""
        if self._thread and self._thread.is_alive():
            logger.warning("Server is already running.")
            return

        self._stop_event.clear()
        self._thread = threading.Thread(target=self._run_server, daemon=True)
        self._thread.start()
        logger.info("Server runner thread initiated on %s:%d", self.host, self.port)

    def _run_server(self) -> None:
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)

        try:
            ssl_cert = str(settings.tls_cert_path) if self.enable_tls else None
            ssl_key = str(settings.tls_key_path) if self.enable_tls else None

            if self.enable_tls:
                tls_manager.get_or_create_certificate()

            # Use log_config=None so Uvicorn never invokes DefaultFormatter.isatty()
            # when running under PyInstaller windowed mode (console=False, stdout=None).
            config = uvicorn.Config(
                app=self.app,
                host=self.host,
                port=self.port,
                log_config=None,
                log_level=settings.log_level.lower(),
                ssl_certfile=ssl_cert,
                ssl_keyfile=ssl_key,
                loop="asyncio",
                lifespan="on",
            )
            self.server = uvicorn.Server(config)
            loop.run_until_complete(self.server.serve())
        except Exception as e:
            logger.exception("API Server failed to start or crashed: %s", e)
            app_state.set_server_running(False)
        finally:
            try:
                loop.close()
            except Exception:
                pass

    def stop(self) -> None:
        """Stops the server gracefully."""
        if self.server:
            self.server.should_exit = True
            app_state.set_server_running(False)
            logger.info("Stopping Uvicorn server...")
        if self._thread:
            self._thread.join(timeout=3.0)
            self._thread = None
            logger.info("Server thread terminated.")
