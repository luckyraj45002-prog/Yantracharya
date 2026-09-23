from datetime import datetime, time
from typing import List
from yantra.autonomy.model import AutonomousTaskPolicy, AutonomyLevel, TaskLimits

class NightModeController:
    """
    Overrides default autonomy policies during specific hours.
    It can ONLY restrict capabilities, never grant them.
    """
    def __init__(self, start_time: time, end_time: time, allowed_workspaces: List[str]):
        self.start_time = start_time
        self.end_time = end_time
        self.allowed_workspaces = allowed_workspaces
        
    def is_active(self, current_time: datetime = None) -> bool:
        if current_time is None:
            current_time = datetime.now()
        
        current = current_time.time()
        if self.start_time <= self.end_time:
            return self.start_time <= current <= self.end_time
        else: # Crosses midnight
            return current >= self.start_time or current <= self.end_time

    def apply_restrictions(self, base_policy: AutonomousTaskPolicy) -> AutonomousTaskPolicy:
        if not self.is_active():
            return base_policy
            
        # Restrict workspace
        if base_policy.allowed_workspace not in self.allowed_workspaces:
            # If the task's workspace isn't in night mode's allowed list, deny entirely.
            # We enforce this by capping autonomy at MANUAL (0).
            restricted_level = AutonomyLevel.MANUAL
        else:
            # Night mode cannot exceed SCHEDULED_SAFE (1) or its current level, whichever is lower.
            restricted_level = min(base_policy.level, AutonomyLevel.SCHEDULED_SAFE, key=lambda l: l.value)
            
        # Hard limits on resources for night mode
        restricted_limits = TaskLimits(
            max_runtime_sec=min(base_policy.limits.max_runtime_sec, 30),
            max_steps=min(base_policy.limits.max_steps, 3),
            max_tool_calls=min(base_policy.limits.max_tool_calls, 5),
            max_retries=min(base_policy.limits.max_retries, 1),
            concurrency_limit=1
        )
            
        return AutonomousTaskPolicy(
            level=restricted_level,
            network=base_policy.network, # Maintain or restrict further
            allowed_workspace=base_policy.allowed_workspace,
            allowed_tools=base_policy.allowed_tools,
            allowed_capabilities=base_policy.allowed_capabilities,
            limits=restricted_limits
        )
