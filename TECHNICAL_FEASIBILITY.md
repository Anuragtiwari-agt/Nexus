# NEXUS Remote — Technical Feasibility & Risk Analysis
**Document:** TECHNICAL_FEASIBILITY.md  
**Version:** 1.0.0-PROPOSED  
**Target Environment:** Windows 10/11 x64, Python 3.12, PySide6, FastAPI  

---

## 1. Feasibility Matrix by Module

| Module | Core Windows API / Library | Feasibility Status | Key Technical Nuance / Constraint |
| :--- | :--- | :--- | :--- |
| **1. Device Pairing** | `cryptography`, `secrets`, `qrcode`, `hashlib` | **Immediate (100%)** | High entropy secret generation; local display of QR in Qt via SVG or QPixmap; strictly ephemeral TTL. |
| **2. Communication Server** | `FastAPI`, `Uvicorn`, `qasync`, `websockets` | **Immediate (100%)** | Harmonization of Qt event loop (`QEventLoop`) and asyncio loop via `qasync`; TLS certificate auto-generation. |
| **3. System Monitor** | `psutil`, `ctypes` (Win32 `GetSystemTimes`, `GlobalMemoryStatusEx`) | **Immediate (100%)** | `psutil.cpu_percent(interval=None)` must be non-blocking in background worker thread to prevent GUI hitching. |
| **4. Remote Mouse/Keyboard** | Win32 `SendInput` (`ctypes.windll.user32`), `pywin32` | **Immediate (100%)** | `SendInput` is superior to legacy `mouse_event` / `keybd_event`. Subject to Windows UIPI (User Interface Privilege Isolation): cannot inject into elevated windows unless agent is elevated. |
| **5. Screen Capture** | Win32 GDI `BitBlt`, DXGI Desktop Duplication, Pillow | **Immediate (100% Phase 1 Snapshot)**<br>**Staged (Phase 2 Live WebRTC)** | Phase 1 (JPEG/WebP snapshot streaming via WebSocket) is completely feasible immediately. Phase 2 (WebRTC via `aiortc` or native WebRTC DLL) requires ICE/STUN/TURN signaling and complex H.264 hardware encoders. |
| **6. File Manager** | Python `os`, `pathlib`, `hashlib`, FastAPI `StreamingResponse` | **Immediate (100%)** | Strict sandbox containment check using `os.path.commonpath` / `resolve()`; streaming file chunks prevents high RAM usage on 2GB+ files. |
| **7. Power Management** | `ctypes.windll.user32.LockWorkStation`, `PowrProf.dll`, `Advapi32.dll` | **Immediate (100%)** | `LockWorkStation()` is clean. `SetSuspendState` requires `PowrProf`. Shutdown requires `SE_SHUTDOWN_NAME` privilege token adjustment via `AdjustTokenPrivileges`. |
| **8. App Management** | `psutil.process_iter`, `win32gui`, `win32process` | **Immediate (100%)** | Enumerating top-level windows with `EnumWindows`, filtering out zero-size or invisible system windows; graceful termination via `WM_CLOSE`. |
| **9. Media Management** | `keybd_event` (`VK_VOLUME_*`, `VK_MEDIA_*`), `pycaw` (CoreAudio) | **Immediate (100%)** | Windows Media key virtual synthesis (`VK_VOLUME_UP`, `VK_VOLUME_DOWN`, `VK_VOLUME_MUTE`, `VK_MEDIA_PLAY_PAUSE`, `VK_MEDIA_NEXT_TRACK`) works universally across Spotify, Chrome, YouTube, VLC. |
| **10. Clipboard Sync** | `pywin32` (`win32clipboard`) / `QClipboard` | **Immediate (100%)** | Thread safety: `QClipboard` can only be queried from the Qt GUI main thread. Inter-thread signals (`Signal`/`Slot`) must marshal clipboard reads/writes. |
| **11. Security & DPAPI** | `ctypes.windll.crypt32.CryptProtectData`, TLS 1.3 | **Immediate (100%)** | DPAPI encrypts server secrets tied to Windows user account. Self-signed TLS certificate generation via Python `cryptography` x509 builder. |

---

## 2. Windows UIPI & Elevation Analysis

