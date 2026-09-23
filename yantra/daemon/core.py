import threading
import time
from enum import Enum
from typing import Optional
from yantra.daemon.events import EventBus, Event, EventType
from yantra.daemon.queue import MemoryTaskQueue
from yantra.engine.task import TaskEngine, TaskStatus
from yantra.agents.lucky.controller import LuckyController
import yantra.engine.db
from yantra.daemon.ipc import DaemonEndpoint, DaemonProtocol

class DaemonState(Enum):
    STARTING = "STARTING"
    IDLE = "IDLE"
    PROCESSING = "PROCESSING"
    WAITING_FOR_CONFIRMATION = "WAITING_FOR_CONFIRMATION"
    PAUSED = "PAUSED"
    STOPPING = "STOPPING"
    STOPPED = "STOPPED"
    ERROR = "ERROR"

class YantraDaemon:
    def __init__(self, lucky_controller: LuckyController, event_bus: Optional[EventBus] = None, ipc_secret: bytes = b"default_secret"):
        self.state = DaemonState.STOPPED
        self.queue = MemoryTaskQueue()
        self.event_bus = event_bus or EventBus()
        self.lucky_controller = lucky_controller
        self.endpoint = DaemonEndpoint(secret=ipc_secret)
        
        self._stop_event = threading.Event()
        self._pause_event = threading.Event()
        self._pause_event.set() # Set means NOT paused
        
        self.current_task_id = None
        self._thread = None
        
        # Phase 8: Scheduling
        from yantra.autonomy.scheduler import TaskScheduler
        self.scheduler = TaskScheduler(self.queue)
        
    def set_state(self, new_state: DaemonState):
        self.state = new_state
        self.event_bus.publish(Event(EventType.DAEMON_STATE_CHANGE, {"state": new_state.name}))
        
    def start(self):
        """Starts the daemon lifecycle."""
        if self.state not in [DaemonState.STOPPED, DaemonState.ERROR]:
            return
            
        self.set_state(DaemonState.STARTING)
        self._stop_event.clear()
        self._pause_event.set()
        
        # Recover tasks
        self.queue.load_pending_tasks()
        
        self.endpoint.start(self._handle_ipc_request)
        
        self._thread = threading.Thread(target=self._run_loop, daemon=True)
        self._thread.start()
        
        # Start Scheduler
        self.scheduler.start()
        
    def stop(self):
        """Gracefully stops the daemon."""
        self.set_state(DaemonState.STOPPING)
        self._stop_event.set()
        self.endpoint.stop()
        self.scheduler.stop()
        if self._thread:
            # Wake up queue if it's blocking
            self.queue.enqueue_task(-1, priority=999)
            self._thread.join(timeout=5.0)
        self.set_state(DaemonState.STOPPED)
        
    def pause(self):
        """Pauses task execution."""
        self.set_state(DaemonState.PAUSED)
        self._pause_event.clear()
        
    def resume(self):
        """Resumes task execution."""
        self._pause_event.set()
        self.set_state(DaemonState.IDLE)
        
    def cancel_task(self, task_id: int):
        self.queue.cancel_task(task_id)
        if self.current_task_id == task_id:
            # Tell Lucky to cancel
            self.lucky_controller.cancel()
            
    def _handle_ipc_request(self, payload: dict) -> dict:
        req_type = payload.get("type")
        data = payload.get("data", {})
        
        if req_type == DaemonProtocol.SUBMIT_TASK:
            task_id = data.get("task_id")
            priority = data.get("priority", 1)
            if not task_id:
                return {"type": DaemonProtocol.ERROR, "payload": {"error": "Missing task_id"}}
            enqueued = self.queue.enqueue_task(task_id, priority)
            return {"type": DaemonProtocol.RESPONSE, "payload": {"enqueued": enqueued}}
            
        elif req_type == DaemonProtocol.CANCEL_TASK:
            task_id = data.get("task_id")
            if not task_id:
                return {"type": DaemonProtocol.ERROR, "payload": {"error": "Missing task_id"}}
            self.cancel_task(task_id)
            return {"type": DaemonProtocol.RESPONSE, "payload": {"cancelled": True}}
            
        elif req_type == DaemonProtocol.STATUS:
            return {"type": DaemonProtocol.RESPONSE, "payload": {
                "state": self.state.name,
                "current_task": self.current_task_id,
                "queue_size": self.queue.queue.qsize()
            }}
            
        elif req_type == DaemonProtocol.GLOBAL_STOP:
            # Prevent new dispatch by pausing scheduler
            self.scheduler.stop()
            
            # Signal active tasks to cancel safely
            if self.current_task_id:
                self.cancel_task(self.current_task_id)
                
            from yantra.core.audit import AuditLogger
            from yantra.core.identity import AgentContext, AgentIdentity
            mock_ctx = AgentContext(AgentIdentity.LUCKY)
            AuditLogger.log_action(mock_ctx, "GLOBAL_STOP", "all", "COMPLETED", "Global STOP signal received, stopping scheduler and cancelling active tasks")
            
            # Allow run loop to terminate normally after task yields
            self._stop_event.set()
            
            # We don't join the thread here to prevent IPC blocking
            return {"type": DaemonProtocol.RESPONSE, "payload": {"stopped": True}}
            
        return {"type": DaemonProtocol.ERROR, "payload": {"error": f"Unknown request type {req_type}"}}
        
    def _run_loop(self):
        self.set_state(DaemonState.IDLE)
        
        while not self._stop_event.is_set():
            # Block until resumed if paused
            self._pause_event.wait()
            
            self.set_state(DaemonState.IDLE)
            
            # Block efficiently until a task arrives
            task_id = self.queue.get_task(block=True, timeout=1.0)
            
            if self._stop_event.is_set():
                if task_id and task_id != -1:
                    # requeue if we stopped while popping
                    self.queue.enqueue_task(task_id, priority=0)
                break
                
            if task_id is None or task_id == -1:
                continue
                
            self.current_task_id = task_id
            self.set_state(DaemonState.PROCESSING)
            
            try:
                # Execution
                self.event_bus.publish(Event(EventType.TASK_STARTED, {"task_id": task_id}))
                
                # Check DB status just in case it was cancelled while in queue
                db_task = TaskEngine.get_task(task_id)
                if db_task and db_task['status'] in [TaskStatus.STOPPED, TaskStatus.COMPLETED, TaskStatus.FAILED]:
                    self.event_bus.publish(Event(EventType.TASK_CANCELLED, {"task_id": task_id}))
                    continue
                
                TaskEngine.update_task_status(task_id, TaskStatus.IN_PROGRESS)
                
                # Retrieve device_id if this is an autonomous run
                conn = yantra.engine.db.get_connection()
                cursor = conn.cursor()
                cursor.execute("SELECT device_id FROM autonomous_runs WHERE run_id = ?", (str(task_id),))
                row = cursor.fetchone()
                device_id = row['device_id'] if row else None
                conn.close()
                
                self.lucky_controller.run_task(task_id, device_id=device_id)
                
                self.event_bus.publish(Event(EventType.TASK_COMPLETED, {"task_id": task_id}))
                
            except Exception as e:
                self.event_bus.publish(Event(EventType.TASK_FAILED, {"task_id": task_id, "error": str(e)}))
                # Update task engine
                TaskEngine.update_task_status(task_id, TaskStatus.FAILED)
            finally:
                self.current_task_id = None
                self.lucky_controller.reset()
                self.queue.task_done()
