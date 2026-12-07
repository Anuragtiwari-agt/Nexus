# NEXUS Remote Android — API Protocol Usage Specification
**Document:** `mobile/documentation/API_SPECIFICATION.md`  
**Protocol Version:** `1.0`  
**Kotlin Models:** `com.nexusremote.network.protocol.ProtocolModels.kt`

---

## 1. Envelope Formats

All WebSocket RPC messages sent over `wss://<host>:8443/ws/v1/control` follow `CommandRequestEnvelope`, `CommandResponseEnvelope`, and `ProtocolEventEnvelope`.

### Command Request Example (`system.get_metrics`)
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "9f27c0d2-3c8f-4e92-8b3d-27b10d1b3c14",
  "device_id": "<sha256_of_android_ecdsa_public_key_pem>",
  "action": "system.get_metrics",
  "timestamp": "2026-12-07T14:15:00Z",
  "payload": {}
}
```

### Handshake Request (`auth.handshake`)
```json
{
  "protocol_version": "1.0",
  "message_type": "command",
  "request_id": "auth-uuid",
  "device_id": "<client_id>",
  "action": "auth.handshake",
  "timestamp": "2026-12-07T14:15:00Z",
  "payload": {
    "auth_token": "<device_secret_from_EncryptedSharedPreferences>"
  }
}
```

---

## 2. REST Endpoints Consumed (`NexusHostApi.kt`)

| Method & Path | Purpose | Headers / Query |
| :--- | :--- | :--- |
| `GET /api/v1/discovery/info` | Probe host metadata & TLS SHA-256 fingerprint | Unauthenticated |
| `POST /api/v1/pairing/request` | Submit QR `token`, 6-digit `pin`, `client_name`, `client_id`, `public_key_pem` | JSON body |
| `GET /api/v1/pairing/status/{approvalId}` | Poll desktop user approval (`pending_approval` -> `approved`) | Path parameter |
| `GET /api/v1/files/download?path=...` | Stream file download inside permitted root | `X-Device-Id`, `X-Auth-Token` |
| `POST /api/v1/files/upload?target_dir=...&expected_sha256=...` | Multipart file upload with server SHA-256 verification | `X-Device-Id`, `X-Auth-Token` |

---

## 3. Known Host Limitations (v1.0.0)
- `screen.capture_frame` provides live JPEG snapshots over WSS (WebRTC peer connection is reserved for Phase B desktop signaling).
- Remote internet relay (`STUN/TURN`) is not active on Desktop Agent v1.0.0.
- `power.logoff` and `audit.list` are not registered in desktop `app/bootstrap.py`.
