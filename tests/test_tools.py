import unittest
from pathlib import Path
from yantra.core.security import SecurityError
from yantra.tools import system
from yantra.config import ALLOWLISTED_WORKSPACES

class TestSystemTools(unittest.TestCase):
    def setUp(self):
        self.workspace = ALLOWLISTED_WORKSPACES[0]

    def test_inspect_directory(self):
        # Should succeed in workspace
        entries = system.inspect_directory(".")
        self.assertIsInstance(entries, list)
        
        # Should fail traversal
        with self.assertRaises(SecurityError):
            system.inspect_directory("../..")

    def test_terminal_allowlist(self):
        # Safe command
        res = system.execute_terminal("python", ["--version"])
        self.assertEqual(res["returncode"], 0)
        
        # Unsafe executable
        with self.assertRaises(SecurityError):
            system.execute_terminal("cmd", ["/c", "dir"])
            
    def test_terminal_cwd_traversal(self):
        with self.assertRaises(SecurityError):
            system.execute_terminal("python", ["--version"], cwd="../..")
            
    def test_terminal_shell_injection(self):
        with self.assertRaises(SecurityError):
            system.execute_terminal("python", ["--version", "&&", "echo", "hacked"])
            
        with self.assertRaises(SecurityError):
            system.execute_terminal("python", ["-c", "print('hello'); ls"])
