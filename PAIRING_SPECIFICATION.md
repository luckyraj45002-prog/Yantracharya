# Pairing Specification

## Phase 4: Local Simulation
During Phase 4, the shared pairing secret is dynamically generated using Python's `secrets.token_bytes(32)`. Both the Client and the Endpoint running locally on loopback inherit this instance at runtime. The secret is intentionally dropped at process termination and is never logged to disk or console output.

## Future: Physical Device Pairing (Phase 5+)
When Anya (Android) is physically connected, the pairing flow will adhere to the following sequence:

1. **Discovery**: Lucky initiates a Local Wi-Fi or Bluetooth service.
2. **Key Exchange**: Out-of-band verification (e.g., scanning a QR code displayed by Lucky on the phone) will safely transmit the initial shared secret to Anya.
3. **Storage**: The secret will be stored encrypted on the phone's Keystore, and on Lucky's local secure credential vault.
4. **Revocation**: Either agent can issue an authenticated `REVOKE_PAIRING` command, immediately severing capabilities.
