import unittest
from yantra.core.permissions import PermissionEngine, PermissionLevel
from yantra.core.confirmation import AutoRejectConfirmationProvider

class TestPermissions(unittest.TestCase):
    def setUp(self):
        # Use AutoReject to test that SENSITIVE gets rejected without human input
        self.provider = AutoRejectConfirmationProvider()
        self.engine = PermissionEngine(self.provider)
        
    def test_read_only_allowed(self):
        self.assertTrue(self.engine.check_permission(PermissionLevel.READ_ONLY, "Read file"))
        
    def test_sensitive_rejected_by_default(self):
        self.assertFalse(self.engine.check_permission(PermissionLevel.SENSITIVE_ACTION, "Delete DB"))
        self.assertFalse(self.engine.check_permission(PermissionLevel.DESTRUCTIVE_ACTION, "Format disk"))
        self.assertFalse(self.engine.check_permission(PermissionLevel.EXTERNAL_ACCESS, "Connect to internet"))
