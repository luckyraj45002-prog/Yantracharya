import unittest
import time
import secrets
from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator, ReplayProtector, AuthenticationError, ReplayError
from yantra.comm.dispatcher import Dispatcher, AuthorizationError
from yantra.core.identity import AgentIdentity
from yantra.engine.db import init_db

class TestCommunication(unittest.TestCase):
    def setUp(self):
        init_db()
        self.secret = secrets.token_bytes(32)
        self.auth = HMACAuthenticator(self.secret)
        self.replay = ReplayProtector(max_age_seconds=2)
        
    def test_auth_success(self):
        msg = Protocol.create_message("A", "B", MessageType.HELLO, {})
        signed = self.auth.sign_message(msg)
        self.assertTrue(self.auth.verify_message(signed))
        
    def test_auth_tampering(self):
        msg = Protocol.create_message("A", "B", MessageType.HELLO, {})
        signed = self.auth.sign_message(msg)
        signed["payload"]["hacked"] = True
        with self.assertRaises(AuthenticationError):
            self.auth.verify_message(signed)
            
    def test_replay_duplicate(self):
        msg = Protocol.create_message("A", "B", MessageType.HELLO, {})
        signed = self.auth.sign_message(msg)
        
        self.replay.check_and_record(signed)
        with self.assertRaises(ReplayError):
            self.replay.check_and_record(signed)
            
    def test_replay_expired(self):
        msg = Protocol.create_message("A", "B", MessageType.HELLO, {})
        msg["timestamp"] = time.time() - 10 # 10s old
        signed = self.auth.sign_message(msg)
        
        with self.assertRaises(ReplayError):
            self.replay.check_and_record(signed)
            
    def test_dispatcher_authorization(self):
        allowed = {AgentIdentity.LUCKY.name: [MessageType.HELLO]}
        dispatcher = Dispatcher(self.auth, self.replay, AgentIdentity.ANYA, allowed)
        dispatcher.register_handler(MessageType.HELLO, lambda m: {"ok": True})
        
        msg = Protocol.create_message(AgentIdentity.LUCKY.name, AgentIdentity.ANYA.name, MessageType.ACTION_REQUEST, {})
        signed = self.auth.sign_message(msg)
        
        # Send ACTION_REQUEST which is not allowed
        resp = dispatcher.dispatch(signed)
        self.assertEqual(resp["message_type"], MessageType.ERROR)
        self.assertIn("not authorized for capability", resp["payload"]["error"])
