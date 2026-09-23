import unittest
from yantra.core.identity import AgentIdentity, AgentContext

class TestIdentity(unittest.TestCase):
    def test_identity_creation(self):
        ctx_lucky = AgentContext(AgentIdentity.LUCKY)
        self.assertEqual(ctx_lucky.identity, AgentIdentity.LUCKY)
        
        ctx_anya = AgentContext(AgentIdentity.ANYA)
        self.assertEqual(ctx_anya.identity, AgentIdentity.ANYA)
