"""Application bootstrap: registers command handlers, ensures db setup, and seeds defaults."""

import logging
import os
import sys
from pathlib import Path

from app.core.command_dispatcher import command_dispatcher
from app.database.database import db_manager
from app.database.repositories.directory_repo import DirectoryRepository
from app.database.repositories.device_repo import DeviceRepository
from app.security.tls import tls_manager
from app.core.application_state import app_state

# Import all module handlers
from app.modules.system_monitor import handle_get_metrics
from app.modules.mouse_keyboard import (
    handle_mouse_move,
    handle_mouse_click,
    handle_mouse_press,
    handle_mouse_release,
    handle_mouse_scroll,
    handle_key_press,
    handle_type_text,
)
from app.modules.power_manager import (
    handle_power_lock,
    handle_power_sleep,
    handle_request_shutdown_token,
    handle_request_restart_token,
    handle_confirm_shutdown,
    handle_confirm_restart,
)
from app.modules.media_control import (
    handle_volume_up,
    handle_volume_down,
    handle_volume_mute,
    handle_play_pause,
    handle_next_track,
    handle_prev_track,
    handle_media_stop,
)
from app.modules.file_manager import (
    handle_file_list_roots,
    handle_file_list_directory,
    handle_file_get_metadata,
    handle_file_create_folder,
    handle_file_delete_item,
    handle_file_rename_item,
)
from app.modules.app_manager import (
    handle_app_list_running,
    handle_app_list_approved,
    handle_app_launch,
    handle_app_window_action,
)
from app.modules.screen_capture import handle_capture_frame
from app.modules.clipboard import handle_clipboard_get, handle_clipboard_set

logger = logging.getLogger(__name__)


def register_all_command_handlers() -> None:
    """Registers all 10 module handlers with the central command dispatcher."""
    # Module 3: System
    command_dispatcher.register_handler("system.get_metrics", handle_get_metrics)

    # Module 4: Input
    command_dispatcher.register_handler("input.mouse_move", handle_mouse_move)
    command_dispatcher.register_handler("input.mouse_click", handle_mouse_click)
    command_dispatcher.register_handler("input.mouse_press", handle_mouse_press)
    command_dispatcher.register_handler("input.mouse_release", handle_mouse_release)
    command_dispatcher.register_handler("input.mouse_scroll", handle_mouse_scroll)
    command_dispatcher.register_handler("input.key_press", handle_key_press)
    command_dispatcher.register_handler("input.type_text", handle_type_text)

    # Module 7: Power
    command_dispatcher.register_handler("power.lock", handle_power_lock)
    command_dispatcher.register_handler("power.sleep", handle_power_sleep)
    command_dispatcher.register_handler("power.request_shutdown_token", handle_request_shutdown_token)
    command_dispatcher.register_handler("power.request_restart_token", handle_request_restart_token)
    command_dispatcher.register_handler("power.confirm_shutdown", handle_confirm_shutdown)
    command_dispatcher.register_handler("power.confirm_restart", handle_confirm_restart)

    # Module 9: Media
    command_dispatcher.register_handler("media.volume_up", handle_volume_up)
    command_dispatcher.register_handler("media.volume_down", handle_volume_down)
    command_dispatcher.register_handler("media.volume_mute", handle_volume_mute)
    command_dispatcher.register_handler("media.play_pause", handle_play_pause)
    command_dispatcher.register_handler("media.next_track", handle_next_track)
    command_dispatcher.register_handler("media.previous_track", handle_prev_track)
    command_dispatcher.register_handler("media.stop", handle_media_stop)

    # Module 6: Files
    command_dispatcher.register_handler("file.list_roots", handle_file_list_roots)
    command_dispatcher.register_handler("file.list_directory", handle_file_list_directory)
    command_dispatcher.register_handler("file.get_metadata", handle_file_get_metadata)
    command_dispatcher.register_handler("file.create_folder", handle_file_create_folder)
    command_dispatcher.register_handler("file.delete_item", handle_file_delete_item)
    command_dispatcher.register_handler("file.rename_item", handle_file_rename_item)

    # Module 8: Apps
    command_dispatcher.register_handler("app.list_running", handle_app_list_running)
    command_dispatcher.register_handler("app.list_approved", handle_app_list_approved)
    command_dispatcher.register_handler("app.launch", handle_app_launch)
    command_dispatcher.register_handler("app.window_action", handle_app_window_action)

    # Module 5: Screen
    command_dispatcher.register_handler("screen.capture_frame", handle_capture_frame)

    # Module 10: Clipboard
    command_dispatcher.register_handler("clipboard.get_text", handle_clipboard_get)
    command_dispatcher.register_handler("clipboard.set_text", handle_clipboard_set)

    logger.info("All 30 command handlers successfully registered with CommandDispatcher.")


