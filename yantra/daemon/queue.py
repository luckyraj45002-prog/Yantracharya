import queue
from typing import Optional
from yantra.engine.task import TaskEngine, TaskStatus

class TaskItem:
    def __init__(self, task_id: int, priority: int = 1):
        self.task_id = task_id
        self.priority = priority
        
    def __lt__(self, other):
        # Lower priority number = higher priority
        return self.priority < other.priority

class MemoryTaskQueue:
    """
    Lightweight queue. Uses standard library PriorityQueue for blocking waits.
    The source of truth is still the SQLite database. 
    This queue acts as an efficient scheduling buffer.
    """
    def __init__(self, maxsize: int = 100):
        self.queue = queue.PriorityQueue(maxsize=maxsize)
        self.cancelled_tasks = set()
        
    def enqueue_task(self, task_id: int, priority: int = 1) -> bool:
        """Adds a task to the queue."""
        try:
            # We don't change DB state here; usually it's already PENDING in DB.
            self.queue.put_nowait(TaskItem(task_id, priority))
            return True
        except queue.Full:
            return False
            
    def get_task(self, block: bool = True, timeout: Optional[float] = None) -> Optional[int]:
        """Gets next task. Blocks efficiently if empty."""
        while True:
            try:
                item = self.queue.get(block=block, timeout=timeout)
                if isinstance(item.task_id, dict):
                    task_identifier = item.task_id.get("run_id") or item.task_id.get("task_id")
                else:
                    task_identifier = item.task_id
                    
                if task_identifier in self.cancelled_tasks:
                    self.cancelled_tasks.remove(item.task_id)
                    self.queue.task_done()
                    continue
                return item.task_id
            except queue.Empty:
                return None
                
    def task_done(self):
        """Must be called after processing a task."""
        self.queue.task_done()
        
    def cancel_task(self, task_id: int):
        """Marks a task as cancelled so it's skipped when popped."""
        self.cancelled_tasks.add(task_id)
        # Update persistent state
        TaskEngine.update_task_status(task_id, TaskStatus.STOPPED)
        
    def load_pending_tasks(self):
        """Recover persistent tasks on startup to avoid dropping them."""
        # Note: TaskEngine.list_tasks currently doesn't filter by status,
        # but we can fetch recent ones and enqueue PENDING ones.
        tasks = TaskEngine.list_tasks(limit=50)
        for t in reversed(tasks):
            if t['status'] == TaskStatus.PENDING:
                self.enqueue_task(t['id'])
