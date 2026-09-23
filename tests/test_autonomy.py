import unittest
import time
from yantra.autonomy.model import AutonomousTaskPolicy, AutonomyLevel, NetworkPolicy, TaskLimits
from yantra.autonomy.policy import AutonomyValidator, AutonomyViolationError
from yantra.autonomy.governor import ResourceGovernor, ResourceExceededError

class TestAutonomyPolicy(unittest.TestCase):
    def setUp(self):
        self.limits = TaskLimits(max_runtime_sec=2, max_steps=2, max_tool_calls=2, max_retries=1)
        self.policy = AutonomousTaskPolicy(
            level=AutonomyLevel.SCHEDULED_SAFE,
            network=NetworkPolicy.LOCAL_ONLY,
            allowed_workspace="/safe/path",
            allowed_tools=["safe_tool"],
            allowed_capabilities=["safe_cap"],
            limits=self.limits
        )
        
    def test_validator_tools(self):
        AutonomyValidator.validate_tool_call("safe_tool", self.policy)
        with self.assertRaises(AutonomyViolationError):
            AutonomyValidator.validate_tool_call("danger_tool", self.policy)
            
    def test_validator_workspace(self):
        AutonomyValidator.validate_workspace("/safe/path/sub", self.policy)
        with self.assertRaises(AutonomyViolationError):
            AutonomyValidator.validate_workspace("/danger/path", self.policy)
            
    def test_governor_limits(self):
        gov = ResourceGovernor(self.policy)
        
        gov.record_step()
        gov.record_step()
        with self.assertRaises(ResourceExceededError):
            gov.record_step() # 3rd step exceeds limit of 2
            
        gov2 = ResourceGovernor(self.policy)
        gov2.record_retry()
        with self.assertRaises(ResourceExceededError):
            gov2.record_retry()
            
    def test_governor_runtime(self):
        gov = ResourceGovernor(self.policy)
        time.sleep(2.1)
        with self.assertRaises(ResourceExceededError):
            gov.check_limits()

if __name__ == '__main__':
    unittest.main()
