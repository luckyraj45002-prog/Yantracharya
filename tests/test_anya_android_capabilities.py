import unittest
from yantra.agents.anya.capabilities import (
    CallingAdapter, MessagingAdapter, NotificationAdapter, 
    AppHandoffAdapter, TaskSyncAdapter, PhoneStatusAdapter,
    RemindersAdapter, NotesAdapter
)
from yantra.core.android_permissions import MockAndroidPermissionProvider, AndroidPermission, AndroidPermissionState

class TestAnyaAndroidCapabilities(unittest.TestCase):
    def setUp(self):
        self.perm_provider = MockAndroidPermissionProvider()
        self.device_id = "test_anya_device"

    def test_calling_boundary_permission_denied(self):
        # NOT_REQUESTED or DENIED
        adapter = CallingAdapter(self.device_id, self.perm_provider)
        with self.assertRaises(PermissionError):
            adapter.execute({"number": "12345"})

    def test_calling_boundary_permission_granted(self):
        self.perm_provider.grant(self.device_id, AndroidPermission.CALL_PHONE)
        adapter = CallingAdapter(self.device_id, self.perm_provider)
        res = adapter.execute({"number": "12345"})
        self.assertEqual(res["status"], "success")
        self.assertEqual(res["number"], "12345")

    def test_messaging_boundary(self):
        self.perm_provider.grant(self.device_id, AndroidPermission.SEND_SMS)
        adapter = MessagingAdapter(self.device_id, self.perm_provider)
        res = adapter.execute({"recipient": "999", "body": "hello world"})
        self.assertEqual(res["status"], "success")
        
        # Missing body
        with self.assertRaises(ValueError):
            adapter.execute({"recipient": "999"})

    def test_notification_filtering(self):
        self.perm_provider.grant(self.device_id, AndroidPermission.BIND_NOTIFICATION_LISTENER_SERVICE)
        adapter = NotificationAdapter(self.device_id, self.perm_provider)
        
        # Safe is allowed
        res = adapter.execute({"type": "safe"})
        self.assertEqual(res["status"], "success")
        
        # Sensitive is rejected
        with self.assertRaises(ValueError):
            adapter.execute({"type": "sensitive"})

    def test_app_handoff(self):
        # No specific Android permission mapped, rely on Yantra auth
        adapter = AppHandoffAdapter(self.device_id, self.perm_provider)
        res = adapter.execute({"app": "calculator"})
        self.assertEqual(res["status"], "success")
        
        # Restricted app should fail
        with self.assertRaises(ValueError):
            adapter.execute({"app": "restricted_app"})

if __name__ == '__main__':
    unittest.main()
