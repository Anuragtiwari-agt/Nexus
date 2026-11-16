# NEXUS Remote — Security Architecture & Threat Model
**Document:** SECURITY_DESIGN.md  
**Version:** 1.0.0-PROPOSED  
**Classification:** Engineering Specification  

---

## 1. Security Philosophy & Principles

1. **Zero Implicit Trust:** No device is trusted simply because it is on the same local Wi-Fi subnet. Network locality is an unauthenticated convenience, not a security boundary.
2. **Explicit User Consent:** Pairing requests and high-risk actions (destructive power commands, clipboard reading, directory writes) require visual confirmation or pre-configured granular permission grant.
3. **Defense in Depth:** The security architecture spans Transport Security (TLS), Cryptographic Identity (Ed25519/HMAC), Session Integrity (Replay prevention), Role-Based Access Control (RBAC), Sandboxing (Path canonicalization), and Native OS Protection (Windows DPAPI).
4. **Fail-Safe Defaults:** If an unhandled error or ambiguous validation occurs, the command is rejected immediately, and the event is written to the immutable audit log.

---

## 2. Threat Modeling & Attack Surface Analysis (STRIDE)

| Threat Category | Specific Threat | Vector | Implemented Countermeasure |
| :--- | :--- | :--- | :--- |
| **Spoofing** | Rogue device claiming to be paired mobile phone | Replayed device_id on WebSocket | Client must prove possession of the shared secret established during pairing via cryptographic token/signature. |
| **Tampering** | Man-in-the-Middle (MitM) attacker altering payloads on LAN | Unencrypted Wi-Fi or ARP spoofing | Mandatory TLS 1.3 / 1.2 with client-side certificate fingerprint pinning (fingerprint delivered via pairing QR code). |
| **Repudiation** | Client executes malicious action and denies it | Disputed command execution | Sequential request IDs, timestamp checks, and append-only SQLite `audit_logs` table recording device ID, IP, and action parameters. |
| **Information Disclosure** | Leakage of sensitive files or private keys at rest | Directory traversal (`../../`) or database inspection | Strict canonical path validation against whitelisted directory roots (`os.path.commonpath`); private keys protected with Windows DPAPI. |
| **Denial of Service** | Flooding input commands or file requests to freeze PC | Malicious or runaway client loop | Token-bucket rate limiting per connection; input commands capped at 120/sec; async execution prevents Qt UI freezing. |
| **Elevation of Privilege** | Remote client interacting with UAC prompts or RunAs | Win32 `SendInput` into administrative windows | Process runs at standard integrity; Windows UIPI natively blocks input injection into elevated surfaces. |

---

## 3. Cryptographic Specifications

| Component | Standard / Algorithm | Key Size / Parameters | Purpose |
| :--- | :--- | :--- | :--- |
| **Transport Layer** | TLS 1.3 (fallback TLS 1.2) | ECDSA P-256 or RSA 2048 | Encrypts all REST and WebSocket communication |
| **Pairing PIN** | Cryptographically Secure PRNG (`secrets.choice`) | 6 decimal digits (000000 - 999999) | Short-lived visual verification on desktop UI |
| **Pairing Token** | HMAC-SHA256 | 256-bit random entropy | Ephemeral token encoded in QR code (180s TTL) |
| **Device Secret** | Base64 URL-safe random string (`secrets.token_urlsafe`) | 256 bits (32 bytes raw) | Permanent device authentication secret |
| **At-Rest Secret Protection**| Windows DPAPI (`CryptProtectData`) | Machine/User-bound hardware-backed master key | Encrypts TLS private keys and master database secrets |
| **File Integrity** | SHA-256 | 256-bit hash | Checksum verification for uploaded and downloaded files |

---

## 4. Detailed Pairing Protocol Flow

```
Mobile Client (Android)                  Desktop Agent (NEXUS Windows)
       |                                                |
       |                                     [User clicks "Pair Device"]
       |                                     - Generates 6-digit PIN
       |                                     - Generates Ephemeral Token
       |                                     - Displays QR Code & PIN
       |                                                |
       |--- 1. Scans QR Code / Enters PIN ------------->|
       |--- 2. POST /api/v1/pairing/request ----------->|
       |       { token, pin, client_name, client_id }   |
       |                                                |
       |                                     - Validates Token & PIN
       |                                     - Checks Expiry (< 180s)
       |                                     - Displays Desktop Confirmation Dialog:
       |                                       "Approve Pixel 8 Pro (192.168.1.15)?"
       |                                                |
       |<-- 3. HTTP 202: "pending_approval" ------------|
       |                                                |
       |                                     [User clicks "Approve" in Qt GUI]
       |                                     - Generates Permanent Device Secret
       |                                     - Stores record in `paired_devices`
       |                                     - Records in `audit_logs`
       |                                                |
       |--- 4. GET /api/v1/pairing/status/{id} -------->|
       |<-- 5. HTTP 200: { device_secret, permissions }-|
       |                                                |
[Pairing Completed: Client securely stores device_secret in Android EncryptedSharedPreferences]
```

---

## 5. Sandboxed File Manager Defense Architecture

To prevent arbitrary filesystem manipulation:
1. **Whitelist Only:** The user must explicitly register authorized roots in the Settings view (e.g., `D:\SharedProjects`, `C:\Users\John\Downloads`).
2. **Path Sanitization Algorithm:**
   ```python
   def is_path_permitted(requested_path: str, permitted_roots: list[str]) -> bool:
       try:
           target = os.path.realpath(os.path.abspath(requested_path))
           for root in permitted_roots:
               canonical_root = os.path.realpath(os.path.abspath(root))
               # Check if target is inside canonical_root
               if os.path.commonpath([target, canonical_root]) == canonical_root:
                   return True
           return False
       except Exception:
           return False
   ```
3. **Symbolic Link Protection:** Symlinks resolving outside permitted roots are caught by `os.path.realpath` and rejected.
4. **Reserved File Protection:** Windows system files (`NTUSER.DAT`, `desktop.ini`, `.sys`, `.dll`) within permitted roots can be marked hidden/inaccessible.

---

## 6. Emergency Kill Switch & Local User Primacy

The desktop user always retains physical and local supremacy over remote control:
1. **Global Emergency Hotkey:** Pressing `Ctrl + Shift + Alt + Escape` immediately severs all active WebSocket sessions, sets the server into "Maintenance Mode", and revokes active input privileges.
2. **Visual Session Indicator:** A glowing accent pill and system tray notification toast display whenever a remote session is actively sending input or reading screen frames.
3. **One-Click Session Termination:** The System Tray context menu features "Kill All Active Remote Sessions" available instantly without opening the main window.
