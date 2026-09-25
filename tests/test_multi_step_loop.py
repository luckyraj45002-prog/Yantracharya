import unittest
from yantra.engine import db
from yantra.engine.task import TaskEngine, TaskStatus
from yantra.engine.ai_schema import TaskPlan, ActionRequest
from yantra.agents.lucky.multi_step_loop import MultiStepLuckyController
from yantra.engine.planner import Planner
from yantra.tools.registry import get_default_registry
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import AutoRejectConfirmationProvider
from yantra.agents.context import TaskContextManager

class MockAIProvider:
    def __init__(self, plans):
        self.plans = plans
        self.call_count = 0
        self.last_context = None
        
    def generate_plan(self, context):
        self.last_context = context
        plan = self.plans[self.call_count]
        self.call_count += 1
        return plan

class TestMultiStepLoop(unittest.TestCase):
    def setUp(self):
        db.init_db()
        
    def test_multi_step_execution_slices_plan_and_replans(self):
        plan1 = TaskPlan(
            actions=[
                ActionRequest("req1", "inspect_directory", {"path": "."}, "", False),
                ActionRequest("req2", "inspect_directory", {"path": "."}, "", False)
            ],
            is_complete=False
        )
        plan2 = TaskPlan(
            actions=[],
            is_complete=True,
            completion_summary="Done"
        )
        
        provider = MockAIProvider([plan1, plan2])
        permission_engine = PermissionEngine(AutoRejectConfirmationProvider())
        planner = Planner(get_default_registry(permission_engine))
        
        controller = MultiStepLuckyController(provider, planner)
        task_id = TaskEngine.create_task("Multi-step test", "")
        
        controller.run_task(task_id)
        
        self.assertEqual(provider.call_count, 2)
        
        ctx = provider.last_context
        # It should have executed ONLY the first action from plan1, then replanned.
        # So execution_history has length 1.
        self.assertEqual(len(ctx["execution_history"]), 1)
        self.assertEqual(ctx["execution_history"][0]["request_id"], "req1")
        self.assertEqual(ctx["execution_history"][0]["status"], "success")
        
        self.assertEqual(TaskEngine.get_task(task_id)["status"], TaskStatus.COMPLETED)
