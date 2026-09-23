# Anya Android Communication (Phase 10B Blueprint)

## Transport Architecture
The future communication link between Yantracharya Core (Lucky) and the Anya Android Agent is an **Authenticated Network Transport**.

- **Not Same-Host IPC**: Unlike Phase 4 simulation (which uses local sockets), Phase 10B describes a real TCP/IP boundary (e.g. Wi-Fi LAN, VPN, or a secure tunnel).
- **Protocol Reuse**: The protocol strictly reuses the Phase 4 Payload structure (`HELLO`, `ACTION_REQUEST`, `RESPONSE`, `STOP`).
- **Security**: Authenticated using the HMAC shared secret established during pairing. 

## Protocol Flow (Future)
1. **Discovery**: LAN broadcast or manual IP entry.
2. **User Approval**: Visual confirmation on both screens.
3. **Pairing**: Key exchange (out of band or Diffie-Hellman) stored via `ProtectedCredential`.
4. **Authentication**: Challenge-response over the LAN transport.
5. **Capability Negotiation**: Agent sends supported capabilities.
6. **READY**: Main execution loop begins.
