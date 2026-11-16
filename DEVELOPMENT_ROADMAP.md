# NEXUS Remote — Development Roadmap & Milestones
**Document:** DEVELOPMENT_ROADMAP.md  
**Version:** 1.0.0-PROPOSED  

---

## 1. Roadmap Overview

The development of NEXUS Remote is broken down into structured, verifiable milestones. Each milestone requires comprehensive test verification and zero critical defects before advancing.

```
[Phase 1: Architecture & Specifications] (CURRENT)
                  |
[Phase 2: Core Foundation & Security Layer]
                  |
[Phase 3: Communication Server & LAN Discovery]
                  |
[Phase 4: Functional Windows Modules (Batch A: System, Input, Media, Power)]
                  |
[Phase 5: Functional Windows Modules (Batch B: File Sandbox, App Mgr, Screen Capture, Clipboard)]
                  |
[Phase 6: Desktop UI / UX (Modern Dark Theme, Dashboard, Controls)]
                  |
[Phase 7: End-to-End Testing & Security Hardening]
                  |
[Phase 8: Packaging, PyInstaller Executable & Inno Setup Installer]
```

---

## 2. Milestone Breakdown & Acceptance Criteria

### Milestone 1: Requirements, Architecture & Design Specifications (Phase 1)
- **Status:** In Progress / Documented
- **Deliverables:**
  - `PROJECT_REQUIREMENTS.md`
  - `TECHNICAL_FEASIBILITY.md`
  - `SYSTEM_ARCHITECTURE.md`
  - `DEVELOPMENT_ROADMAP.md`
  - `DATABASE_DESIGN.md`
  - `API_SPECIFICATION.md`
  - `SECURITY_DESIGN.md`
  - `TESTING_STRATEGY.md`
  - `DEVELOPMENT_STATUS.md`
- **Acceptance Criteria:** Complete architectural consensus, technical risk mitigations identified, no ambiguity regarding Android compatibility.

### Milestone 2: Core Foundation, Persistence & Security Engine (Phase 2)
- **Deliverables:**
  - Project directory structure setup (`app/`, `tests/`, etc.).
  - Dependencies definition (`requirements.txt`, `pyproject.toml`).
  - SQLite persistence layer with SQLAlchemy 2.0 (ORM models, migrations, repositories).
  - Security module: TLS certificate auto-generation, DPAPI credential encryption, pairing token HMAC engine, PIN generation.
  - Audit logging engine.
- **Acceptance Criteria:** All database models migrate cleanly; unit tests verify token generation, DPAPI encryption/decryption, and tamper-resistant audit logs.

### Milestone 3: Communication Server & Real-Time Protocol (Phase 3)
- **Deliverables:**
  - FastAPI ASGI application with TLS support.
  - WebSocket connection manager (authentication handshake, heartbeats, message broadcast).
  - Unified JSON message envelope parser & Pydantic validation.
  - Replay attack protector & rate limiter.
  - mDNS / Zeroconf LAN discovery advertiser.
- **Acceptance Criteria:** Server starts and stops cleanly via code; client connects over WSS, completes authentication handshake, receives ping/pong, and handles abrupt disconnections gracefully.

### Milestone 4: Windows Integration Services — Core Batch (Phase 4)
- **Deliverables:**
  - **Module 3: System Monitor Service** (psutil CPU, RAM, Disk, Network, Battery).
  - **Module 4: Remote Mouse & Keyboard Service** (Win32 SendInput for click, move, scroll, text, and hotkeys).
  - **Module 7: Power Management Service** (LockWorkstation, Sleep, Shutdown/Restart confirmation).
  - **Module 9: Media Control Service** (Volume Up/Down/Mute, Play/Pause/Skip).
- **Acceptance Criteria:** Unit tests with mocked Win32 APIs pass; real invocation tests confirm smooth cursor movement, volume adjustment, and safe non-destructive power calls (Lock Workstation).

### Milestone 5: Windows Integration Services — Extended Batch (Phase 5)
- **Deliverables:**
  - **Module 6: Sandboxed File Manager** (Whitelist directory checking, canonical path verification, chunked upload/download, SHA-256 integrity).
  - **Module 8: Application Manager** (EnumWindows top-level process listing, WM_CLOSE graceful termination, approved app launching).
  - **Module 5: Screen Capture Service** (High-efficiency desktop frame capture, JPEG compression).
  - **Module 10: Clipboard Synchronization** (Thread-safe reading and writing of clipboard with user authorization toggle).
- **Acceptance Criteria:** File sandbox blocks traversal attacks (`../../Windows`); app manager correctly filters invisible windows; screen capture produces valid JPEG frames under 50ms; clipboard sync works without UI thread deadlocks.

### Milestone 6: Desktop UI & System Tray Application (Phase 6)
- **Deliverables:**
  - PySide6 Modern Dark UI (#101722, #1B2735, #38BDF8 accent).
  - Views:
    1. Dashboard (Hardware cards, server toggle, active session pills).
    2. Device Pairing (QR code renderer, 6-digit PIN display, pending request dialog).
    3. Device Management (Paired devices list, permission checkboxes, revoke buttons).
    4. Activity Logs (Real-time audit log viewer with search/filter).
    5. Settings (Port, TLS config, permitted directories, startup options).
  - System Tray Controller (Tray icon, notification toasts, quick start/stop menu, background minimization).
- **Acceptance Criteria:** UI operates smoothly with zero blocking of the main thread; real-time dashboard graphs update at 1Hz; tray icon minimizes and restores cleanly; theme adheres strictly to design specs.

### Milestone 7: Comprehensive Verification & Security Audit (Phase 7)
- **Deliverables:**
  - Complete automated test suite (`tests/unit/`, `tests/integration/`, `tests/security/`, `tests/api/`).
  - Security penetration tests (fuzzing, path traversal, replay attacks, expired token rejection).
  - Performance profiling report (CPU idle, RAM usage, WebSocket latency).
  - `TEST_REPORT.md` documenting results of all test cases.
- **Acceptance Criteria:** >= 85% test coverage on core, security, and networking modules; all security penetration tests pass; zero unhandled exceptions.

### Milestone 8: Executable Packaging & Installer Generation (Phase 8)
- **Deliverables:**
  - PyInstaller build configuration (`nexus_remote.spec`).
  - Standalone compiled Windows executable (`dist/NEXUSRemote/NEXUSRemote.exe`).
  - Inno Setup installer script (`installer/nexus_setup.iss`).
  - Windows installer compilation (`NEXUS_Remote_Setup_v1.0.0.exe`).
  - Complete documentation bundle (User Guide, Developer Guide, API Spec, Installation Guide).
- **Acceptance Criteria:** Executable launches cleanly on a clean Windows environment without requiring Python; installer registers Start Menu shortcut and uninstaller; clean uninstallation leaves no orphaned files.
