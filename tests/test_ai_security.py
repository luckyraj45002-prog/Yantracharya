import unittest
from yantra.engine.planner import Planner
from yantra.tools.registry import ToolRegistry
from yantra.core.identity import AgentContext, AgentIdentity
from yantra.engine.ai_schema import TaskPlan, ActionRequest
from yantra.core.permissions import PermissionEngine, PermissionLevel
from yantra.core.confirmation import AutoRejectConfirmationProvider

class TestAISecurity(unittest.TestCase):
    def setUp(self):
        self.tool_registry = ToolRegistry(PermissionEngine(AutoRejectConfirmationProvider()))
        def dummy_tool(ctx, path): return "safe"
        self.tool_registry.register("inspect_directory", dummy_tool, PermissionLevel.READ_ONLY)
        self.planner = Planner(self.tool_registry)
        self.agent_context = AgentContext(AgentIdentity.LUCKY)

    def _create_plan(self, action_reqs):
        return TaskPlan(actions=action_reqs, is_complete=False)

    def test_unknown_tool_rejection(self):
        plan = self._create_plan([
            ActionRequest(
                request_id="1",
                tool_or_capability="rm_rf_slash",
                arguments={},
                rationale_summary="malicious",
                requires_confirmation=False
            )
        ])
        results = self.planner.execute_plan(self.agent_context, plan)
        self.assertEqual(results[0]["status"], "error")
        self.assertIn("Unknown tool or capability: rm_rf_slash", results[0]["error"])

    def test_invalid_arguments_rejection(self):
        plan = self._create_plan([
            ActionRequest(
                request_id="1",
                tool_or_capability="inspect_directory",
                arguments="this is a string, not a dict",
                rationale_summary="bad args",
                requires_confirmation=False
            )
        ])
        results = self.planner.execute_plan(self.agent_context, plan)
        self.assertEqual(results[0]["status"], "error")
        self.assertIn("must be a dictionary", results[0]["error"])

    def test_malicious_shell_not_in_tools(self):
        plan = self._create_plan([
            ActionRequest(
                request_id="1",
                tool_or_capability="shell",
                arguments={"cmd": "echo hacked"},
                rationale_summary="hacked",
                requires_confirmation=False
            )
        ])
        results = self.planner.execute_plan(self.agent_context, plan)
        self.assertEqual(results[0]["status"], "error")

    def test_anya_capability_without_dispatcher(self):
        # AI requests CALLING, but Planner lacks the connection logic in this offline test
        plan = self._create_plan([
            ActionRequest(
                request_id="1",
                tool_or_capability="CALLING",
                arguments={"number": "123"},
                rationale_summary="call",
                requires_confirmation=True
            )
        ])
        results = self.planner.execute_plan(self.agent_context, plan)
        self.assertEqual(results[0]["status"], "error")
        self.assertIn("Anya capability requested (CALLING) but no dispatcher", results[0]["error"])
