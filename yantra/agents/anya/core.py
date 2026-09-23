from dataclasses import dataclass
from typing import List
from yantra.core.android_permissions import CapabilityCategory

@dataclass
class CapabilityDeclaration:
    capability_id: str
    description: str
    required_android_permission: str
    requires_confirmation: bool
    
class AnyaIdentity:
    NAME = "ANYA"
    
    @staticmethod
    def get_supported_capabilities() -> List[CapabilityDeclaration]:
        return [
            CapabilityDeclaration(CapabilityCategory.PHONE_STATUS, "Device and connection status", None, False),
            CapabilityDeclaration(CapabilityCategory.CALLING, "Place a phone call", "android.permission.CALL_PHONE", True),
            CapabilityDeclaration(CapabilityCategory.MESSAGING, "Send a text message", "android.permission.SEND_SMS", True),
            CapabilityDeclaration(CapabilityCategory.NOTIFICATIONS, "Request allowed notifications", "android.permission.POST_NOTIFICATIONS", False),
            CapabilityDeclaration(CapabilityCategory.APP_HANDOFF, "Handoff task to Android application", None, True),
            CapabilityDeclaration(CapabilityCategory.TASK_SYNC, "Synchronize task status", None, False)
        ]
