"""Screen Mirroring & Live Stream Configuration View."""

import base64
from PySide6.QtCore import Qt, QTimer
from PySide6.QtGui import QGuiApplication, QPixmap
from PySide6.QtWidgets import (
    QComboBox,
    QFrame,
    QHBoxLayout,
    QLabel,
    QScrollArea,
    QSlider,
    QVBoxLayout,
    QWidget,
)

from app.core.application_state import app_state
from app.modules.screen_capture.service import screen_service
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassStatusIndicator, GlassToggle


class ScreenMirrorView(QWidget):
    """Configures screen capture transport, resolution, quality, and shows live snapshot preview."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_status)
        self.timer.start(2000)

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setFrameShape(QFrame.Shape.NoFrame)

        root = QWidget()
        layout = QVBoxLayout(root)
        layout.setContentsMargins(6, 6, 10, 16)
        layout.setSpacing(14)

        p = glass_theme.palette
        cfg = app_state.get_screen_config()

        # Header
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.secondary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)
        left = QVBoxLayout()
        title = QLabel("Screen Mirroring Management")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        sub = QLabel("Adaptive JPEG WebSocket transport defaults, display selection, and stream access gate")
        sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(sub)
        hl.addLayout(left, 1)

        self.stream_pill = GlassStatusIndicator("STREAM READY" if cfg["enabled"] else "STREAM PAUSED", "success" if cfg["enabled"] else "warning")
        self.webrtc_pill = GlassStatusIndicator("WEBRTC: PHASE B", "info")
        hl.addWidget(self.stream_pill)
        hl.addWidget(self.webrtc_pill)
        layout.addWidget(hdr)

        # Config + Live Preview Side-by-Side
        body = QHBoxLayout()
        body.setSpacing(14)

        # Left Config Card
        cfg_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        cl = QVBoxLayout(cfg_card)
        cl.setContentsMargins(18, 16, 18, 16)
        cl.setSpacing(12)

        enable_row = QHBoxLayout()
        enable_lbl = QLabel("Allow Remote Screen Capture")
        enable_lbl.setStyleSheet(f"font-weight: 600; color: {p.text_primary}; background: transparent;")
        self.enable_toggle = GlassToggle(checked=bool(cfg["enabled"]))
        self.enable_toggle.toggled.connect(self._apply_config)
        enable_row.addWidget(enable_lbl)
        enable_row.addStretch()
        enable_row.addWidget(self.enable_toggle)
        cl.addLayout(enable_row)

        # Monitor Selector
        cl.addWidget(QLabel("Target Display Monitor"))
        self.monitor_combo = QComboBox()
        screens = QGuiApplication.screens() or []
        if screens:
            for idx, scr in enumerate(screens):
                geo = scr.geometry()
                self.monitor_combo.addItem(f"Display {idx + 1}: {scr.name()} ({geo.width()}×{geo.height()})", idx)
        else:
            self.monitor_combo.addItem("Primary Display (1920×1080)", 0)
        self.monitor_combo.currentIndexChanged.connect(self._apply_config)
        cl.addWidget(self.monitor_combo)

        # Resolution & FPS
        cl.addWidget(QLabel("Max Stream Resolution"))
        self.res_combo = QComboBox()
        self.res_combo.addItems(["854x480", "1280x720", "1920x1080"])
        self.res_combo.setCurrentText(str(cfg.get("resolution", "1280x720")))
        self.res_combo.currentTextChanged.connect(self._apply_config)
        cl.addWidget(self.res_combo)

        cl.addWidget(QLabel("Target Frame Rate (FPS)"))
        self.fps_combo = QComboBox()
        self.fps_combo.addItems(["5", "10", "15", "20"])
        self.fps_combo.setCurrentText(str(cfg.get("fps", 10)))
        self.fps_combo.currentTextChanged.connect(self._apply_config)
        cl.addWidget(self.fps_combo)

        self.quality_lbl = QLabel(f"JPEG Compression Quality: {cfg.get('quality', 70)}%")
        cl.addWidget(self.quality_lbl)
        self.quality_slider = QSlider(Qt.Orientation.Horizontal)
        self.quality_slider.setRange(25, 95)
        self.quality_slider.setValue(int(cfg.get("quality", 70)))
        self.quality_slider.valueChanged.connect(self._on_quality_changed)
        cl.addWidget(self.quality_slider)

        self.stats_lbl = QLabel("Transport: Adaptive JPEG over WSS  •  Hardware Accel: PIL/GDI Desktop Grab")
        self.stats_lbl.setWordWrap(True)
        self.stats_lbl.setStyleSheet(f"color: {p.text_secondary}; font-size: 12px; background: transparent;")
        cl.addWidget(self.stats_lbl)
        cl.addStretch()
        body.addWidget(cfg_card, 1)

        # Right Live Preview Card
        prev_card = GlassCard(level=GlassLevel.STANDARD, radius=18, accent_color=p.primary_accent)
        pl = QVBoxLayout(prev_card)
        pl.setContentsMargins(18, 16, 18, 16)
        pl.setSpacing(10)

        p_hdr = QHBoxLayout()
        p_title = QLabel("LIVE CAPTURE PREVIEW")
        p_title.setStyleSheet(f"font-size: 11px; font-weight: 700; letter-spacing: 0.8px; color: {p.text_secondary}; background: transparent;")
        preview_btn = GlassButton("Capture Snapshot", variant="primary")
        preview_btn.clicked.connect(self.capture_preview)
        p_hdr.addWidget(p_title)
        p_hdr.addStretch()
        p_hdr.addWidget(preview_btn)
        pl.addLayout(p_hdr)

        self.preview_label = QLabel("Click 'Capture Snapshot' to preview the live stream output.")
        self.preview_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.preview_label.setMinimumSize(400, 240)
        self.preview_label.setStyleSheet(
            f"background: rgba(8,12,24,0.75); border: 1px solid {p.glass_border}; border-radius: 14px; color: {p.text_muted};"
        )
        pl.addWidget(self.preview_label, 1)
        body.addWidget(prev_card, 1)

        layout.addLayout(body)
        layout.addStretch()

        scroll.setWidget(root)
        outer.addWidget(scroll)

    def _on_quality_changed(self, value: int) -> None:
        self.quality_lbl.setText(f"JPEG Compression Quality: {value}%")
        self._apply_config()

    def _apply_config(self) -> None:
        enabled = self.enable_toggle.isChecked()
        app_state.update_screen_config(
            enabled=enabled,
            monitor_index=self.monitor_combo.currentData() or 0,
            resolution=self.res_combo.currentText(),
            fps=int(self.fps_combo.currentText() or "10"),
            quality=self.quality_slider.value(),
        )
        self.stream_pill.set_status("STREAM READY" if enabled else "STREAM DISABLED", "success" if enabled else "warning")

    def capture_preview(self) -> None:
        cfg = app_state.get_screen_config()
        if not cfg.get("enabled", True):
            self.preview_label.setText("Screen streaming is currently disabled.")
            return
        try:
            res_parts = str(cfg.get("resolution", "1280x720")).split("x")
            mw, mh = int(res_parts[0]), int(res_parts[1])
            frame = screen_service.capture_frame_base64(quality=int(cfg["quality"]), max_width=mw, max_height=mh)
            raw = base64.b64decode(frame["image_base64"])
            pm = QPixmap()
            pm.loadFromData(raw, "JPEG")
            scaled = pm.scaled(self.preview_label.size(), Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation)
            self.preview_label.setPixmap(scaled)
            self.refresh_status()
        except Exception as exc:
            self.preview_label.setText(f"Preview unavailable: {exc}")

    def refresh_status(self) -> None:
        cfg = app_state.get_screen_config()
        sessions = app_state.active_sessions_count
        last_kb = round(cfg.get("last_size_bytes", 0) / 1024.0, 1)
        last_ts = cfg.get("last_capture_at") or "None yet"
        self.stats_lbl.setText(
            f"Transport: Adaptive JPEG over WSS  •  Active Viewers: {sessions}\n"
            f"Last Frame: {cfg.get('resolution')} ({last_kb} KB)  •  Updated: {last_ts[:19]}"
        )
