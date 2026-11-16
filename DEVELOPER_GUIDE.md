# NEXUS Remote — Developer & Android Integration Guide
**Version:** 1.0.0  
**Target Client:** NEXUS Mobile Application (Flutter / Android Kotlin)  

---

## 1. Project Organization & Modular Architecture

```
NEXUS-REMOTE/
├── app/
│   ├── main.py                     # Primary entrypoint (CLI & Qt App)
│   ├── bootstrap.py                # Database seeding, cert generation & RPC handler binding
│   ├── config.py                   # Pydantic Settings & LocalAppData resolution
│   │
│   ├── api/
│   │   ├── server.py               # FastAPI application, CORS, and WebSocket gateway
│   │   ├── websocket.py            # Active session pool, authentication, telemetry broadcast
│   │   ├── routes/                 # REST endpoints (discovery, pairing, files)
│   │   └── schemas/                # Pydantic v2 JSON-RPC protocol message envelopes
│   │
│   ├── core/
│   │   ├── command_dispatcher.py   # Central RPC routing, rate limiting & replay protection
│   │   ├── application_state.py    # Thread-safe global state & telemetry cache
│   │   └── event_manager.py        # Asynchronous pub/sub event bus
│   │
│   ├── modules/                    # Self-contained Windows Integration Services
│   │   ├── system_monitor/         # psutil hardware metrics gathering
│   │   ├── mouse_keyboard/         # Win32 SendInput & mouse_event synthetic input
│   │   ├── screen_capture/         # Desktop snapshot capture & JPEG compression
│   │   ├── file_manager/           # Canonical path sandboxing & directory management
│   │   ├── power_manager/          # Lock, sleep, and 2-step challenge shutdown/restart
│   │   ├── app_manager/            # Running window enumeration & approved app launcher
│   │   ├── media_control/          # Win32 virtual media & volume keys
│   │   └── clipboard/              # Windows clipboard synchronization
│   │
│   ├── security/
│   │   ├── crypto.py               # PRNG, SHA-256, HMAC, and PIN utilities
│   │   ├── dpapi.py                # Windows DPAPI (CryptProtectData) integration
│   │   ├── tls.py                  # Self-signed X.509 certificate generator
│   │   ├── pairing.py              # QR token generation & desktop approval lifecycle
│   │   ├── rbac.py                 # Role-Based Access Control matrix
│   │   ├── rate_limiter.py         # Token-bucket rate limiter per IP / device
│   │   └── audit.py                # Immutable SQLite security audit logger
│   │
│   ├── database/
│   │   ├── database.py             # SQLite WAL engine & scoped sessions
│   │   ├── models.py               # SQLAlchemy 2.0 ORM entities
│   │   └── repositories/           # Repository pattern data access layer
│   │
│   ├── networking/
│   │   └── lan_discovery.py        # Zeroconf / mDNS service advertiser
│   │
│   └── ui/                         # PySide6 Modern Dark GUI
│       ├── main_window.py          # Sidebar navigation & stacked view container
│       ├── tray_manager.py         # System tray controller & notifications
│       ├── styles/                 # QSS dark theme stylesheet
│       ├── widgets/                # StatCard, StatusPill reusable widgets
│       └── views/                  # Dashboard, Pairing, Devices, Logs, Settings, Apps
```

---

## 2. Android Client Integration Workflow

The future Android mobile client (Flutter or native Kotlin) connects to NEXUS Remote in 4 standardized steps:

### Step 1: Local Discovery
The desktop agent announces its presence on the local Wi-Fi subnet using mDNS:
* **Service Type:** `_nexus-remote._tcp.local.`
* **Properties:** `{"version": "1.0", "tls_fingerprint": "...", "hostname": "..."}`
* Android clients can browse mDNS services using `nsdManager` on Android or the `multicast_dns` package in Flutter.

Alternatively, the mobile user simply scans the QR code on the desktop screen.

