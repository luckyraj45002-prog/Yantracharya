# Yantracharya Phase 4: Communication Architecture

## Overview
This architecture defines the secure boundary between the Yantracharya Core (Lucky desktop agent) and the Yantracharya Mobile Endpoint (Anya phone agent). It is entirely decoupled from the CLI, Planner, and AI provider logic.

## Logical Flow
```
[Lucky Client]
      ↓ (TCP Transport)
[Anya Server]
      ↓
[Dispatcher] 
      ├─ authenticate signature (HMAC)
      ├─ verify replay protection (Nonce & Timestamp)
      ├─ authorize capabilities (Identity checks)
      ├─ [Permission Engine] (Action bounds check)
      └─ execute ActionHandler
      ↓
[Audit Logger]
```

## Security Posture
- **Identity Isolation**: Lucky and Anya are treated as discrete cryptographic identities. Anya never inherits Lucky's desktop file permissions.
- **Dependency Free**: Built using Python's standard `hashlib`, `hmac`, `socket`, and `json`.
- **Capability Routing**: Authentication alone does not permit execution. The Dispatcher maps the sender's identity to a strict list of allowed `MessageTypes`.
- **STOP Handling**: A dedicated, prioritized handler gracefully handles authenticated `STOP` signals, immediately freezing execution states.
- **Local Simulation**: In Phase 4, the transport is bound strictly to `127.0.0.1`. When a real Android agent is implemented, the TCP sockets will be upgraded to an authenticated TLS network channel.
