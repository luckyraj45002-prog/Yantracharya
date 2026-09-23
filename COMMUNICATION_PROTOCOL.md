# Yantracharya Communication Protocol

## 1. Structure
The protocol operates over a transport-agnostic stream utilizing UTF-8 encoded JSON objects, delimited by `\n`.

### Minimum Required Fields
- `protocol_version`: Must be "1.0".
- `message_id`: A UUID string guaranteeing unique identification.
- `sender_id`: Agent name (e.g., "LUCKY", "ANYA").
- `receiver_id`: Target agent name.
- `message_type`: Enum string (e.g., `HELLO`, `ACTION_REQUEST`).
- `timestamp`: Float representing seconds since the Epoch.
- `payload`: A JSON dict containing the action parameters.

### Appended Security Fields
- `nonce`: A 16-byte random hex string.
- `signature`: The HMAC-SHA256 signature string.

## 2. Canonical Serialization
Before verifying HMAC signatures, the JSON payload must be parsed, the `signature` key popped, and the object dumped using:
`json.dumps(msg, separators=(',', ':'), sort_keys=True).encode('utf-8')`

## 3. Responses
A valid response from the Dispatcher mimics the schema and populates the `request_id` field to correlate back to the original `message_id`. Responses are cryptographically signed using the same shared secret.
