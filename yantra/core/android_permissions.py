from dataclasses import dataclass
from typing import List, Dict
from enum import Enum

class AndroidPermissionState(Enum):
    GRANTED = "GRANTED"
    DENIED = "DENIED"
    NOT_REQUESTED = "NOT_REQUESTED"
    RESTRICTED = "RESTRICTED"
    UNAVAILABLE = "UNAVAILABLE"

class AndroidPermission:
    CALL_PHONE = "android.permission.CALL_PHONE"
    SEND_SMS = "android.permission.SEND_SMS"
    READ_CONTACTS = "android.permission.READ_CONTACTS"
    POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
    BIND_NOTIFICATION_LISTENER_SERVICE = "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
    READ_EXTERNAL_STORAGE = "android.permission.READ_EXTERNAL_STORAGE"

class MockAndroidPermissionProvider:
    """
    Simulates querying real Android permission states.
    For Phase 10A, everything is mocked locally until real device integration.
    """
    def __init__(self):
        self.device_permissions: Dict[str, Dict[str, AndroidPermissionState]] = {}
        
    def grant(self, device_id: str, permission: str):
        if device_id not in self.device_permissions:
            self.device_permissions[device_id] = {}
        self.device_permissions[device_id][permission] = AndroidPermissionState.GRANTED
        
    def get_state(self, device_id: str, permission: str) -> AndroidPermissionState:
        if device_id not in self.device_permissions:
            return AndroidPermissionState.NOT_REQUESTED
        return self.device_permissions[device_id].get(permission, AndroidPermissionState.NOT_REQUESTED)

class CapabilityCategory:
    PHONE_STATUS = "PHONE_STATUS"
    NOTIFICATIONS = "NOTIFICATIONS"
    CONTACT_LOOKUP = "CONTACT_LOOKUP"
    CALLING = "CALLING"
    MESSAGING = "MESSAGING"
    REMINDERS = "REMINDERS"
    NOTES = "NOTES"
    APP_HANDOFF = "APP_HANDOFF"
    TASK_SYNC = "TASK_SYNC"
  # Phase 11 fix: missing AndroidDeviceState class restore
@dataclass
class AndroidDeviceState:
    device_id: str
    permissions: list

    def has_permission(self, permission: str) -> bool:
        return permission in self.permissions
