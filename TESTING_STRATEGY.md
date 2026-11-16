# NEXUS Remote — Comprehensive Testing Strategy
**Document:** TESTING_STRATEGY.md  
**Version:** 1.0.0-PROPOSED  
**Frameworks:** `pytest`, `pytest-asyncio`, `pytest-cov`, `httpx`  

---

## 1. Testing Philosophy & Standards

To ensure NEXUS Remote is production-ready, testing is embedded into each development milestone:
- **No False Positives:** Never mark a test as passed without actual execution.
- **Mock Separation:** Mocked Windows APIs (e.g. `SendInput`, `ExitWindowsEx`) are strictly isolated from real Windows environment integration tests.
- **Coverage Target:** Minimum **85% code coverage** on business logic, security gatekeepers, protocol parsers, and command dispatchers.

---

## 2. Test Suite Classification

```
tests/
├── unit/
│   ├── test_security_pairing.py      # PIN & Token generation, HMAC, TTL expiry
│   ├── test_security_rbac.py         # Permission gatekeeper, token bucket rate limiter
│   ├── test_security_dpapi.py        # DPAPI encryption & decryption round-trip
│   ├── test_protocol_envelope.py     # Pydantic v2 JSON schema validation & error envelopes
│   ├── test_file_sandbox.py          # Path traversal fuzzing, canonical path security
│   ├── test_system_monitor.py        # psutil metric extraction and fallback structures
│   ├── test_input_manager.py         # SendInput payload conversion, bounds checking
│   ├── test_power_manager.py         # Confirmation challenge token lifecycle
│   └── test_media_control.py         # Virtual media key dispatch
├── integration/
│   ├── test_fastapi_server.py        # REST endpoints (discovery, pairing status)
│   ├── test_websocket_lifecycle.py   # WSS connection, auth handshake, ping/pong, disconnect
│   ├── test_command_dispatcher.py    # End-to-end command dispatching to registered services
│   └── test_database_persistence.py  # SQLite CRUD, transactions, rollback, foreign keys
├── security/
│   ├── test_replay_attacks.py        # Duplicate request_id rejection
│   ├── test_unauthorized_commands.py # Rejection of unpermitted actions
│   ├── test_malformed_json_fuzz.py   # Garbage payloads, oversized strings, prototype pollution
│   └── test_file_traversal_fuzz.py   # Traversal tricks (..\, ..%2f, symlinks)
└── ui/
    └── test_gui_state.py             # Qt ApplicationState binding, tray menu actions
```

---

## 3. Security Penetration Test Cases

| Test Case ID | Test Category | Objective | Pass Criteria |
| :--- | :--- | :--- | :--- |
| **SEC-01** | Path Traversal | Attempt `file.list_directory` with `C:\Windows\System32` when root is `C:\Users\User\Documents` | Returns `PERMISSION_DENIED`, logs warning in `audit_logs` |
| **SEC-02** | Path Traversal | Attempt `file.delete_item` with `..\..\boot.ini` | Traversal caught; operation denied; no disk mutation |
| **SEC-03** | Expired Pairing Token | Send pairing request 181 seconds after QR code generation | Returns `TOKEN_EXPIRED`; request dropped |
| **SEC-04** | Replay Attack | Send identical `request_id` twice within 60 seconds | First executes; second rejected with `DUPLICATE_REQUEST_ID` |
| **SEC-05** | Rate Limit Flood | Send 200 `input.mouse_move` commands in 200 milliseconds | Excess commands rejected with `RATE_LIMIT_EXCEEDED` (HTTP 429 / WSS error) |
| **SEC-06** | Unauthenticated Command | Send `system.get_metrics` without completing `auth.handshake` | Returns `UNAUTHENTICATED`; WebSocket disconnected with 4401 |
| **SEC-07** | Revoked Device | Send command from a device ID marked `is_blocked = 1` in database | Rejected immediately; active session severed |

---

## 4. Performance & Resource Benchmarks

| Metric | Target | Measurement Method |
| :--- | :--- | :--- |
| **Idle Desktop Agent CPU** | < 1.0% | Measured via `psutil.Process().cpu_percent()` over 60 seconds |
| **Idle Memory (RAM)** | < 120 MB | Resident Set Size (RSS) |
| **Telemetry Polling CPU** | < 2.5% | Polling at 1Hz with 1 connected subscriber |
| **Input Dispatch Latency** | < 10 ms | Time from WebSocket frame arrival to `SendInput` execution |
| **File Sandbox Check Time** | < 0.5 ms | Canonical path verification per file request |

---

## 5. Automated Test Reporting (`TEST_REPORT.md`)

After every milestone test execution, test results will be appended to `TEST_REPORT.md` including:
- Test Case ID
- Test Name / File
- Execution Environment (Windows OS build, Python version)
- Execution Time
- Result (PASS / FAIL / SKIPPED)
- Coverage Statistics
