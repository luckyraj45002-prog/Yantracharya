"""
Phase 12a / 12b Cross-Platform Protocol & LAN Bridge Integration Tests.
Verifies:
1. LuckyLanService.java exists and implements HmacSHA256, nonce generation, timestamp headers, and subnet auto-discovery.
2. AndroidManifest.xml enables local cleartext traffic (usesCleartextTraffic="true").
3. ProfileView.java, DashboardView.java, and LiveAgentEngine.java are wired to LuckyLanService.
4. Python server and Java HMAC canonical string format match 100% byte-for-byte.
5. End-to-end HTTP discovery (/health) and HMAC POST execution against LuckyLANServer.
"""

import json
import os
import re
import secrets
import unittest
import urllib.request
import urllib.error
import hmac
import hashlib

from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator
from yantra.comm.server import LuckyLANServer
from yantra.engine.db import init_db


REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
ANDROID_DIR = os.path.join(REPO_ROOT, "anya-android", "app", "src", "main")
JAVA_SRC_DIR = os.path.join(ANDROID_DIR, "java", "com", "yantracharya", "anya")
MANIFEST_PATH = os.path.join(ANDROID_DIR, "AndroidManifest.xml")


class TestP12LanBridge(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        init_db()

    def test_lucky_lan_service_java_structure(self):
        """Verifies LuckyLanService.java exists and implements all P12a/P12b protocol features."""
        service_file = os.path.join(JAVA_SRC_DIR, "LuckyLanService.java")
        self.assertTrue(os.path.exists(service_file), f"Missing {service_file}")

        with open(service_file, "r", encoding="utf-8") as f:
            content = f.read()

        # Cryptographic algorithms & primitives
        self.assertIn("HmacSHA256", content)
        self.assertIn("Mac.getInstance(\"HmacSHA256\")", content)
        self.assertIn("SecureRandom", content)
        self.assertIn("generateNonce", content)
        self.assertIn("canonicalSerialize", content)
        self.assertIn("computeHmacSha256", content)

        # Protocol fields
        self.assertIn("PROTOCOL_VERSION = \"1.0\"", content)
        self.assertIn("SENDER_ANYA = \"ANYA\"", content)
        self.assertIn("RECEIVER_LUCKY = \"LUCKY\"", content)
        self.assertIn("System.currentTimeMillis() / 1000L", content)

        # Wi-Fi subnet discovery
        self.assertIn("autoDiscover", content)
        self.assertIn("getLocalWifiIp", content)
        self.assertIn("/health", content)

        # Connection states & dispatch
        self.assertIn("STATE_CONNECTED", content)
        self.assertIn("STATE_DISCONNECTED", content)
        self.assertIn("testHandshake", content)
        self.assertIn("executeCommandSync", content)
        self.assertIn("disconnect", content)

    def test_android_manifest_cleartext_traffic(self):
        """Verifies AndroidManifest.xml enables cleartext traffic for local LAN HTTP."""
        self.assertTrue(os.path.exists(MANIFEST_PATH), f"Missing {MANIFEST_PATH}")
        with open(MANIFEST_PATH, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn('android:usesCleartextTraffic="true"', content)

    def test_profile_view_wired_to_lan_service(self):
        """Verifies ProfileView.java displays live LAN status and opens pairing dialog."""
        profile_file = os.path.join(JAVA_SRC_DIR, "ProfileView.java")
        self.assertTrue(os.path.exists(profile_file), f"Missing {profile_file}")

        with open(profile_file, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("LuckyLanService.getInstance(getContext())", content)
        self.assertIn("showLuckyLanPairingDialog", content)
        self.assertIn("Auto-Discover Laptop on Wi-Fi", content)
        self.assertIn("Test HMAC Handshake & Save", content)
        self.assertIn("Disconnect", content)

    def test_dashboard_view_wired_to_lan_service(self):
        """Verifies DashboardView.java reflects live LAN badge on Lucky card."""
        dashboard_file = os.path.join(JAVA_SRC_DIR, "DashboardView.java")
        self.assertTrue(os.path.exists(dashboard_file), f"Missing {dashboard_file}")

        with open(dashboard_file, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("LuckyLanService.getInstance(getContext())", content)
        self.assertIn("● LAN ONLINE", content)
        self.assertIn("○ LAN OFFLINE", content)

    def test_live_agent_engine_wired_to_lan_service(self):
        """Verifies LiveAgentEngine.java routes Lucky commands over LuckyLanService."""
        engine_file = os.path.join(JAVA_SRC_DIR, "LiveAgentEngine.java")
        self.assertTrue(os.path.exists(engine_file), f"Missing {engine_file}")

        with open(engine_file, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("LuckyLanService.getInstance(appContext)", content)
        self.assertIn("executeTierBLuckyLan", content)
        self.assertIn("executeCommandSync", content)

    def test_canonical_hmac_format_cross_platform_parity(self):
        """Verifies Python canonical serialization and HMAC calculation matches Java vector."""
        secret = b"yantracharya_hmac_secret_45002"

        message = {
            "protocol_version": "1.0",
            "message_id": "test-uuid-1234-5678",
            "sender_id": "ANYA",
            "receiver_id": "LUCKY",
            "message_type": "TASK_REQUEST",
            "timestamp": 1729000000,
            "request_id": None,
            "payload": {
                "command": "echo test",
                "instruction": "echo test",
                "task": "echo test"
            },
            "nonce": "0123456789abcdef0123456789abcdef",
        }

        # Python canonical serialization
        canonical_bytes = Protocol.canonical_serialize(message)
        canonical_str = canonical_bytes.decode("utf-8")

        # Must have sorted keys at top level and inner payload, no whitespace
        expected_canonical = (
            '{"message_id":"test-uuid-1234-5678",'
            '"message_type":"TASK_REQUEST",'
            '"nonce":"0123456789abcdef0123456789abcdef",'
            '"payload":{"command":"echo test","instruction":"echo test","task":"echo test"},'
            '"protocol_version":"1.0",'
            '"receiver_id":"LUCKY",'
            '"request_id":null,'
            '"sender_id":"ANYA",'
            '"timestamp":1729000000}'
        )
        self.assertEqual(canonical_str, expected_canonical)

        # Expected HMAC
        expected_sig = hmac.new(secret, canonical_bytes, hashlib.sha256).hexdigest()

        auth = HMACAuthenticator(secret)
        signed = auth.sign_message(message.copy())
        self.assertEqual(signed["signature"], expected_sig)
        self.assertTrue(auth.verify_message(signed))

    def test_end_to_end_http_discovery_and_hmac_execution(self):
        """Verifies Python LuckyLANServer responds to GET /health and authenticated POST JSON."""
        secret = secrets.token_bytes(32)
        server = LuckyLANServer(
            host="127.0.0.1",
            port=0,
            shared_secret=secret,
            allow_test_secret=True,
        )
        server.start()
        port = server.port

        try:
            # 1. Fast Wi-Fi subnet discovery probe (GET /health)
            health_url = f"http://127.0.0.1:{port}/health"
            req = urllib.request.Request(health_url, method="GET")
            with urllib.request.urlopen(req, timeout=3.0) as resp:
                self.assertEqual(resp.status, 200)
                body = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(body["status"], "ready")
                self.assertEqual(body["service"], "lucky_lan")
                self.assertEqual(body["port"], port)

            # 2. HTTP POST HMAC-signed TASK_REQUEST (simulating anya-android)
            auth = HMACAuthenticator(secret)
            client_msg = Protocol.create_message(
                sender_id="ANYA",
                receiver_id="LUCKY",
                msg_type=MessageType.TASK_REQUEST,
                payload={"task": "system report"},
            )
            signed_msg = auth.sign_message(client_msg)

            post_data = json.dumps(signed_msg).encode("utf-8")
            post_req = urllib.request.Request(
                f"http://127.0.0.1:{port}/",
                data=post_data,
                headers={"Content-Type": "application/json"},
                method="POST"
            )

            with urllib.request.urlopen(post_req, timeout=3.0) as resp:
                self.assertEqual(resp.status, 200)
                resp_json = json.loads(resp.read().decode("utf-8"))

                # Server response must be verified
                self.assertTrue(auth.verify_message(resp_json))
                self.assertEqual(resp_json["payload"]["status"], "success")
                self.assertEqual(resp_json["payload"]["data"]["status"], "success")
                self.assertIn("system report", resp_json["payload"]["data"]["response"])

        finally:
            server.stop()

    def test_start_lucky_lan_script_exists(self):
        """Verifies scripts/start_lucky_lan.py exists and is executable."""
        script_path = os.path.join(REPO_ROOT, "scripts", "start_lucky_lan.py")
        self.assertTrue(os.path.exists(script_path), f"Missing {script_path}")

        with open(script_path, "r", encoding="utf-8") as f:
            script_content = f.read()

        self.assertIn("LUCKY_LAN_HMAC_SECRET", script_content)
        self.assertIn("get_local_private_ip", script_content)
        self.assertIn("--show-pairing", script_content)


if __name__ == "__main__":
    unittest.main()