### Step 2: The Pairing Handshake
The QR code encodes a JSON payload:
```json
{
  "v": "1.0",
  "host": "192.168.1.15",
  "port": 8443,
  "fps": "44:BB:11:D7:30:75:9A:CB:...",
  "token": "dGhpcy1pcy1hbi1lcGhlbWVyYWwtdG9rZW4",
  "pin": "492018",
  "pc": "TITAN-WORKSTATION",
  "exp": "2026-11-16T18:30:00Z"
}
```

The mobile client validates the TLS certificate fingerprint and initiates pairing:
```http
POST https://192.168.1.15:8443/api/v1/pairing/request
Content-Type: application/json

{
  "token": "dGhpcy1pcy1hbi1lcGhlbWVyYWwtdG9rZW4",
  "pin": "492018",
  "client_name": "Google Pixel 8 Pro",
  "client_id": "unique-client-guid-or-public-key-hash",
  "public_key_pem": "-----BEGIN PUBLIC KEY-----\n..."
}
```

Response:
```json
{
  "status": "pending_approval",
  "message": "Pairing request presented on desktop screen. Awaiting user authorization.",
  "approval_id": "req-981240"
}
```

The mobile client polls `GET /api/v1/pairing/status/req-981240` until the desktop user clicks **Approve**, which returns:
```json
{
  "status": "approved",
  "message": "Pairing approved by desktop user.",
  "approval_id": "req-981240",
  "data": {
    "device_secret": "securely-generated-permanent-device-secret",
    "client_id": "unique-client-guid-or-public-key-hash"
  }
}
```
The mobile app stores `device_secret` securely in `EncryptedSharedPreferences` (Android) or `flutter_secure_storage`.

### Step 3: Establishing the Encrypted WebSocket Session
Connect via `wss://192.168.1.15:8443/ws/v1/control`.

The **very first message** sent by the mobile app must be the `auth.handshake` command:
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "auth-step-1",
  "device_id": "unique-client-guid-or-public-key-hash",
  "action": "auth.handshake",
  "payload": {
    "auth_token": "securely-generated-permanent-device-secret"
  }
}
```

Agent Response:
```json
{
  "protocol_version": "1.0",
  "message_type": "response",
  "request_id": "auth-step-1",
  "status": "success",
  "data": {
    "session_id": "550e8400-e29b-41d4-a716-446655440000",
    "device_name": "Google Pixel 8 Pro",
    "permissions": ["system", "input", "files", "apps", "power", "media", "clipboard", "screen"],
    "server_time": "2026-11-16T00:30:00Z"
  }
}
```

### Step 4: Issuing Real-Time Commands

#### Move Mouse:
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "req-mouse-1",
  "device_id": "client-id",
  "action": "input.mouse_move",
  "payload": { "mode": "relative", "dx": 15, "dy": -8 }
}
```

#### Left Click:
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "req-mouse-2",
  "device_id": "client-id",
  "action": "input.mouse_click",
  "payload": { "button": "left", "double": false }
}
```

#### Media Volume Up:
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "req-vol-1",
  "device_id": "client-id",
  "action": "media.volume_up",
  "payload": { "steps": 2 }
}
```

#### Subscribe to Live Telemetry Stream (1Hz):
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "req-sub-1",
  "device_id": "client-id",
  "action": "system.subscribe_telemetry",
  "payload": {}
}
```
The desktop agent will stream events:
```json
{
  "protocol_version": "1.0",
  "message_type": "event",
  "event_type": "telemetry.update",
  "data": {
    "cpu_percent": 14.2,
    "cpu_count": 16,
    "ram_used_gb": 8.4,
    "ram_total_gb": 32.0,
    "ram_percent": 26.2,
    "net_sent_kbps": 12.0,
    "net_recv_kbps": 45.2,
    "battery_percent": null,
    "uptime_seconds": 124800
  }
}
```
