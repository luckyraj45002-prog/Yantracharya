from enum import Enum
from yantra.core.confirmation import ConfirmationProvider, CLIConfirmationProvider

class PermissionLevel(Enum):
    READ_ONLY = 1
    SAFE_WRITE = 2
    CONTROLLED_EXECUTION = 3
    EXTERNAL_ACCESS = 4
    SENSITIVE_ACTION = 5
    DESTRUCTIVE_ACTION = 6

class PermissionEngine:
    def __init__(self, confirmation_provider: ConfirmationProvider = None):
        self.confirmation_provider = confirmation_provider or CLIConfirmationProvider()
        
    def check_permission(self, level: PermissionLevel, action_description: str) -> bool:
        """
        Check if an action is allowed. Levels SENSITIVE_ACTION and above, 
        and EXTERNAL_ACCESS require explicit confirmation.
        """
        if level in [PermissionLevel.EXTERNAL_ACCESS, PermissionLevel.SENSITIVE_ACTION, PermissionLevel.DESTRUCTIVE_ACTION]:
            return self.confirmation_provider.request_confirmation(
                f"Requires {level.name} for: {action_description}"
            )
        return True
