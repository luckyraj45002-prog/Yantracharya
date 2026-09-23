import unittest
import uuid
from yantra.engine.db import init_db
from yantra.engine.task import TaskEngine
from yantra.agents.lucky.controller import LuckyController
from yantra.engine.ai_provider import MockAIProvider
from yantra.engine.planner import Planner
from yantra.tools.registry import ToolRegistry
from yantra.engine.ai_schema import TaskPlan, ActionRequest
from yantra.agents.state import AgentState

class MaxStepMockProvider(MockAIProvider):
    def generate_plan(self, context: dict) -> TaskPlan:
        # Never returns is_complete=True, causing max steps limit
        return TaskPlan(
            actions=[ActionRequest(
                request_id=str(uuid.uuid4()),
                tool_or_capability="inspect_directory",
                arguments={"path": "."},
                rationale_summary="looping",
                requires_confirmation=False
            )],
            is_complete=False
        )

class TestLuckyMultistep(unittest.TestCase):
    def setUp(self):
        init_db()
        from yantra.core.permissions import PermissionEngine
        from yantra.core.confirmation import AutoRejectConfirmationProvider
        self.registry = ToolRegistry(PermissionEngine(AutoRejectConfirmationProvider()))
        def dummy_tool(ctx, path): return "safe"
        self.registry.register("inspect_directory", dummy_tool, 1) # ReadOnly
        self.planner = Planner(self.registry)
        
    def test_max_steps_exceeded(self):
        provider = MaxStepMockProvider()
        controller = LuckyController(provider, self.planner)
        task_id = TaskEngine.create_task("Infinite Loop Task")
        
        with self.assertRaises(RuntimeError) as ctx:
            controller.run_task(task_id)
            
        self.assertIn("Maximum AI steps exceeded", str(ctx.exception))
        self.assertEqual(controller.state, AgentState.FAILED)
