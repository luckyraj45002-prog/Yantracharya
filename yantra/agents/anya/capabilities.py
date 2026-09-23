from abc import ABC, abstractmethod
from typing import Dict, Any, Optional
from yantra.core.android_permissions import MockAndroidPermissionProvider, AndroidPermission, AndroidPermissionState

class CapabilityAdapter(ABC):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider, required_permission: Optional[str] = None):
        self.device_id = device_id
        self.perm_provider = perm_provider
        self.required_permission = required_permission

    def _check_android_permission(self):
        if not self.required_permission:
            return
        state = self.perm_provider.get_state(self.device_id, self.required_permission)
        if state != AndroidPermissionState.GRANTED:
            raise PermissionError(f"Missing Android permission {self.required_permission}. State is {state.value}")

    def execute(self, payload: dict) -> dict:
        self._check_android_permission()
        return self._do_execute(payload)
        
    @abstractmethod
    def _do_execute(self, payload: dict) -> dict:
        pass

class CallingAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, AndroidPermission.CALL_PHONE)
        
    def _do_execute(self, payload: dict) -> dict:
        number = payload.get("number")
        if not number or not str(number).isdigit():
            raise ValueError("Invalid phone number provided for calling.")
        return {"status": "success", "action": "CALL_INITIATED", "number": number}

class MessagingAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, AndroidPermission.SEND_SMS)

    def _do_execute(self, payload: dict) -> dict:
        recipient = payload.get("recipient")
        body = payload.get("body")
        if not recipient or not body:
            raise ValueError("Missing recipient or body for messaging.")
        return {"status": "success", "action": "MESSAGE_SENT", "recipient": recipient, "preview": body[:10]}

class NotificationAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, AndroidPermission.BIND_NOTIFICATION_LISTENER_SERVICE)

    def _do_execute(self, payload: dict) -> dict:
        request_type = payload.get("type", "safe")
        if request_type == "sensitive":
            raise ValueError("Unauthorized request for sensitive notifications.")
        return {"status": "success", "notifications": [{"id": 1, "text": "Safe status notification"}]}

class AppHandoffAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, None)

    def _do_execute(self, payload: dict) -> dict:
        app = payload.get("app")
        if not app:
            raise ValueError("Missing target application for handoff.")
        if app == "restricted_app":
            raise ValueError("Unauthorized application handoff.")
        return {"status": "success", "action": "APP_LAUNCHED", "app": app}

class TaskSyncAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, None)

    def _do_execute(self, payload: dict) -> dict:
        task_action = payload.get("task_action")
        if not task_action:
            raise ValueError("Missing task_action.")
        return {"status": "success", "sync": task_action, "synced": True}

class PhoneStatusAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, AndroidPermission.READ_EXTERNAL_STORAGE)

    def _do_execute(self, payload: dict) -> dict:
        return {"status": "success", "phone_status": "mocked"}

class RemindersAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, None)

    def _do_execute(self, payload: dict) -> dict:
        return {"status": "success", "action": "REMINDER_PROCESSED"}

class NotesAdapter(CapabilityAdapter):
    def __init__(self, device_id: str, perm_provider: MockAndroidPermissionProvider):
        super().__init__(device_id, perm_provider, None)

    def _do_execute(self, payload: dict) -> dict:
        return {"status": "success", "action": "NOTE_PROCESSED"}
