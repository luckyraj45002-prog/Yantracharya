import unittest
from yantra.engine.ai_provider import MockAIProvider, TaskPlan

class TestAIProvider(unittest.TestCase):
    def test_mock_provider_success(self):
        provider = MockAIProvider()
        plan = provider.generate_plan({})
        self.assertIsInstance(plan, TaskPlan)
        self.assertGreater(len(plan.actions), 0)
        
    def test_mock_provider_failure(self):
        provider = MockAIProvider(fail_generation=True)
        with self.assertRaises(RuntimeError):
            provider.generate_plan({"task_id": 1})
