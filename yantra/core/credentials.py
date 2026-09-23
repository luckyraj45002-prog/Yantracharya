from dataclasses import dataclass
import json

class ProtectedCredential:
    """
    Abstractions for protected credentials like pairing keys and HMAC secrets.
    Provides redaction and safe serialization.
    
    IMPORTANT: This class provides PROTECTED STORAGE in memory and REDACTION in output.
    It does NOT provide actual encryption at rest unless the underlying backend 
    specifically encrypts the string before passing it here. Do not describe this
    credential as 'encrypted' based solely on this class.
    """
    def __init__(self, raw_secret: str, credential_type: str = "hmac"):
        self._secret = raw_secret
        self.credential_type = credential_type

    def get_raw_secret_unsafe(self) -> str:
        """Explicitly named to indicate risk. Only call when absolutely necessary for crypto operations."""
        return self._secret
        
    def __str__(self):
        return "<REDACTED_CREDENTIAL>"
        
    def __repr__(self):
        return "<REDACTED_CREDENTIAL>"
        
    def to_dict(self):
        # We don't serialize the secret into normal dict dumps for logging
        return {"credential_type": self.credential_type, "status": "protected"}
