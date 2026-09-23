import unittest
from yantra.engine import db, task
from yantra.engine.task import TaskEngine, TaskStatus
from yantra.agents.lucky.controller import LuckyController
from yantra.agents.state import AgentState
from yantra.engine.ai_provider import MockAIProvider
from yantra.engine.ai_schema import ActionRequest, TaskPlan
from yantra.engine.planner import Planner
from yantra.tools.registry import get_default_registry, ToolRegistry
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import AutoRejectConfirmationProvider

class TestLuckyAgent(unittest.TestCase):
    def setUp(self):
        db.init_db()
        self.task_id = task.TaskEngine.create_task("Test Lucky Context", "Stub test")
        
        # Setup system without human input
        self.permission_engine = PermissionEngine(AutoRejectConfirmationProvider())
        self.registry = get_default_registry(self.permission_engine)
        self.planner = Planner(self.registry)
        
    def test_successful_run(self):
        class SteppedProvider(MockAIProvider):
            def __init__(self):
                super().__init__()
                self.step = 0
            def generate_plan(self, context):
                self.step += 1
                if self.step == 1:
                    return TaskPlan(actions=[ActionRequest("1", "inspect_directory", {"path": "."}, "Inspect", False)], is_complete=False)
                return TaskPlan(actions=[], is_complete=True)
                
        provider = SteppedProvider()
        controller = LuckyController(provider, self.planner)
        
        self.assertEqual(controller.state, AgentState.IDLE)
        controller.run_task(self.task_id)
        self.assertEqual(controller.state, AgentState.COMPLETED)
        
        # Verify db status
        t = task.TaskEngine.get_task(self.task_id)
        self.assertEqual(t['status'], task.TaskStatus.COMPLETED)
        
    def test_cancellation(self):
        # A mock AI provider that sets the cancel flag mid-generation 
        # to simulate async cancellation before planning is fully passed to Planner
        class CancellingProvider(MockAIProvider):
            def __init__(self, controller):
                self.controller = controller
                super().__init__()
            def generate_plan(self, context):
                self.controller.cancel() # Trigger cancel
                return super().generate_plan(context)
                
        controller = LuckyController(None, self.planner)
        provider = CancellingProvider(controller)
        controller.ai_provider = provider
        
        controller.run_task(self.task_id)
        
        self.assertEqual(controller.state, AgentState.STOPPED)
        t = task.TaskEngine.get_task(self.task_id)
        status = t['status']
        self.assertEqual(status, TaskStatus.STOPPED)
        
    def test_cancel_with_uncertain_side_effects(self):
        # Inject side effect into history
        class SideEffectAIProvider(MockAIProvider):
            def generate_plan(self, context: dict):
                # Fake side-effect execution
                context.setdefault("execution_history", []).append({
                    "requires_confirmation": True,
                    "tool_name": "make_call",
                    "status": "success"
                })
                # Simulate cancellation during loop
                self.controller.cancel()
                return super().generate_plan(context)
                
        provider = SideEffectAIProvider()
        planner = Planner(ToolRegistry(PermissionEngine(AutoRejectConfirmationProvider())))
        controller = LuckyController(provider, planner)
        provider.controller = controller
        
        task_id = TaskEngine.create_task("Test Side Effect Cancel", "")
        controller.run_task(task_id)
        
        status = TaskEngine.get_task(task_id)["status"]
        self.assertEqual(status, TaskStatus.REVIEW_REQUIRED)
        
    def test_failure_on_unknown_tool(self):
        provider = MockAIProvider(mock_actions=[
            ActionRequest(
                request_id="1",
                tool_or_capability="does_not_exist",
                arguments={},
                rationale_summary="Bad tool",
                requires_confirmation=False
            )
        ], is_complete=False)
        controller = LuckyController(provider, self.planner)
        
        with self.assertRaises(RuntimeError) as ctx:
            controller.run_task(self.task_id)
            
        self.assertIn("Maximum AI steps exceeded", str(ctx.exception))
        self.assertEqual(controller.state, AgentState.FAILED)

    def test_migration_checkpoint_pending(self):
        class DisconnectHealthProvider:
            def get_health(self, device_id):
                from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
                # Simulate device becoming UNAVAILABLE
                return DeviceHealthSnapshot(
                    device_id=device_id, state=DeviceHealthState.UNAVAILABLE,
                    cpu_utilization=0, memory_available_gb=0, battery_percentage=0,
                    thermal_warning=False, is_charging=False, is_connected=False,
                    timestamp_iso="2026-01-01T00:00:00"
                )
                
        provider = MockAIProvider(mock_actions=[
            ActionRequest("1", "inspect_directory", {"path": "."}, "Inspect", False)
        ], is_complete=False)
        controller = LuckyController(provider, self.planner, health_provider=DisconnectHealthProvider())
        
        task_id = TaskEngine.create_task("Test Disconnect Safe", "")
        # Should transition to PENDING due to disconnect without side effects
        controller.run_task(task_id, device_id="test_dev_01")
        
        status = TaskEngine.get_task(task_id)["status"]
        self.assertEqual(status, TaskStatus.PENDING)

    def test_migration_uncertain_action_review_required(self):
        class DisconnectHealthProvider:
            def __init__(self):
                self.calls = 0
            def get_health(self, device_id):
                self.calls += 1
                from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
                # First call returns HEALTHY (so plan executes), second returns UNAVAILABLE
                state = DeviceHealthState.HEALTHY if self.calls == 1 else DeviceHealthState.UNAVAILABLE
                return DeviceHealthSnapshot(
                    device_id=device_id, state=state,
                    cpu_utilization=0, memory_available_gb=0, battery_percentage=0,
                    thermal_warning=False, is_charging=False, is_connected=(state == DeviceHealthState.HEALTHY),
                    timestamp_iso="2026-01-01T00:00:00"
                )
                
        class SideEffectAIProvider(MockAIProvider):
            def generate_plan(self, context: dict):
                # Fake side-effect execution happening before disconnect
                context.setdefault("execution_history", []).append({
                    "requires_confirmation": False,
                    "tool_name": "external_upload",
                    "status": "success"
                })
                return super().generate_plan(context)
                
        provider = SideEffectAIProvider()
        controller = LuckyController(provider, self.planner, health_provider=DisconnectHealthProvider())
        
        task_id = TaskEngine.create_task("Test Disconnect Uncertain", "")
        # The disconnect happens on step 2, but step 1 had an external_upload
        controller.run_task(task_id, device_id="test_dev_01")
        
        status = TaskEngine.get_task(task_id)["status"]
        self.assertEqual(status, TaskStatus.REVIEW_REQUIRED)
