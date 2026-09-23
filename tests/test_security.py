import unittest
from pathlib import Path
from yantra.core.security import PathSecurity, SecurityError
from yantra import config

class TestSecurity(unittest.TestCase):
    def test_safe_path_resolution(self):
        base = config.ALLOWLISTED_WORKSPACES[0]
        safe_target = base / "some_file.txt"
        
        resolved = PathSecurity.resolve_safe_path(str(safe_target))
        self.assertEqual(resolved, safe_target.resolve())
        
    def test_path_traversal_blocked(self):
        base = config.ALLOWLISTED_WORKSPACES[0]
        # Attempt traversal
        unsafe_target = base / ".." / ".." / "Windows" / "System32"
        
        with self.assertRaises(SecurityError):
            PathSecurity.resolve_safe_path(str(unsafe_target))
