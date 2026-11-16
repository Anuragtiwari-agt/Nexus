# NEXUS Remote — Database Design Specification
**Document:** DATABASE_DESIGN.md  
**Version:** 1.0.0-PROPOSED  
**Engine:** SQLite 3 (WAL Mode, Foreign Key Constraints Enabled)  
**ORM:** SQLAlchemy 2.0+ (Declarative Mapping)  

---

## 1. Overview & Storage Strategy

NEXUS Remote stores its local state in an SQLite database located at:
`%LOCALAPPDATA%\NEXUSRemote\data\nexus_remote.db`

### Engine Pragma Optimizations:
- `PRAGMA journal_mode = WAL;` (Write-Ahead Logging for high-concurrency read/write)
- `PRAGMA synchronous = NORMAL;` (Protects against corruption while maintaining speed)
- `PRAGMA foreign_keys = ON;` (Strict referential integrity)
- `PRAGMA busy_timeout = 5000;` (Handles file lock contention smoothly)

---

## 2. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    PAIRED_DEVICES ||--o{ ACTIVE_SESSIONS : "opens"
    PAIRED_DEVICES ||--o{ AUDIT_LOGS : "generates"
    PAIRED_DEVICES {
        string device_id PK "SHA-256 fingerprint of device public key"
        string device_name "Human-friendly device name (e.g., Pixel 8 Pro)"
        string client_type "android, flutter, etc."
        string public_key_pem "Ed25519 or ECDSA public key"
        string auth_token_hash "Argon2id or SHA-256 hash of device secret"
        string permissions_json "JSON array of granted permission scopes"
        boolean is_blocked "Revocation flag"
        datetime created_at "Timestamp of pairing"
        datetime last_seen_at "Timestamp of last authenticated activity"
    }
    ACTIVE_SESSIONS {
        string session_id PK "UUID v4"
        string device_id FK "References PAIRED_DEVICES"
        string client_ip "Client IPv4 or IPv6 address"
        datetime connected_at "Session initiation timestamp"
        datetime last_heartbeat "Timestamp of last pong"
        boolean is_active "True if WebSocket connection open"
    }
    PAIRING_TOKENS {
        string token_id PK "UUID v4"
        string token_hash "HMAC-SHA256 of ephemeral token"
        string pin_code "6-digit temporary numeric PIN"
        datetime expires_at "Expiration timestamp (TTL: 180s)"
        boolean is_used "Single-use flag"
        string client_metadata "Optional remote device proposal info"
    }
    AUDIT_LOGS {
        integer log_id PK "Auto-incrementing primary key"
        datetime timestamp "Event timestamp (UTC)"
        string device_id "Device ID or NULL if unauthenticated"
        string client_ip "Source IP address"
        string category "AUTH, INPUT, FILE, SYSTEM, POWER, APP"
        string action "Specific action string (e.g., file.download)"
        string status "SUCCESS, DENIED, FAILED, WARNING"
        string details_json "Structured execution metadata"
    }
    APP_SETTINGS {
        string key PK "Setting identifier (e.g., server.port)"
        string value "Serialized value or DPAPI-encrypted blob"
        boolean is_encrypted "Indicates whether DPAPI was applied"
        datetime updated_at "Timestamp of last configuration update"
    }
    PERMITTED_DIRECTORIES {
        integer id PK "Auto-incrementing primary key"
        string alias "User-friendly name (e.g., My Documents)"
        string canonical_path "Resolved canonical Windows path"
        boolean is_read_only "Write-protection toggle"
        boolean is_active "Enable/disable switch"
        datetime created_at "Registration timestamp"
    }
```

---

## 3. Schema Definitions

### 3.1 Table: `paired_devices`
Stores devices that have successfully completed the pairing handshake and received explicit desktop authorization.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `device_id` | VARCHAR(64) | PRIMARY KEY | Unique hex-encoded SHA-256 fingerprint |
| `device_name` | VARCHAR(128) | NOT NULL | Device model or user-provided label |
| `client_type` | VARCHAR(32) | NOT NULL, DEFAULT 'android' | Client architecture tag |
| `public_key_pem` | TEXT | NOT NULL | Device public key for message signature verification |
| `auth_token_hash`| VARCHAR(128) | NOT NULL | Hash of the shared permanent secret |
| `permissions_json`| TEXT | NOT NULL | JSON array: `["input","files","system","power","apps"]` |
| `is_blocked` | BOOLEAN | NOT NULL, DEFAULT 0 | 1 = revoked/blocked, 0 = active |
| `created_at` | DATETIME | NOT NULL | Timestamp when pairing was approved |
| `last_seen_at` | DATETIME | NULL | Timestamp of last command or session |

### 3.2 Table: `active_sessions`
Tracks currently open WebSocket connections.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `session_id` | VARCHAR(36) | PRIMARY KEY | UUIDv4 session identifier |
| `device_id` | VARCHAR(64) | FOREIGN KEY -> `paired_devices.device_id` | Associated paired device |
| `client_ip` | VARCHAR(45) | NOT NULL | Remote client IP address |
| `connected_at` | DATETIME | NOT NULL | Timestamp when session began |
| `last_heartbeat` | DATETIME | NOT NULL | Updated upon every ping/pong |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT 1 | Session status flag |

### 3.3 Table: `pairing_tokens`
Ephemeral tokens created when the user initiates pairing in the GUI.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `token_id` | VARCHAR(36) | PRIMARY KEY | Unique ID |
| `token_hash` | VARCHAR(64) | NOT NULL, UNIQUE | SHA-256 hash of secret token in QR code |
| `pin_code` | VARCHAR(6) | NOT NULL | 6-digit verification PIN |
| `expires_at` | DATETIME | NOT NULL | Expiry threshold (typically `now() + 180s`) |
| `is_used` | BOOLEAN | NOT NULL, DEFAULT 0 | Set to 1 once consumed |
| `client_metadata`| TEXT | NULL | JSON info submitted by client during pairing |

### 3.4 Table: `audit_logs`
Immutable audit log recording all security, command, and connection events.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `log_id` | INTEGER | PRIMARY KEY AUTOINCREMENT | Sequential ID |
| `timestamp` | DATETIME | NOT NULL, INDEX | Event occurrence timestamp (UTC) |
| `device_id` | VARCHAR(64) | NULL, INDEX | Device ID if authenticated |
| `client_ip` | VARCHAR(45) | NOT NULL | Source IP |
| `category` | VARCHAR(32) | NOT NULL, INDEX | `AUTH`, `INPUT`, `FILE`, `SYSTEM`, `POWER`, `APP` |
| `action` | VARCHAR(64) | NOT NULL | Command string, e.g., `power.lock` |
| `status` | VARCHAR(16) | NOT NULL | `SUCCESS`, `DENIED`, `ERROR` |
| `details_json` | TEXT | NULL | Sanitized event parameters and error details |

### 3.5 Table: `app_settings`
Configuration key-value store. Sensitive entries (e.g., server private keys) are encrypted via Windows DPAPI before storage.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `key` | VARCHAR(64) | PRIMARY KEY | Configuration key name |
| `value` | TEXT | NOT NULL | Serialized or encrypted string value |
| `is_encrypted` | BOOLEAN | NOT NULL, DEFAULT 0 | Indicates DPAPI encryption applied |
| `updated_at` | DATETIME | NOT NULL | Last modification timestamp |

### 3.6 Table: `permitted_directories`
Whitelist of filesystem paths accessible by the file management module.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT | Sequential ID |
| `alias` | VARCHAR(64) | NOT NULL | Display label (e.g. "Documents") |
| `canonical_path`| TEXT | NOT NULL, UNIQUE | Absolute canonical path (e.g. `C:\Users\User\Documents`) |
| `is_read_only` | BOOLEAN | NOT NULL, DEFAULT 0 | 1 = forbid write/delete, 0 = read/write |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT 1 | Toggle switch |
| `created_at` | DATETIME | NOT NULL | Registration timestamp |
