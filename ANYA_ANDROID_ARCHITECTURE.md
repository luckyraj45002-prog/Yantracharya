# Anya Android Agent Architecture (Phase 10B Blueprint)

This document describes the target architecture for the real Anya Android Agent (Phase 10B), while we are currently in Phase 10A (Python-side foundation).

## Core Architecture
The Android client must be the smallest practical Android application/service needed to host the Anya agent. It avoids unnecessary UI complexity.

### Components
1. **Anya Identity & Device Identity**: Securely stores the device ID, pairing trust state, and protocol versions.
2. **Secure Communication Client**: Maintains the authenticated LAN/Wi-Fi connection to Yantracharya Core (Lucky).
3. **Capability Registry**: Exposes specific local Android capabilities (Calling, Messaging) to Lucky.
4. **Health Provider**: Periodically reports real hardware states (battery, memory, thermal) back to Lucky.
5. **Permission State Provider**: Maps Android OS permissions to Anya's capability routing.
6. **Task Synchronization & Handoff**: Handles external app launching and local note/reminder syncing.

## Execution Boundary
All actions strictly flow through:
`Identity -> Authentication -> Capability -> Permission -> Confirmation -> Execution -> Audit`

Anya is NEVER an unrestricted remote-control shell.
