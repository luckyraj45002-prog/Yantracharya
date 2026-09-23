import unittest
from yantra.engine import db
from yantra.core.audit import AuditLogger
from yantra.core.identity import AgentContext, AgentIdentity

class TestAudit(unittest.TestCase):
    def setUp(self):
        db.init_db()
        self.context = AgentContext(AgentIdentity.LUCKY)
        
    def test_audit_logging(self):
        AuditLogger.log_action(self.context, "test_action", "target1", "SUCCESS", "details")
        
        logs = AuditLogger.get_recent_logs(limit=1)
        self.assertEqual(len(logs), 1)
        self.assertEqual(logs[0]['action'], "test_action")
        self.assertEqual(logs[0]['agent_id'], "LUCKY")
