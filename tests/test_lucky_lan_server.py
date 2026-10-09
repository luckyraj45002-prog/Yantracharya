"""
Unit and integration tests for Lucky's secure laptop-side LAN service (Phase 12a).
Runs strictly on loopback (127.0.0.1) — no phone, no external network exposure.
"""

import json
import secrets
import socket
import time
import unittest

from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator
from yantra.comm.server import (
    LuckyLANServer,
    validate_bind_address,
    load_lan_shared_secret,
    DEFAULT_HOST,
)
from yantra.core.identity import AgentIdentity
from yantra.engine.db import init_db


class TestLuckyLANServer(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        init_db()

    def setUp(self):
        self.secret = secrets.token_bytes(32)
        self.client_auth = HMACAuthenticator(self.secret)
        # Use port 0 to let OS allocate an ephemeral port, preventing port collisions
        self.server = LuckyLANServer(
            host="127.0.0.1",
            port=0,
            shared_secret=self.secret,
            allow_test_secret=True,
            max_message_bytes=1024,  # Smaller limit for fast test verification
        )
        self.server.start()
        self.port = self.server.port

    def tearDown(self):
        self.server.stop()

    def _send_receive_raw(self, raw_bytes: bytes, timeout: float = 3.0) -> bytes:
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            s.settimeout(timeout)
            s.connect(("127.0.0.1", self.port))
            s.sendall(raw_bytes)
            received = b""
            while b"\n" not in received:
                chunk = s.recv(4096)
                if not chunk:
                    break
                received += chunk
            return received

    def _send_message(self, msg: dict, timeout: float = 3.0) -> dict:
        data = json.dumps(msg).encode("utf-8") + b"\n"
        raw_resp = self._send_receive_raw(data, timeout=timeout)
        self.assertTrue(len(raw_resp) > 0, "No response received from server")
        line = raw_resp.split(b"\n", 1)[0].decode("utf-8")
        return json.loads(line)

    def _create_signed_request(self, msg_type: str, payload: dict, sender: str = "ANYA", receiver: str = "LUCKY") -> dict:
        msg = Protocol.create_message(
            sender_id=sender,
            receiver_id=receiver,
            msg_type=msg_type,
            payload=payload,
        )
        return self.client_auth.sign_message(msg)

    # 1. Valid authenticated ping and hello
    def test_valid_authenticated_hello(self):
        req = self._create_signed_request(MessageType.HELLO, {})
        resp = self._send_message(req)

        # Server response must be signed and verified
        self.assertTrue(self.client_auth.verify_message(resp))
        self.assertEqual(resp["receiver_id"], "ANYA")
        self.assertEqual(resp["sender_id"], "LUCKY")
        self.assertEqual(resp["request_id"], req["message_id"])
        self.assertEqual(resp["payload"]["status"], "success")
        self.assertEqual(resp["payload"]["data"]["response"], "Hello from Lucky!")
        self.assertEqual(resp["payload"]["data"]["status"], "ready")

    def test_valid_authenticated_ping_heartbeat(self):
        req = self._create_signed_request(MessageType.HEARTBEAT, {})
        resp = self._send_message(req)

        self.assertTrue(self.client_auth.verify_message(resp))
        self.assertEqual(resp["payload"]["status"], "success")
        self.assertEqual(resp["payload"]["data"]["status"], "alive")

    # 2. Tampered HMAC
    def test_tampered_hmac_payload(self):
        req = self._create_signed_request(MessageType.HELLO, {})
        # Tamper payload after signing
        req["payload"]["malicious"] = True
        resp = self._send_message(req)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("Invalid signature", resp["payload"]["error"])

    def test_tampered_hmac_signature(self):
        req = self._create_signed_request(MessageType.HELLO, {})
        req["signature"] = "0" * 64
        resp = self._send_message(req)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("Invalid signature", resp["payload"]["error"])

    # 3. Replay and duplicate message
    def test_replay_duplicate_message(self):
        req = self._create_signed_request(MessageType.HELLO, {})
        resp1 = self._send_message(req)
        self.assertEqual(resp1["payload"]["status"], "success")

        # Second send of identical message should trigger replay detection
        resp2 = self._send_message(req)
        self.assertEqual(resp2["message_type"], MessageType.ERROR)
        self.assertIn("replay detected", resp2["payload"]["error"])

    def test_replay_expired_timestamp(self):
        req = Protocol.create_message("ANYA", "LUCKY", MessageType.HELLO, {})
        req["timestamp"] = time.time() - 120  # 2 minutes in past
        signed = self.client_auth.sign_message(req)

        resp = self._send_message(signed)
        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("expired", resp["payload"]["error"])

    # 4. Malformed and oversized input
    def test_malformed_json_input(self):
        raw_garbage = b"NOT_VALID_JSON_AT_ALL\n"
        raw_resp = self._send_receive_raw(raw_garbage)
        line = raw_resp.split(b"\n", 1)[0].decode("utf-8")
        resp = json.loads(line)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("Malformed JSON", resp["payload"]["error"])

    def test_oversized_input(self):
        # Server configured with max_message_bytes=1024
        huge_payload = b"X" * 2048 + b"\n"
        raw_resp = self._send_receive_raw(huge_payload)
        line = raw_resp.split(b"\n", 1)[0].decode("utf-8")
        resp = json.loads(line)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("size exceeds maximum limit", resp["payload"]["error"])

    # 5. Unknown identities
    def test_unknown_sender_identity(self):
        req = self._create_signed_request(MessageType.HELLO, {}, sender="UNKNOWN_ATTACKER")
        resp = self._send_message(req)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("not authorized", resp["payload"]["error"])

    def test_unknown_receiver_identity(self):
        req = self._create_signed_request(MessageType.HELLO, {}, receiver="WRONG_RECEIVER")
        resp = self._send_message(req)

        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("not intended for this endpoint", resp["payload"]["error"])

    # 6. STOP behavior
    def test_authenticated_stop_behavior(self):
        stop_req = self._create_signed_request(MessageType.STOP, {})
        resp = self._send_message(stop_req)

        self.assertTrue(self.client_auth.verify_message(resp))
        self.assertEqual(resp["payload"]["status"], "success")
        self.assertIn("halted securely", resp["payload"]["data"]["status"])

        # Subsequent messages should be blocked
        subsequent_req = self._create_signed_request(MessageType.HELLO, {})
        subsequent_resp = self._send_message(subsequent_req)
        self.assertEqual(subsequent_resp["message_type"], MessageType.ERROR)
        self.assertIn("System is STOPPED", subsequent_resp["payload"]["error"])

    # 7. Security and address binding checks
    def test_bind_address_prohibitions(self):
        # Binding to 0.0.0.0 is prohibited
        with self.assertRaises(ValueError) as ctx:
            validate_bind_address("0.0.0.0")
        self.assertIn("prohibited", str(ctx.exception))

        # Binding to public IP is prohibited
        with self.assertRaises(ValueError) as ctx:
            validate_bind_address("8.8.8.8", lan_mode=True)
        self.assertIn("not a private IPv4 address", str(ctx.exception))

        # Binding to LAN IP without explicit lan_mode is prohibited
        with self.assertRaises(ValueError) as ctx:
            validate_bind_address("192.168.1.50", lan_mode=False)
        self.assertIn("requires explicit lan_mode=True", str(ctx.exception))

        # Valid private LAN IP with lan_mode=True passes
        valid_lan = validate_bind_address("192.168.1.50", lan_mode=True)
        self.assertEqual(valid_lan, "192.168.1.50")

    def test_live_mode_rejects_mock_secret(self):
        mock_env = {"LUCKY_LAN_SECRET": "mock_secret_key_123"}
        with self.assertRaises(ValueError) as ctx:
            load_lan_shared_secret(environ=mock_env, allow_test_secret=False)
        self.assertIn("Insecure or mock secret rejected", str(ctx.exception))


if __name__ == "__main__":
    unittest.main()
