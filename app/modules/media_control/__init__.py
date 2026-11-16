"""Media control package."""

from app.modules.media_control.service import (
    media_service,
    handle_volume_up,
    handle_volume_down,
    handle_volume_mute,
    handle_play_pause,
    handle_next_track,
    handle_prev_track,
    handle_media_stop,
)

__all__ = [
    "media_service",
    "handle_volume_up",
    "handle_volume_down",
    "handle_volume_mute",
    "handle_play_pause",
    "handle_next_track",
    "handle_prev_track",
    "handle_media_stop",
]