def seed_default_permitted_directories() -> None:
    """Ensures at least one safe user directory is registered in permitted_directories."""
    with db_manager.get_session() as session:
        repo = DirectoryRepository(session)
        if not repo.list_all():
            # Add user documents directory or public documents
            user_docs = Path.home() / "Documents"
            if user_docs.exists():
                repo.add("My Documents", str(user_docs), is_read_only=False)
            public_docs = Path("C:/Users/Public/Documents")
            if public_docs.exists():
                repo.add("Public Documents", str(public_docs), is_read_only=False)
            logger.info("Seeded default permitted directories.")


def bootstrap_application() -> None:
    """Complete application bootstrap routine."""
    from app.config import settings
    from app.modules.system_monitor import system_monitor_service

    log_path = settings.logs_dir / "nexus_agent.log"
    log_path.parent.mkdir(parents=True, exist_ok=True)
    handlers = [logging.FileHandler(log_path, encoding="utf-8")]
    if sys.stdout is not None:
        handlers.append(logging.StreamHandler(sys.stdout))

    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
        handlers=handlers,
        force=True,
    )
    logger.info("Bootstrapping NEXUS Remote Host Agent v%s...", settings.version)

    # 1. Database tables
    db_manager.create_all_tables()

    # 2. Seed initial directories
    seed_default_permitted_directories()

    # 3. TLS setup
    cert_path, key_path, fingerprint = tls_manager.get_or_create_certificate()
    app_state.tls_fingerprint = fingerprint

    # 4. Load persistent settings & count paired devices
    import json as _json
    from app.database.repositories.settings_repo import SettingsRepository
    with db_manager.get_session() as session:
        dev_repo = DeviceRepository(session)
        app_state.update_paired_count(len(dev_repo.list_all()))
        s_repo = SettingsRepository(session)
        raw_cfg = s_repo.get("agent_runtime_config")
        if raw_cfg:
            try:
                parsed = _json.loads(raw_cfg)
                if "port" in parsed:
                    settings.port = int(parsed["port"])
                if "enable_tls" in parsed:
                    settings.enable_tls = bool(parsed["enable_tls"])
                if "pairing_timeout_seconds" in parsed:
                    settings.pairing_timeout_seconds = int(parsed["pairing_timeout_seconds"])
                if "input_rate_limit_per_second" in parsed:
                    settings.input_rate_limit_per_second = int(parsed["input_rate_limit_per_second"])
                if "max_concurrent_sessions" in parsed:
                    settings.max_concurrent_sessions = int(parsed["max_concurrent_sessions"])
            except Exception as cfg_err:
                logger.warning("Failed to restore saved runtime config: %s", cfg_err)

    # 5. Populate initial telemetry snapshot immediately for UI display
    try:
        system_monitor_service.get_metrics_snapshot()
    except Exception as e:
        logger.warning("Initial telemetry snapshot failed: %s", e)

    # 6. Register all RPC command handlers
    register_all_command_handlers()

    logger.info("NEXUS Remote Bootstrap completed.")
