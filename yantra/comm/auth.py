import hmac
import hashlib
import secrets
import time
from yantra.comm.protocol import Protocol

class AuthenticationError(Exception):
    pass

class ReplayError(Exception):
    pass

class HMACAuthenticator:
    def __init__(self, shared_secret: bytes):
        self.shared_secret = shared_secret
        
    def sign_message(self, message: dict) -> dict:
        """Adds a cryptographic nonce and HMAC-SHA256 signature to the message."""
        if "nonce" not in message:
            message["nonce"] = secrets.token_hex(16)
            
        canonical_data = Protocol.canonical_serialize(message)
        signature = hmac.new(self.shared_secret, canonical_data, hashlib.sha256).hexdigest()
        message["signature"] = signature
        return message
        
    def verify_message(self, message: dict) -> bool:
        """Verifies the HMAC-SHA256 signature."""
        if "signature" not in message:
            raise AuthenticationError("Missing signature")
            
        canonical_data = Protocol.canonical_serialize(message)
        expected_sig = hmac.new(self.shared_secret, canonical_data, hashlib.sha256).hexdigest()
        
        # Use compare_digest to prevent timing attacks
        if not hmac.compare_digest(message["signature"], expected_sig):
            raise AuthenticationError("Invalid signature / message tampered")
            
        return True


class ReplayProtector:
    def __init__(self, max_age_seconds: int = 60):
        self.max_age_seconds = max_age_seconds
        self.seen_messages = set() # Stores (message_id, nonce)
        
    def check_and_record(self, message: dict):
        msg_time = message.get("timestamp", 0)
        now = time.time()
        
        # Check freshness window
        if now - msg_time > self.max_age_seconds:
            raise ReplayError("Message timestamp is too old (expired)")
            
        if msg_time > now + 5: # Small drift allowance
            raise ReplayError("Message timestamp is in the future")
            
        msg_id = message.get("message_id")
        nonce = message.get("nonce")
        
        if not msg_id or not nonce:
            raise ReplayError("Missing message_id or nonce for replay protection")
            
        identifier = f"{msg_id}:{nonce}"
        if identifier in self.seen_messages:
            raise ReplayError("Duplicate message (replay detected)")
            
        self.seen_messages.add(identifier)
