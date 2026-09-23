import unittest
import time
import secrets
from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator, ReplayProtector
from yantra.core.identity import AgentIdentity, AgentContext
from yantra.core.android_permissions import AndroidDeviceState, AndroidPermission, CapabilityCategory
from yantra.agents.anya.endpoint import AnyaEndpoint, CapabilityRouter
from yantra.core.permissions import PermissionEngine
from yantra.engine.db import init_db

class MockConfirmProvider:
    def __init__(self, should_confirm=True):
        self.should_confirm = should_confirm
    def request_confirmation(self, action_description: str) -> bool:
        return self.should_confirm

class MockTransport:
    def __init__(self):
        self.sent = []
    def host_server(self, cb): pass
    def connect(self): pass
    def send(self, msg, conn=None): self.sent.append(msg)
    def receive(self, timeout=5): return None
    def stop(self): pass

class TestAnyaCapabilities(unittest.TestCase):
    def setUp(self):
        init_db()
        self.secret = secrets.token_bytes(32)
        self.auth = HMACAuthenticator(self.secret)
        self.replay = ReplayProtector(max_age_seconds=2)
        self.device_state = AndroidDeviceState("test", [AndroidPermission.CALL_PHONE])
        self.permission_engine = PermissionEngine(MockConfirmProvider(True))
        self.router = CapabilityRouter(self.device_state, self.permission_engine)

    def _create_action_msg(self, payload):
        msg = Protocol.create_message(AgentIdentity.LUCKY.name, AgentIdentity.ANYA.name, MessageType.ACTION_REQUEST, payload)
        return self.auth.sign_message(msg)

    def test_calling_capability_success(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.CALLING, "number": "12345"})
        resp = self.router.handle(msg)
        self.assertEqual(resp["status"], "success")
        self.assertEqual(resp["action"], "CALL_INITIATED")

    def test_calling_capability_invalid_number(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.CALLING, "number": "invalid"})
        with self.assertRaises(ValueError):
            self.router.handle(msg)

    def test_missing_android_permission(self):
        # device state does not have SEND_SMS
        msg = self._create_action_msg({"capability_id": CapabilityCategory.MESSAGING, "recipient": "123", "body": "test"})
        with self.assertRaises(ValueError) as ctx:
            self.router.handle(msg)
        self.assertIn("Missing required Android permission", str(ctx.exception))

    def test_denied_yantracharya_permission(self):
        # Deny from the permission engine (user says no)
        self.router.permission_engine = PermissionEngine(MockConfirmProvider(False))
        msg = self._create_action_msg({"capability_id": CapabilityCategory.CALLING, "number": "12345"})
        with self.assertRaises(ValueError) as ctx:
            self.router.handle(msg)
        self.assertIn("denied by Permission Engine", str(ctx.exception))

    def test_app_handoff_success(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.APP_HANDOFF, "app": "maps"})
        resp = self.router.handle(msg)
        self.assertEqual(resp["action"], "APP_LAUNCHED")

    def test_app_handoff_restricted(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.APP_HANDOFF, "app": "restricted_app"})
        with self.assertRaises(ValueError):
            self.router.handle(msg)

    def test_unknown_capability(self):
        msg = self._create_action_msg({"capability_id": "UNKNOWN_CAP"})
        with self.assertRaises(ValueError):
            self.router.handle(msg)
            
    def test_task_sync(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.TASK_SYNC, "task_action": "update"})
        resp = self.router.handle(msg)
        self.assertTrue(resp["synced"])
        
    def test_notification_sensitive_denied(self):
        msg = self._create_action_msg({"capability_id": CapabilityCategory.NOTIFICATIONS, "type": "sensitive"})
        with self.assertRaises(ValueError):
            self.router.handle(msg)