### The Constraint:
Windows implements **UIPI (User Interface Privilege Isolation)** as part of User Account Control (UAC). An application running at Medium Integrity level (standard user) cannot inject synthetic input (`SendInput`, `WM_COMMAND`) into an application running at High Integrity level (Administrator / elevated prompt) or the Secure Desktop (Ctrl+Alt+Del, UAC elevation prompt).

### Architectural Solution:
1. NEXUS Remote runs cleanly as a standard user process by default.
2. In the UI and documentation, state clearly: "Remote input cannot manipulate elevated UAC prompt dialogues or the Windows Logon / Secure Desktop screen".
3. An optional "Run as Administrator" desktop shortcut / installer flag is provided for advanced users who require management over elevated administrative tools.

---

## 3. Network Reality: Local Wi-Fi vs. Remote Internet Connectivity

### Crucial Principle:
**Do not conflate local WebSocket operations with remote Internet access.**

1. **Local Wi-Fi (Phase A - Immediate):**
   - Direct IP connection over LAN / WLAN.
   - mDNS (ZeroConf / Bonjour) using `zeroconf` Python library allows Android clients to discover the Windows PC hostname automatically (e.g., `_nexus-remote._tcp.local.`).
   - Self-signed TLS with SHA-256 fingerprint validation embedded in the pairing QR code avoids reliance on public CA certificates or external DNS.

2. **Remote Internet Connectivity (Phase B - Staged Architecture):**
   - Cannot simply bind to `0.0.0.0` and expect remote mobile devices to reach the PC through residential NATs, CGNATs (Carrier-Grade NAT on mobile networks), and ISP firewalls.
   - Requires either:
     - UPnP port mapping (often disabled by modern routers for security).
     - Outbound connection to a Cloud Signaling Relay (WebSocket tunnel / TURN server).
     - WebRTC with interactive ICE candidates (STUN/TURN).
   - **Architectural Action in this Desktop Agent:** The communication layer is architected with a transport abstraction (`ITransportAdapter`). Phase A implements `LocalTlsWebSocketAdapter`. Phase B will plug in `CloudRelayTransportAdapter` without touching any of the 10 business logic command modules.

---

## 4. Concurrency & Qt / Asyncio Harmony

### The Challenge:
PySide6 uses Qt's event loop (`QEventLoop.exec()`), while FastAPI/Uvicorn requires Python's `asyncio` event loop. Running them naively in separate OS threads can lead to Qt cross-thread GUI access violations and race conditions.

### The Solution:
Use `qasync` (Asyncio implementation for Qt), which seamlessly merges the Qt event loop into the asyncio loop on the main thread, or run Uvicorn in a dedicated daemon worker thread communicating with Qt via thread-safe `QObject` signals and slots.
Running Uvicorn in a controlled background thread with an explicit thread-safe message queue or Qt custom events is the battle-tested architecture for PySide6 desktop applications, ensuring that heavy HTTP transfers or network spikes never cause UI frame drops.

---

## 5. Technical Risks & Mitigations

| Risk ID | Risk Description | Severity | Mitigation Strategy |
| :--- | :--- | :--- | :--- |
| **TR-01** | Thread blocking by system monitoring or heavy I/O | High | All hardware polling runs in `QThread` / `asyncio.to_thread` with caching; UI only consumes signals. |
| **TR-02** | Path traversal vulnerability in File Manager | Critical | Canonical realpath validation + whitelist root boundary enforcement (`os.path.commonpath`). Unit test with fuzzing paths (`..\..\Windows`). |
| **TR-03** | Unauthorized remote command execution | Critical | Strict Pydantic schema validation; no `eval()`, `exec()`, or raw shell commands. Whitelisted actions only. |
| **TR-04** | Man-in-the-Middle (MitM) attack on LAN | High | Mandatory TLS 1.3/1.2; client pins the PC's TLS certificate fingerprint acquired during QR pairing. |
| **TR-05** | Rogue mobile client flooding input commands (DoS) | Medium | Per-client Token Bucket rate limiter (e.g., max 120 input cmds/sec, max 10 file queries/sec). |
| **TR-06** | Accidental power cut (Shutdown / Restart) | High | Two-step confirmation handshake with single-use challenge token and 10s countdown. |
