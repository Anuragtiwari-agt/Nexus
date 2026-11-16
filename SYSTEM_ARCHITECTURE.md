# NEXUS Remote — System Architecture Document
**Document:** SYSTEM_ARCHITECTURE.md  
**Version:** 1.0.0-PROPOSED  
**Author:** NEXUS Engineering Architecture Group  

---

## 1. Architectural Principles

NEXUS Remote follows a **Layered Clean Architecture** combined with an **Event-Driven Command Dispatcher pattern**:

1. **Separation of Concerns:** Zero mixing of Qt UI rendering, Windows API invocations, network sockets, and database persistence.
2. **Interface Isolation:** Every functional module is a self-contained service exposing a uniform asynchronous command execution contract.
3. **Defense in Depth:** Every incoming network byte must traverse Transport Encryption -> Authentication -> Rate Limiting -> Schema Validation -> Granular RBAC -> Safe Execution -> Audit Logging.
4. **Transport Agnosticism:** Core command processors do not know whether a command originated from a local WebSocket, a loopback test harness, or a future WebRTC data channel.

---

## 2. Seven-Layer Architecture Model

```
+-------------------------------------------------------------------------------------------------+
| 1. PRESENTATION LAYER (PySide6 / Qt)                                                            |
|    - MainWindow (Borderless / Native modern frame, Dark Theme, Sidebar Navigation)             |
|    - Views: DashboardView, PairingView, DevicesView, FilesView, AppsView, LogsView, SettingsView |
|    - SystemTrayManager (QSystemTrayIcon, context menu, background notification pills)           |
|    - QSS Styling & Assets Manager (Dark Palette, SVG Icons, Responsive Layouts)                 |
+-------------------------------------------------------------------------------------------------+
                                      | Qt Signals & Slots / Thread-Safe Callbacks
+-------------------------------------------------------------------------------------------------+
| 2. APPLICATION / BUSINESS LOGIC LAYER                                                           |
|    - ApplicationState (Central state store: server status, paired devices, telemetry cache)    |
|    - ServiceManager (Lifecycle orchestrator: start/stop services, health checks)                |
|    - EventManager (Internal publish/subscribe pubsub bus for decoupled event broadcast)         |
+-------------------------------------------------------------------------------------------------+
                                      | Service Invocations
+-------------------------------------------------------------------------------------------------+
| 3. COMMAND PROCESSING LAYER                                                                     |
|    - CommandDispatcher (Routes action strings "module.action" to registered handler methods)     |
|    - RequestValidator (Pydantic v2 schemas, type coercion, timestamp drift validation)          |
|    - RateLimiter (Per-device token-bucket algorithm, sliding window counters)                   |
|    - ReplayProtector (In-memory LRU cache of recent Request IDs to prevent replay attacks)       |
+-------------------------------------------------------------------------------------------------+
                                      | Authenticated Action Invocation
+-------------------------------------------------------------------------------------------------+
| 4. WINDOWS INTEGRATION LAYER (Independent Service Modules)                                      |
|    - SystemMonitorService  : psutil, CPU/RAM/Disk/Network/Battery metrics                       |
|    - InputManagerService   : Win32 SendInput (ctypes), absolute & relative mouse, keyboard VK |
|    - ScreenCaptureService  : Desktop screenshot capture, frame downsampling, JPEG encoding      |
|    - FileManagerService    : Sandboxed file browsing, chunked read/write, SHA-256 validation    |
|    - PowerManagerService   : Win32 LockWorkstation, PowrProf suspend, shutdown privilege tokens |
|    - AppManagerService     : Process enumeration, top-level window listing, WM_CLOSE           |
|    - MediaControlService   : Win32 virtual media keys (Volume, Play/Pause, Track nav)           |
|    - ClipboardService      : Synchronized text buffer with user authorization guard             |
+-------------------------------------------------------------------------------------------------+
                                      ^ Invocations from Network or UI
+-------------------------------------------------------------------------------------------------+
| 5. COMMUNICATION LAYER                                                                          |
|    - FastAPI Application & APIRouter (REST endpoints for pairing, discovery, file stream)       |
|    - WebSocketConnectionManager (Active WSS clients, connection pool, broadcast engine)         |
|    - LanDiscoveryService (mDNS / Zeroconf advertising `_nexus-remote._tcp.local.`)             |
|    - TlsManager (Self-signed certificate lifecycle, private key generation, DPAPI protection)   |
|    - ProtocolEnvelope (Serialization / deserialization of version 1.0 JSON messages)            |
+-------------------------------------------------------------------------------------------------+
                                      ^ Security Enforcement
+-------------------------------------------------------------------------------------------------+
| 6. SECURITY LAYER                                                                               |
|    - DeviceIdentityManager (Public/private key verification, SHA-256 device fingerprinting)     |
|    - PairingService (6-digit PIN generator, ephemeral HMAC token, desktop approval prompt)      |
|    - PermissionGatekeeper (RBAC matrix checking device permissions before command execution)   |
|    - AuditLoggerService (Asynchronous logging of security events, auth failures, command logs)  |
|    - DpapiEncryption (Windows CryptProtectData / CryptUnprotectData wrappers)                  |
+-------------------------------------------------------------------------------------------------+
                                      | Database Queries
+-------------------------------------------------------------------------------------------------+
| 7. PERSISTENCE LAYER                                                                            |
|    - SQLite Database Engine (WAL mode, foreign key constraints enabled)                         |
|    - SQLAlchemy 2.0 ORM Models (Device, Session, AuditLogEntry, Setting, PermittedFolder)      |
|    - Repositories (DeviceRepository, AuditLogRepository, SettingsRepository)                   |
+-------------------------------------------------------------------------------------------------+
```

