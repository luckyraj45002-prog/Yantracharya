import unittest
import tempfile
from pathlib import Path
from datetime import datetime, timedelta
from yantra.autonomy.scheduler import TaskScheduler
from yantra.daemon.queue import MemoryTaskQueue
from yantra.engine import db
from yantra.engine.db import init_db, get_connection

class TestScheduler(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.temp_db = Path(self.temp_dir.name) / "test_scheduler.db"
        self.orig_db_path = db.DB_PATH
        db.DB_PATH = self.temp_db
        init_db()
        self.queue = MemoryTaskQueue()
        self.scheduler = TaskScheduler(self.queue)

    def tearDown(self):
        self.scheduler.stop()
        db.DB_PATH = self.orig_db_path
        self.temp_dir.cleanup()
        
    def test_calculate_next_run(self):
        # Fixed reference clock: midday (2026-06-15 12:00:00)
        now = datetime(2026, 6, 15, 12, 0, 0)
        
        # ONE_SHOT
        self.assertIsNone(self.scheduler._calculate_next_run("ONE_SHOT", "", now))
        
        # INTERVAL
        next_int = self.scheduler._calculate_next_run("INTERVAL", "60", now)
        self.assertEqual(next_int, now + timedelta(minutes=60))
        
        # DAILY (future today: scheduled for 13:00 when now is 12:00)
        next_daily = self.scheduler._calculate_next_run("DAILY", "13:00", now)
        self.assertEqual(next_daily.hour, 13)
        self.assertEqual(next_daily.minute, 0)
        self.assertEqual(next_daily.day, now.day)
        
        # DAILY (past today: scheduled for 11:00 when now is 12:00 -> pushes to tomorrow)
        next_daily2 = self.scheduler._calculate_next_run("DAILY", "11:00", now)
        self.assertEqual(next_daily2.hour, 11)
        self.assertEqual(next_daily2.minute, 0)
        self.assertEqual(next_daily2.day, (now + timedelta(days=1)).day)

        # DAILY (midnight rollover boundary: at 23:30, schedule for 00:30 pushes to tomorrow)
        late_night = datetime(2026, 6, 15, 23, 30, 0)
        next_daily3 = self.scheduler._calculate_next_run("DAILY", "00:30", late_night)
        self.assertEqual(next_daily3.hour, 0)
        self.assertEqual(next_daily3.minute, 30)
        self.assertEqual(next_daily3.day, (late_night + timedelta(days=1)).day)

        
    def test_process_due_schedules(self):
        conn = get_connection()
        now = datetime.now()
        past = now - timedelta(minutes=5)
        
        conn.execute('''
            INSERT INTO schedules (name, schedule_type, schedule_expression, autonomy_level, network_policy, next_run)
            VALUES (?, ?, ?, ?, ?, ?)
        ''', ("Test1", "ONE_SHOT", "", 1, "OFFLINE", past.strftime("%Y-%m-%d %H:%M:%S")))
        conn.commit()
        conn.close()
        
        # Manually enable loop flag just for the processor method test
        self.scheduler._running = True
        self.scheduler._process_due_schedules()
        
        # Should have queued 1 task
        task = self.queue.get_task(block=False)
        self.assertIsNotNone(task)
        self.assertEqual(task['type'], "AUTONOMOUS_RUN")
        
        # Check DB to ensure it was marked CLAIMED
        conn = get_connection()
        runs = conn.execute("SELECT * FROM autonomous_runs").fetchall()
        self.assertEqual(len(runs), 1)
        self.assertEqual(runs[0]['status'], "CLAIMED")
        
        # Verify next_run was updated (None for one-shot)
        sched = conn.execute("SELECT * FROM schedules").fetchone()
        self.assertIsNone(sched['next_run'])
        conn.close()

if __name__ == '__main__':
    unittest.main()
