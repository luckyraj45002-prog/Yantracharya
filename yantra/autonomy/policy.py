from typing import List, Dict, Any
from yantra.autonomy.model import AutonomousTaskPolicy, AutonomyLevel

class AutonomyViolationError(Exception):
    pass

class AutonomyValidator:
    """
    Validates AI requests against the hard-bounded AutonomousTaskPolicy.
    If the AI attempts to expand scope, it triggers a hard stop.
    """
    
    @staticmethod
    def validate_tool_call(tool_name: str, policy: AutonomousTaskPolicy):
        if tool_name not in policy.allowed_tools:
            raise AutonomyViolationError(f"Tool {tool_name} is not permitted by the current policy.")
            
    @staticmethod
    def validate_capability_call(capability: str, policy: AutonomousTaskPolicy):
        if capability not in policy.allowed_capabilities:
            raise AutonomyViolationError(f"Capability {capability} is not permitted by the current policy.")
            
    @staticmethod
    def validate_workspace(target_workspace: str, policy: AutonomousTaskPolicy):
        if not target_workspace.startswith(policy.allowed_workspace):
            raise AutonomyViolationError("Attempted to access out-of-scope workspace.")

    @staticmethod
    def validate_escalation(requested_level: AutonomyLevel, policy: AutonomousTaskPolicy):
        if requested_level.value > policy.level.value:
            raise AutonomyViolationError("Attempted autonomy policy escalation. Stopped.")
