import unittest
from yantra.engine import db
from yantra.engine.planner import Planner
from yantra.engine.ai_schema import TaskPlan, ActionRequest
from yantra.tools.registry import get_default_registry
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import AutoRejectConfirmationProvider
from yantra.core.identity import AgentContext, AgentIdentity

class TestPlanner(unittest.TestCase):
    def setUp(self):
        db.init_db()
        self.permission_engine = PermissionEngine(AutoRejectConfirmationProvider())
        self.registry = get_default_registry(self.permission_engine)
        self.planner = Planner(self.registry)
        self.agent_context = AgentContext(AgentIdentity.LUCKY)
        
    def test_planner_execution(self):
        plan = TaskPlan(actions=[
            ActionRequest("1", "inspect_directory", {"path": "."}, "test", False)
        ], is_complete=False)
        results = self.planner.execute_plan(self.agent_context, plan)
        self.assertEqual(len(results), 1)
        self.assertEqual(results[0]["status"], "success")
        self.assertIsInstance(results[0]["result"], list)
