# NEXUS Remote — API & Command Protocol Specification
**Document:** API_SPECIFICATION.md  
**Version:** 1.0.0  
**Protocols:** HTTPS (REST) & WSS (Secure WebSocket)  
**Encoding:** JSON UTF-8  

---

## 1. Protocol Architecture & Conventions

All communications between the NEXUS Remote Desktop Agent and mobile clients adhere to strict message envelopes.

### Standard Request Envelope (WebSocket & REST JSON-RPC)
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "c1f7b992-88d4-4a47-a7eb-29bcbb3f56f1",
  "device_id": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
  "action": "system.get_metrics",
  "timestamp": "2026-11-15T18:30:00.123Z",
  "payload": {}
}
```

### Standard Response Envelope
```json
{
  "protocol_version": "1.0",
  "message_type": "response",
  "request_id": "c1f7b992-88d4-4a47-a7eb-29bcbb3f56f1",
  "status": "success",
  "data": {},
  "timestamp": "2026-11-15T18:30:00.145Z"
}
```

### Standard Error Response Envelope
```json
{
  "protocol_version": "1.0",
  "message_type": "response",
  "request_id": "c1f7b992-88d4-4a47-a7eb-29bcbb3f56f1",
  "status": "error",
  "error": {
    "code": "PERMISSION_DENIED",
    "message": "Device is not authorized for power management operations.",
    "details": {
      "required_permission": "power"
    }
  },
  "timestamp": "2026-11-15T18:30:00.145Z"
}
```

---

## 2. REST Endpoints

### 2.1 Server Discovery & Info
- **Endpoint:** `GET /api/v1/discovery/info`
- **Auth Required:** No
- **Response:**
```json
{
  "status": "success",
  "data": {
    "agent_name": "NEXUS Remote",
    "version": "1.0.0",
    "hostname": "TITAN-WORKSTATION",
    "os": "Windows 11 Pro 64-bit",
    "tls_fingerprint_sha256": "4A:9B:C3:...",
    "pairing_mode_active": true
  }
}
```

### 2.2 Device Pairing Initiation
- **Endpoint:** `POST /api/v1/pairing/request`
- **Auth Required:** Valid Pairing Token or PIN
- **Request Body:**
```json
{
  "token": "ephemeral-pairing-token-string",
  "pin": "492018",
  "client_name": "Google Pixel 8 Pro",
  "client_id": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
  "public_key_pem": "-----BEGIN PUBLIC KEY-----\n..."
}
```
- **Response (Pending User Desktop Approval):**
```json
{
  "status": "pending_approval",
  "message": "Pairing request presented on desktop screen. Awaiting user authorization.",
  "approval_id": "req-981240"
}
```

### 2.3 Check Pairing Status
- **Endpoint:** `GET /api/v1/pairing/status/{approval_id}`
- **Response (Approved):**
```json
{
  "status": "approved",
  "data": {
    "device_secret": "securely-generated-device-shared-secret",
    "permissions": ["system", "input", "files", "apps", "power", "media", "clipboard"]
  }
}
```

---

## 3. Real-Time WebSocket Interface (`/ws/v1/control`)

### Connection Handshake
1. Client connects via `wss://<host>:<port>/ws/v1/control`
2. First message MUST be an `auth.handshake` command:
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "auth-1",
  "device_id": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
  "action": "auth.handshake",
  "payload": {
    "auth_token": "client-shared-secret-or-signed-challenge"
  }
}
```
If auth fails or is not sent within 5 seconds, socket is closed with code `4401` (Unauthorized).

---

## 4. Complete Command Registry by Module

### Module 3: System Monitoring (`system.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `system.get_metrics` | `system` | Snapshot of CPU, RAM, Disk, Net, Battery | `{}` |
| `system.subscribe_telemetry` | `system` | Streams 1Hz telemetry updates | `{"interval_ms": 1000}` |
| `system.unsubscribe_telemetry` | `system` | Stops streaming telemetry | `{}` |

### Module 4: Remote Input (`input.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `input.mouse_move` | `input` | Relative delta or absolute move | `{"mode": "relative", "dx": -15, "dy": 25}` |
| `input.mouse_click` | `input` | Mouse button click | `{"button": "left", "double": false}` |
| `input.mouse_press` | `input` | Mouse button down | `{"button": "left"}` |
| `input.mouse_release`| `input` | Mouse button up | `{"button": "left"}` |
| `input.mouse_scroll` | `input` | Scroll vertical or horizontal | `{"delta_x": 0, "delta_y": -120}` |
| `input.key_press` | `input` | Virtual key press | `{"vk_code": 13, "modifiers": ["ctrl"]}` |
| `input.type_text` | `input` | Synthetic text typing | `{"text": "Hello World!"}` |

### Module 5: Screen Capture (`screen.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `screen.capture_frame`| `screen` | Requests single JPEG screenshot | `{"display_index": 0, "quality": 75, "max_width": 1280}` |

### Module 6: Sandboxed File Manager (`file.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `file.list_roots` | `file` | Lists user-permitted root directories | `{}` |
| `file.list_directory` | `file` | Lists contents of permitted folder | `{"path": "C:\\Users\\User\\Documents\\Reports"}` |
| `file.get_metadata` | `file` | Size, modified date, hash | `{"path": "C:\\Users\\User\\Documents\\file.pdf"}` |
| `file.create_folder` | `file` | Creates directory in permitted tree | `{"parent_path": "...", "folder_name": "New"}` |
| `file.delete_item` | `file` | Deletes file with confirmation | `{"path": "...", "confirm": true}` |
| `file.rename_item` | `file` | Renames permitted file | `{"path": "...", "new_name": "..."}` |

### Module 7: Power Management (`power.*`)
| Action | Permission | Description | Confirmation Required |
| :--- | :--- | :--- | :--- |
| `power.lock` | `power` | Calls `LockWorkStation()` | No |
| `power.sleep` | `power` | Calls `SetSuspendState()` | No |
| `power.request_shutdown_token`| `power` | Generates 10-second single-use challenge | No |
| `power.confirm_shutdown`| `power` | Executes shutdown with token | Yes (`challenge_token`) |
| `power.confirm_restart` | `power` | Executes restart with token | Yes (`challenge_token`) |

### Module 8: Application Management (`app.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `app.list_running` | `app` | Lists visible top-level windows | `{}` |
| `app.list_approved` | `app` | Lists approved launcher registry | `{}` |
| `app.launch` | `app` | Launches approved app by ID | `{"app_id": "notepad"}` |
| `app.window_action` | `app` | Minimize, Maximize, Restore, Close | `{"hwnd": 196832, "action": "minimize"}` |

### Module 9: Media Management (`media.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `media.volume_up` | `media` | Increments master volume | `{}` |
| `media.volume_down` | `media` | Decrements master volume | `{}` |
| `media.volume_mute` | `media` | Toggles mute state | `{}` |
| `media.play_pause` | `media` | Toggles media playback | `{}` |
| `media.next_track` | `media` | Advances track | `{}` |
| `media.previous_track`| `media` | Previous track | `{}` |

### Module 10: Clipboard Management (`clipboard.*`)
| Action | Permission | Description | Sample Payload |
| :--- | :--- | :--- | :--- |
| `clipboard.get_text` | `clipboard` | Reads sanitized clipboard text | `{}` |
| `clipboard.set_text` | `clipboard` | Writes text to Windows clipboard | `{"text": "Copied from phone"}` |