---

## 3. Concurrency and Threading Architecture

```
                    +------------------------------------+
                    |        Main Thread (PySide6)       |
                    |  - Qt Application Event Loop       |
                    |  - GUI Rendering & User Events     |
                    |  - System Tray Controller          |
                    +-----------------+------------------+
                                      |
                                      | Thread-Safe Qt Signals
                                      v
+-----------------------------+       +-----------------------------+
|    Worker Thread 1: Server   |       |   Worker Thread 2: Telemetry |
|  - asyncio Event Loop       |       |  - 1Hz Hardware Poller      |
|  - Uvicorn / FastAPI        |       |  - psutil non-blocking calls|
|  - WebSocket Client Sessions|       |  - Emits telemetry signal   |
+-----------------------------+       +-----------------------------+
```

1. **Main UI Thread:** Dedicated strictly to PySide6 Qt GUI rendering, user interactions, and system tray operations. Never performs disk I/O, heavy crypto, network waiting, or synchronous subprocess execution.
2. **Server Thread:** Runs an asynchronous `asyncio` event loop driving Uvicorn and FastAPI. Handles all incoming HTTP/WSS requests, parsing JSON, validating authentication, and queuing commands.
3. **Telemetry Worker:** Independent QThread that periodically polls hardware metrics (CPU, RAM, Disks, Network I/O) at a smooth 1Hz cadence and caches the latest snapshot.

---

## 4. Detailed Component Data Flow: Mobile Command Execution

```
[Android Client]
      |
      | 1. Encrypted WebSocket Frame (WSS)
      v
[Uvicorn / FastAPI Server]
      |
      | 2. ConnectionManager parses JSON
      v
[Protocol Validator]
      |-- Validates protocol_version == "1.0"
      |-- Checks request_id against ReplayProtector (rejects if duplicate)
      v
[Authentication & Session Manager]
      |-- Validates client session token & TLS fingerprint
      v
[Permission Gatekeeper (RBAC)]
      |-- Checks if device has permission for requested action (e.g., "mouse.click")
      v
[Command Dispatcher]
      |-- Dispatches to InputManagerService.handle_mouse_click(payload)
      v
[Windows Integration Service]
      |-- Executes Win32 SendInput API
      v
[Audit Logger]
      |-- Records audit entry (Success, DeviceID, Action, Timestamp)
      v
[Protocol Response Formatter]
      |-- Constructs { "protocol_version": "1.0", "status": "success", "request_id": "...", "data": {} }
      v
[Encrypted WebSocket Frame back to Android Client]
```

---

## 5. Extensibility for Future Android / Mobile Client

- **OpenAPI Schema Generation:** FastAPI automatically generates standard OpenAPI 3.1 JSON schemas (`/openapi.json`), allowing automated generation of Dart / Kotlin client models using `openapi-generator`.
- **Bidirectional JSON-RPC Message Spec:** Mobile clients can subscribe to event topics (`telemetry.stream`, `clipboard.stream`, `session.events`) or invoke point-to-point RPC actions (`file.list`, `power.lock`).
- **Zero Desktop Refactoring for Future WebRTC:** When Phase 2 WebRTC streaming is added, the WebRTC signaling messages (`offer`, `answer`, `ice_candidate`) will simply flow over the existing WebSocket connection as a standard module (`webrtc.signal`).
