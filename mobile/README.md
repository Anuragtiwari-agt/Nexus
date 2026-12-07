# NEXUS Remote — Mobile Application (Phase 2)

This directory is reserved for the **NEXUS Remote Mobile Client** (Android / Flutter companion application).

## Purpose

The mobile application will pair securely with the **NEXUS Remote Windows Desktop Host Agent** (`../app/`) over local Wi-Fi (mDNS + TLS REST/WSS) and future remote relays (STUN/TURN/WebRTC).

## Integration Contracts & Documentation

Before scaffolding the mobile client inside this directory, refer to the host agent contracts already defined in this repository:

- **Protocol & Endpoints:** [../API_SPECIFICATION.md](../API_SPECIFICATION.md)
  - Discovery via mDNS service `_nexus-remote._tcp.local.` and `GET /api/v1/discovery/info`
  - Ephemeral QR/PIN pairing via `POST /api/v1/pairing/request` and `GET /api/v1/pairing/status/{token_id}`
  - Authenticated real-time WebSocket command channel at `wss://<host>:8443/ws/control`
  - Chunked file transfers via `GET/POST /api/v1/files/*`
- **Security & Trust Model:** [../SECURITY_DESIGN.md](../SECURITY_DESIGN.md)
  - Client-generated asymmetric keypair & SHA-256 fingerprint pinning
  - TLS server certificate fingerprint verification (from QR payload)
  - Monotonic command counters and 60s replay protection
- **Developer Guide:** [../DEVELOPER_GUIDE.md](../DEVELOPER_GUIDE.md)

## Planned Substructure

```text
mobile/
├── README.md        # Mobile integration overview (this file)
└── ...              # Flutter / Kotlin Android project root (upcoming Phase 2)
```
