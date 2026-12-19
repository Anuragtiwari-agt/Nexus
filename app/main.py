"""Main desktop entrypoint for NEXUS Remote Desktop Agent."""

import argparse
import asyncio
import logging
import os
import sys
from PySide6.QtCore import Qt
from PySide6.QtWidgets import QApplication

from app.bootstrap import bootstrap_application
from app.config import settings
from app.api.server import ServerRunner
from app.networking.lan_discovery import lan_discovery
from app.ui.main_window import MainWindow
from app.ui.styles.glass_theme import glass_theme
from app.ui.tray_manager import SystemTrayManager

logger = logging.getLogger("NEXUSRemote")


def _ensure_std_streams() -> None:
    """In PyInstaller windowed builds (console=False), sys.stdout/stderr are None.

    Redirect None streams to a log file (or os.devnull) so uvicorn/logging never crash
    calling .isatty() or writing output.
    """
    if sys.stdout is not None and sys.stderr is not None:
        return
    try:
        log_file = settings.logs_dir / "nexus_stdout.log"
        stream = open(log_file, "a", encoding="utf-8", buffering=1)
    except Exception:
        stream = open(os.devnull, "w", encoding="utf-8")
    if sys.stdout is None:
        sys.stdout = stream
    if sys.stderr is None:
        sys.stderr = stream


def parse_args():
    parser = argparse.ArgumentParser(description="NEXUS Remote - Windows Desktop Host Agent")
    parser.add_argument("--minimized", action="store_true", help="Start minimized to the system tray")
    parser.add_argument("--port", type=int, default=None, help="Override server port")
    parser.add_argument("--no-tls", action="store_true", help="Disable TLS (Not recommended)")
    return parser.parse_args()


def main():
    _ensure_std_streams()
    args = parse_args()

    # 1. Bootstrap Database, Settings, Certs, and RPC Handlers
    bootstrap_application()

    if args.port:
        settings.port = args.port
    if args.no_tls:
        settings.enable_tls = False

    # 2. Start Communication Server in Background Thread
    server_runner = ServerRunner(
        host=settings.host,
        port=settings.port,
        enable_tls=settings.enable_tls,
    )
    server_runner.start()

    # 3. Start mDNS LAN discovery
    lan_discovery.start()

    # 4. Initialize PySide6 GUI Application with crisp High-DPI scaling
    QApplication.setHighDpiScaleFactorRoundingPolicy(
        Qt.HighDpiScaleFactorRoundingPolicy.PassThrough
    )
    qt_app = QApplication(sys.argv)
    qt_app.setApplicationName(settings.app_name)
    qt_app.setApplicationVersion(settings.version)
    qt_app.setQuitOnLastWindowClosed(False)  # Keep running in system tray
    glass_theme.load_from_db()

    # 5. Create Main Window and System Tray Controller
    window = MainWindow(server_runner=server_runner)
    tray = SystemTrayManager(main_window=window, server_runner=server_runner)

    if not args.minimized:
        window.show()

    logger.info("NEXUS Remote application GUI started successfully.")

    # 6. Run Qt Event Loop
    exit_code = qt_app.exec()

    # 7. Graceful Shutdown Cleanup
    logger.info("Application shutting down...")
    server_runner.stop()
    lan_discovery.stop()

    sys.exit(exit_code)


if __name__ == "__main__":
    main()
