# NEXUS Remote — Project Requirements Document (PRD)
**Version:** 1.0.0-PROPOSED  
**Target Platform:** Windows 10 & Windows 11 (64-bit)  
**Host Application:** NEXUS Remote Desktop Agent  
**Client Target (Future Phase):** NEXUS Remote Android Application (Flutter / Kotlin)  
**Date:** November 2026  

---

## 1. Executive Summary & Purpose

NEXUS Remote is a high-performance, modular, and secure Windows desktop host agent designed to grant authorized mobile devices (specifically a future Android application) authenticated remote management, monitoring, and input control over a Windows PC.

The desktop agent functions as a hybrid system:
1. **Interactive Desktop GUI & System Tray Application:** Built with PySide6 (Qt for Python), featuring an ultra-modern dark theme (#101722, #1B2735, #38BDF8 accent), hardware monitoring dashboards, pairing QR codes/PINs, real-time connection telemetry, and granular permission switches.
2. **Hardened Local API & Real-time Communication Server:** An asynchronous FastAPI + Uvicorn server running over local TLS (HTTPS and WSS), managing authenticated sessions, JSON-RPC-style versioned command routing, and low-latency bidirectional telemetry.

---

## 2. Target Operating System & Environment

| Parameter | Specification | Notes |
| :--- | :--- | :--- |
| **Operating System** | Windows 10 (Build 19041+) & Windows 11 | Full 64-bit architecture |
| **Python Runtime** | Python 3.12.x (Tested on 3.12.1) | Clean environment, strict typing |
| **GUI Framework** | PySide6 (Qt 6.6+) | Native Windows windowing, hardware acceleration, System Tray |
| **Async Server** | FastAPI >= 0.110.0 + Uvicorn >= 0.28.0 | Asynchronous event loop integration with Qt (`qasync`) |
| **Local Persistence** | SQLite 3 via SQLAlchemy 2.0+ ORM | Encrypted sensitive tokens, WAL mode |
| **Privilege Level** | Standard User (Optional Admin elevation) | Restricts remote interaction with secure Windows UI/UAC |

---

## 3. High-Level System Architecture & Responsibilities

```
+-----------------------------------------------------------------------------------+
|                           NEXUS Remote Windows Agent                              |
+-----------------------------------------------------------------------------------+
|  [Presentation Layer]                                                            |
|    - PySide6 Modern Dark UI (Dashboard, Pairing, Logs, Settings)                |
|    - System Tray Controller (Background daemon & Quick Action Menu)               |
+-----------------------------------------------------------------------------------+
|  [Async Bridge Layer (qasync)]                                                    |
|    - Harmonizes PySide6 Qt Event Loop with asyncio / Uvicorn Server Loop         |
+-----------------------------------------------------------------------------------+
|  [Communication & API Layer]                                                      |
|    - FastAPI REST (Pairing Handshake, Discovery Info, File Upload/Download)       |
|    - WebSocket Server (Encrypted WSS, JSON Envelopes, Heartbeats, Stream Telemetry)|
|    - mDNS / SSDP LAN Discovery Engine (ZeroConf announcement)                     |
+-----------------------------------------------------------------------------------+
|  [Security & Identity Layer]                                                      |
|    - Local Self-Signed TLS Certificate Authority & Ephemeral TLS Generation       |
|    - Ed25519 / ECDSA Device Identity & Mutual Cryptographic Token Validation     |
|    - Short-Lived QR / PIN Pairing Engine (6-digit PIN, 180s TTL)                  |
|    - Permission Matrix & Rate Limiter (Token Bucket per IP/Device)                |
|    - Windows DPAPI (Data Protection API) for at-rest secret encryption            |
+-----------------------------------------------------------------------------------+
|  [Core Command Processing & Dispatcher]                                           |
|    - JSON Schema Validation (Pydantic v2)                                         |
|    - Request ID De-duplication & Replay Guard                                     |
|    - Granular Authorization Gatekeeper                                            |
+-----------------------------------------------------------------------------------+
|  [Windows Integration Services (Modular)]                                         |
|    - SystemMonitor (psutil, Win32 WMI / Performance Counters)                     |
|    - InputManager (SendInput Win32 API, Rate-limited Mouse/Keyboard)              |
|    - ScreenCapture (Windows Graphics Capture / DXGI Desktop Duplication)         |
|    - FileManager (Sandbox-jailed, Canonical Path Resolution, SHA-256 validation)  |
|    - PowerManager (PowrProf.dll, ExitWindowsEx with confirmation)                 |
|    - AppManager (Process listing, Win32 ShowWindow / PostMessage WM_CLOSE)        |
|    - MediaController (Win32 keybd_event VK_VOLUME / Global System Media Transport)|
|    - ClipboardManager (win32clipboard / QClipboard with consent toggle)          |
+-----------------------------------------------------------------------------------+
|  [Persistence & Audit Layer]                                                      |
|    - SQLite 3 (WAL mode) + SQLAlchemy Repositories                                |
|    - Tables: PairedDevices, ActiveSessions, AuditLog, AppSettings, SharedFolders   |
+-----------------------------------------------------------------------------------+
```

---

## 4. Detailed Module Functional Requirements

### Module 1: Device Pairing & Identity
- **FR-1.1:** The agent generates a cryptographically random, ephemeral 6-digit numeric PIN and a corresponding short-lived cryptographic pairing token (HMAC-SHA256, 180-second time-to-live).
- **FR-1.2:** The agent renders an inline QR code containing connection payload:
  `{"v":"1.0","host":"192.168.1.X","port":8443,"fps":"tls_fingerprint","token":"pairing_token","pc":"HOST_NAME"}`.
- **FR-1.3:** An approval dialog / banner appears on the Windows desktop whenever a mobile client requests pairing, displaying device name, IP, and fingerprint. User must approve or reject.
- **FR-1.4:** Upon approval, the device's public key / permanent identity token is persisted in the database.
- **FR-1.5:** One-click revocation immediately closes active sessions for that device and invalidates subsequent authentication.

### Module 2: Communication Server & Protocol
- **FR-2.1:** FastAPI/Uvicorn server bound to configured network interface (default: LAN interface, never public 0.0.0.0 without TLS and explicit user toggle).
- **FR-2.2:** Real-time bi-directional control via WebSocket over TLS (`wss://`).
- **FR-2.3:** Uniform envelope standard:
  ```json
  {
    "protocol_version": "1.0",
    "message_type": "command" | "response" | "event" | "error",
    "request_id": "uuid-v4",
    "device_id": "sha256-device-id",
    "action": "module.action_name",
    "timestamp": "2026-11-15T18:30:00Z",
    "payload": {}
  }
  ```
- **FR-2.4:** Heartbeat ping/pong every 5 seconds. If no pong received within 15 seconds, session is severed.
- **FR-2.5:** Configurable session concurrency limit (default: 1 active mobile controller).

### Module 3: System & Hardware Monitoring
- **FR-3.1:** Background telemetry worker polling CPU usage, per-core load, RAM utilization, Disk partition capacities, network Tx/Rx speeds, battery state, and uptime at 1Hz (1-second intervals).
- **FR-3.2:** Broadcasts telemetry to active WebSocket subscribers and updates desktop GUI cards without blocking Qt main UI thread.
- **FR-3.3:** Zero overhead when no clients are connected and GUI is minimized to tray.

### Module 4: Remote Mouse & Keyboard Input
- **FR-4.1:** Mouse input: absolute positioning, relative delta movement (`dx`, `dy`), left/middle/right click, press/release, double click, vertical and horizontal wheel scroll.
- **FR-4.2:** Keyboard input: raw virtual key codes (`VK_*`), modifier combos (Ctrl+C, Ctrl+V, Alt+Tab, Win+D), and text string typing.
- **FR-4.3:** Security restrictions: Strict rate limiting (max 120 input events/sec per client), rejection of input during lock screen/UAC, and ability for local desktop user to instantly cut off remote input via hotkey (`Ctrl+Shift+Escape` or emergency tray toggle).

### Module 5: Screen Capture & Video Streaming
- **FR-5.1 Phase 1:** On-demand high-efficiency JPEG/WebP snapshot capture using Desktop Duplication / Win32 GDI / Pillow with configurable compression quality and max resolution scaling.
- **FR-5.2 Phase 2:** WebRTC peer connection pipeline (or low-latency H.264/VP8 frame streaming over WebSocket binary frames) for real-time live preview.

### Module 6: Sandboxed File Manager
- **FR-6.1:** Whitelist-only directory access. The user explicitly configures permitted root directories (e.g., `C:\Users\<Name>\Documents`, `Downloads`). System directories (`C:\Windows`, `C:\Program Files`) are forbidden by default.
- **FR-6.2:** Strict canonical path resolution (`os.path.realpath`) preventing directory traversal (`../`) and symbolic link escape.
- **FR-6.3:** Chunked REST streaming for file uploads and downloads with SHA-256 checksum verification upon completion.
- **FR-6.4:** File size limit enforcement (configurable, default max upload 2 GB).

### Module 7: Power Management
- **FR-7.1:** Supports Lock Workstation (`LockWorkStation`), Sleep (`SetSuspendState`), Logoff (`ExitWindowsEx`), Restart (`InitiateSystemShutdownEx`), and Shutdown.
- **FR-7.2:** Destructive actions (Shutdown, Restart, Logoff) require a dual-token confirmation handshake: the mobile client must request a challenge token and return it with explicit user intent within 10 seconds.

### Module 8: Application Management
- **FR-8.1:** Lists top-level running applications with executable name, window title, PID, and memory footprint.
- **FR-8.2:** Window control: Minimize, Maximize, Restore, and Graceful Close (`WM_CLOSE`).
- **FR-8.3:** Launching applications is restricted to a user-configured "Approved Applications Registry" (e.g., Notepad, Calculator, VS Code, Browser). Arbitrary shell execution or path execution is strictly forbidden.

### Module 9: Media Management
- **FR-9.1:** Controls master system volume (Volume Up, Volume Down, Set Level, Mute, Unmute) using Windows EndpointVolume API / CoreAudio or Virtual Key synthesis.
- **FR-9.2:** Media playback transport: Play/Pause, Next Track, Previous Track, Stop (`VK_MEDIA_PLAY_PAUSE`, `VK_MEDIA_NEXT_TRACK`, etc.).

### Module 10: Clipboard Synchronization
- **FR-10.1:** On-demand clipboard synchronization: Read clipboard text, Set clipboard text.
- **FR-10.2:** User consent toggle: Remote clipboard read can be disabled or require explicit desktop confirmation to avoid leaking password manager contents.
- **FR-10.3:** Max size limitation (default max 64 KB text). Binary/file clipboard is sanitized in Phase 1.

### Module 11: Security, Permissions & Audit Logging
- **FR-11.1:** Role-Based Access Control (RBAC): Each paired device is assigned specific permission flags (`ALLOW_MOUSE_KEYBOARD`, `ALLOW_FILE_MANAGER`, `ALLOW_POWER_MANAGEMENT`, `ALLOW_APP_MANAGEMENT`, `ALLOW_SCREEN_CAPTURE`, `ALLOW_CLIPBOARD`).
- **FR-11.2:** Audit logging: Every connection attempt, authentication failure, approved action, and critical event is written to an indexed SQLite audit log with timestamp, client IP, device ID, action, and outcome.
- **FR-11.3:** Sensitive secrets (server private keys, device shared secrets) are protected using Windows DPAPI (`CryptProtectData`).

---

## 5. Non-Functional Requirements

| Metric | Target | Rationale |
| :--- | :--- | :--- |
| **Idle CPU Usage** | < 1.0% | Agent must not degrade PC gaming or productivity performance |
| **Active Monitoring CPU** | < 3.0% (telemetry at 1Hz) | Efficient background thread polling |
| **Memory Footprint** | < 120 MB RAM | Lean memory consumption for 24/7 background operation |
| **Input Latency** | < 15ms over local Wi-Fi | Critical for responsive mouse pointer movement |
| **Startup Time** | < 2.0 seconds | Instant desktop and tray availability |
| **Code Coverage** | >= 85% on core & security | Rigorous automated test validation |
