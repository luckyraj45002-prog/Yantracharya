import unittest
from yantra.core.credentials import ProtectedCredential

class TestCredentials(unittest.TestCase):
    def test_credential_redaction(self):
        secret = "extremely_sensitive_secret_data"
        cred = ProtectedCredential(secret)
        
        # Test __str__
        self.assertEqual(str(cred), "<REDACTED_CREDENTIAL>")
        self.assertNotIn(secret, str(cred))
        
        # Test __repr__
        self.assertEqual(repr(cred), "<REDACTED_CREDENTIAL>")
        self.assertNotIn(secret, repr(cred))
        
        # Test serialization dict
        d = cred.to_dict()
        self.assertEqual(d["status"], "protected")
        self.assertNotIn(secret, str(d))
        self.assertNotIn("secret", d)
        
        # Test explicit raw access
        self.assertEqual(cred.get_raw_secret_unsafe(), secret)
        
    def test_credential_exception_leak(self):
        secret = "my_secret_token"
        cred = ProtectedCredential(secret)
        try:
            # Simulate logging or exception that dumps locals or str(object)
            raise RuntimeError(f"Error processing {cred}")
        except RuntimeError as e:
            msg = str(e)
            self.assertIn("<REDACTED_CREDENTIAL>", msg)
            self.assertNotIn(secret, msg)

if __name__ == '__main__':
    unittest.main()
