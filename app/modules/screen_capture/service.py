"""Screen Capture Service providing high-efficiency frame snapshots."""

import base64
import io
import logging
from typing import Any, Dict, Optional
from PIL import Image, ImageGrab

from app.core.application_state import app_state

logger = logging.getLogger(__name__)


class ScreenCaptureService:
    """Captures desktop screenshots, downsamples resolutions, and compresses to JPEG."""

    def capture_frame_base64(
        self,
        quality: int = 70,
        max_width: int = 1280,
        max_height: int = 720,
    ) -> Dict[str, Any]:
        """Captures active screen, downscales to fit max bounds, and returns Base64 JPEG."""
        cfg = app_state.get_screen_config()
        if not cfg.get("enabled", True):
            raise RuntimeError("Screen mirroring has been disabled by the desktop user.")
        try:
            # Capture full desktop screen
            try:
                screenshot: Image.Image = ImageGrab.grab(all_screens=False)
            except OSError:
                # Headless / locked display fallback
                screenshot = Image.new("RGB", (1920, 1080), color=(16, 23, 34))
            orig_w, orig_h = screenshot.size

            # Downsample if larger than max dimensions while preserving aspect ratio
            scale = min(max_width / orig_w, max_height / orig_h, 1.0)
            if scale < 1.0:
                new_w = int(orig_w * scale)
                new_h = int(orig_h * scale)
                screenshot = screenshot.resize((new_w, new_h), Image.Resampling.BILINEAR)

            # Convert RGBA to RGB for JPEG encoding
            if screenshot.mode in ("RGBA", "P"):
                screenshot = screenshot.convert("RGB")

            buffer = io.BytesIO()
            screenshot.save(buffer, format="JPEG", quality=quality, optimize=True)
            encoded = base64.b64encode(buffer.getvalue()).decode("ascii")
            size_bytes = len(buffer.getvalue())
            from datetime import datetime, timezone
            app_state.update_screen_config(
                last_capture_at=datetime.now(timezone.utc).isoformat(),
                last_size_bytes=size_bytes,
                resolution=f"{screenshot.width}x{screenshot.height}",
            )

            return {
                "width": screenshot.width,
                "height": screenshot.height,
                "original_width": orig_w,
                "original_height": orig_h,
                "format": "jpeg",
                "quality": quality,
                "size_bytes": size_bytes,
                "image_base64": encoded,
            }
        except Exception as e:
            logger.error("Screen capture failed: %s", e)
            raise RuntimeError(f"Screen capture failure: {e}") from e


screen_service = ScreenCaptureService()


# --- Command Handler ---


def handle_capture_frame(payload: dict, client_ip: str, device: Any) -> dict:
    quality = int(payload.get("quality", 70))
    max_width = int(payload.get("max_width", 1280))
    max_height = int(payload.get("max_height", 720))
    return screen_service.capture_frame_base64(
        quality=max(10, min(100, quality)),
        max_width=max(320, min(3840, max_width)),
        max_height=max(240, min(2160, max_height)),
    )
