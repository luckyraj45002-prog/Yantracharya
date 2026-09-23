from enum import Enum
import threading
import time

class EventType(Enum):
    TASK_CREATED = "TASK_CREATED"
    TASK_STARTED = "TASK_STARTED"
    TASK_COMPLETED = "TASK_COMPLETED"
    TASK_FAILED = "TASK_FAILED"
    TASK_CANCELLED = "TASK_CANCELLED"
    CONFIRMATION_REQUIRED = "CONFIRMATION_REQUIRED"
    VOICE_ACTIVATED = "VOICE_ACTIVATED"
    VOICE_STOPPED = "VOICE_STOPPED"
    ANYA_CONNECTED = "ANYA_CONNECTED"
    ANYA_DISCONNECTED = "ANYA_DISCONNECTED"
    DAEMON_ERROR = "DAEMON_ERROR"
    DAEMON_STATE_CHANGE = "DAEMON_STATE_CHANGE"

class Event:
    def __init__(self, event_type: EventType, payload: dict = None):
        self.event_type = event_type
        self.payload = payload or {}
        self.timestamp = time.time()

class EventBus:
    def __init__(self):
        self.subscribers = {}
        self.lock = threading.Lock()
        
    def subscribe(self, event_type: EventType, callback):
        with self.lock:
            if event_type not in self.subscribers:
                self.subscribers[event_type] = []
            self.subscribers[event_type].append(callback)
            
    def publish(self, event: Event):
        with self.lock:
            subs = self.subscribers.get(event.event_type, [])
        for callback in subs:
            try:
                callback(event)
            except Exception as e:
                # Event dispatch should not crash the daemon
                print(f"[EventBus] Error dispatching {event.event_type.name}: {e}")
