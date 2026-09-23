import time
import uuid
import threading
from datetime import datetime, timedelta
from typing import List, Dict, Optional
from yantra.engine.db import get_connection

class TaskScheduler:
    """
    Standard-library based lightweight deterministic scheduler.
    Uses atomic claims to push workloads into the MemoryTaskQueue.
    """
    def __init__(self, queue):
        self.queue = queue
        self._running = False
        self._thread = None
        self._stop_event = threading.Event()

    def start(self):
        if not self._running:
            self._running = True
            self._stop_event.clear()
            self._thread = threading.Thread(target=self._run_loop, daemon=True)
            self._thread.start()

    def stop(self):
        self._running = False
        self._stop_event.set()
        if self._thread:
            self._thread.join(timeout=1.0)

    def _run_loop(self):
        while self._running:
            self._process_due_schedules()
            # Wait event-driven to avoid busy looping. Check roughly every 5 seconds.
            self._stop_event.wait(5.0)

    def _process_due_schedules(self):
        conn = get_connection()
        cursor = conn.cursor()
        
        # 1. Fetch enabled schedules that are due
        now = datetime.now()
        cursor.execute('''
            SELECT * FROM schedules 
            WHERE enabled = 1 AND next_run IS NOT NULL AND next_run <= ?
        ''', (now.strftime("%Y-%m-%d %H:%M:%S"),))
        
        due_schedules = cursor.fetchall()
        for schedule in due_schedules:
            if not self._running:
                break
                
            schedule_id = schedule['id']
            run_id = f"run_{schedule_id}_{uuid.uuid4().hex[:8]}"
            
            # Atomic Claim: create an autonomous_runs record
            try:
                cursor.execute('''
                    INSERT INTO autonomous_runs (run_id, schedule_id, status)
                    VALUES (?, ?, ?)
                ''', (run_id, schedule_id, 'CLAIMED'))
                
                # Update next_run so it isn't picked up again immediately
                new_next_run = self._calculate_next_run(
                    schedule['schedule_type'], 
                    schedule['schedule_expression'], 
                    now
                )
                
                cursor.execute('''
                    UPDATE schedules SET last_run = ?, next_run = ? WHERE id = ?
                ''', (now.strftime("%Y-%m-%d %H:%M:%S"), new_next_run.strftime("%Y-%m-%d %H:%M:%S") if new_next_run else None, schedule_id))
                
                conn.commit()
                
                # Dispatch to memory queue
                self.queue.enqueue_task({"run_id": run_id, "schedule_id": schedule_id, "type": "AUTONOMOUS_RUN"})
            
            except Exception as e:
                # E.g. DB constraint failure
                conn.rollback()
                print(f"[Scheduler] Failed to claim run for schedule {schedule_id}: {e}")

        conn.close()

    def _calculate_next_run(self, stype: str, expr: str, from_time: datetime) -> Optional[datetime]:
        """
        Deterministic time handling for ONE_SHOT, INTERVAL, DAILY.
        """
        if stype == "ONE_SHOT":
            return None # Never runs again
            
        elif stype == "INTERVAL":
            # expr expected in minutes e.g. "60"
            try:
                mins = int(expr)
                return from_time + timedelta(minutes=mins)
            except ValueError:
                return None
                
        elif stype == "DAILY":
            # expr expected as HH:MM e.g. "09:00"
            try:
                h, m = map(int, expr.split(":"))
                target = from_time.replace(hour=h, minute=m, second=0, microsecond=0)
                if target <= from_time:
                    target += timedelta(days=1)
                return target
            except ValueError:
                return None
                
        return None
