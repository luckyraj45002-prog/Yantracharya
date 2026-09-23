import time
from yantra.autonomy.model import AutonomousTaskPolicy

class ResourceExceededError(Exception):
    pass

class ResourceGovernor:
    """
    Tracks and enforces maximum runtime, steps, tool calls, and retries for a task.
    Prevents infinite AI loops and over-consumption of local resources.
    """
    def __init__(self, policy: AutonomousTaskPolicy):
        self.policy = policy
        self.start_time = time.time()
        self.steps_taken = 0
        self.tool_calls_made = 0
        self.retries_used = 0

    def check_limits(self):
        elapsed = time.time() - self.start_time
        if elapsed > self.policy.limits.max_runtime_sec:
            raise ResourceExceededError("Maximum runtime exceeded. Stopping task.")
            
        if self.steps_taken > self.policy.limits.max_steps:
            raise ResourceExceededError("Maximum steps exceeded. Stopping task.")
            
        if self.tool_calls_made > self.policy.limits.max_tool_calls:
            raise ResourceExceededError("Maximum tool calls exceeded. Stopping task.")

    def record_step(self):
        self.steps_taken += 1
        self.check_limits()

    def record_tool_call(self):
        self.tool_calls_made += 1
        self.check_limits()
        
    def record_retry(self):
        if self.retries_used >= self.policy.limits.max_retries:
            raise ResourceExceededError("Maximum retries exceeded. Stopping task.")
        self.retries_used += 1
