package com.nexusremote.core.constants

object ProtocolConstants {
    const val PROTOCOL_VERSION = "1.0"
    const val DEFAULT_PORT = 8443
    const val MDNS_SERVICE_TYPE = "_nexus-remote._tcp."
    const val WS_CONTROL_PATH = "/ws/v1/control"

    // Command Actions matching app/bootstrap.py & app/api/server.py
    const val ACTION_AUTH_HANDSHAKE = "auth.handshake"

    // System
    const val ACTION_SYSTEM_GET_METRICS = "system.get_metrics"
    const val ACTION_SYSTEM_SUBSCRIBE_TELEMETRY = "system.subscribe_telemetry"
    const val ACTION_SYSTEM_UNSUBSCRIBE_TELEMETRY = "system.unsubscribe_telemetry"
    const val EVENT_TELEMETRY_UPDATE = "telemetry.update"

    // Input
    const val ACTION_INPUT_MOUSE_MOVE = "input.mouse_move"
    const val ACTION_INPUT_MOUSE_CLICK = "input.mouse_click"
    const val ACTION_INPUT_MOUSE_PRESS = "input.mouse_press"
    const val ACTION_INPUT_MOUSE_RELEASE = "input.mouse_release"
    const val ACTION_INPUT_MOUSE_SCROLL = "input.mouse_scroll"
    const val ACTION_INPUT_KEY_PRESS = "input.key_press"
    const val ACTION_INPUT_TYPE_TEXT = "input.type_text"

    // Screen
    const val ACTION_SCREEN_CAPTURE_FRAME = "screen.capture_frame"

    // Files
    const val ACTION_FILE_LIST_ROOTS = "file.list_roots"
    const val ACTION_FILE_LIST_DIRECTORY = "file.list_directory"
    const val ACTION_FILE_GET_METADATA = "file.get_metadata"
    const val ACTION_FILE_CREATE_FOLDER = "file.create_folder"
    const val ACTION_FILE_DELETE_ITEM = "file.delete_item"
    const val ACTION_FILE_RENAME_ITEM = "file.rename_item"

    // Power
    const val ACTION_POWER_LOCK = "power.lock"
    const val ACTION_POWER_SLEEP = "power.sleep"
    const val ACTION_POWER_REQUEST_SHUTDOWN = "power.request_shutdown_token"
    const val ACTION_POWER_CONFIRM_SHUTDOWN = "power.confirm_shutdown"
    const val ACTION_POWER_REQUEST_RESTART = "power.request_restart_token"
    const val ACTION_POWER_CONFIRM_RESTART = "power.confirm_restart"

    // Applications
    const val ACTION_APP_LIST_RUNNING = "app.list_running"
    const val ACTION_APP_LIST_APPROVED = "app.list_approved"
    const val ACTION_APP_LAUNCH = "app.launch"
    const val ACTION_APP_WINDOW_ACTION = "app.window_action"

    // Media
    const val ACTION_MEDIA_VOLUME_UP = "media.volume_up"
    const val ACTION_MEDIA_VOLUME_DOWN = "media.volume_down"
    const val ACTION_MEDIA_VOLUME_MUTE = "media.volume_mute"
    const val ACTION_MEDIA_PLAY_PAUSE = "media.play_pause"
    const val ACTION_MEDIA_NEXT_TRACK = "media.next_track"
    const val ACTION_MEDIA_PREV_TRACK = "media.previous_track"
    const val ACTION_MEDIA_STOP = "media.stop"

    // Clipboard
    const val ACTION_CLIPBOARD_GET = "clipboard.get_text"
    const val ACTION_CLIPBOARD_SET = "clipboard.set_text"
    const val MAX_CLIPBOARD_BYTES = 65536

    // Runtime RBAC Permission Scopes (app/security/rbac.py)
    const val SCOPE_SYSTEM = "system"
    const val SCOPE_INPUT = "input"
    const val SCOPE_FILES = "files"
    const val SCOPE_APPS = "apps"
    const val SCOPE_POWER = "power"
    const val SCOPE_MEDIA = "media"
    const val SCOPE_CLIPBOARD = "clipboard"
    const val SCOPE_SCREEN = "screen"
}
