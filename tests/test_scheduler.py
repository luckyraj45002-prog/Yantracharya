import unittest
from datetime import datetime, timedelta
from yantra.autonomy.scheduler import TaskScheduler
from yantra.daemon.queue import MemoryTaskQueue
from yantra.engine.db import init_db, get_connection

class TestScheduler(unittest.TestCase):
    def setUp(self):
        init_db()
        conn = get_connection()
        conn.execute("DELETE FROM schedules")
        conn.execute("DELETE FROM autonomous_runs")
        conn.commit()
        conn.close()
        self.queue = MemoryTaskQueue()
        self.scheduler = TaskScheduler(self.queue)
        
    def test_calculate_next_run(self):
        now = datetime.now()
        
        # ONE_SHOT
        self.assertIsNone(self.scheduler._calculate_next_run("ONE_SHOT", "", now))
        
        # INTERVAL
        next_int = self.scheduler._calculate_next_run("INTERVAL", "60", now)
        self.assertEqual(next_int, now + timedelta(minutes=60))
        
        # DAILY (future today)
        future_time = now + timedelta(hours=1)
        h_str = f"{future_time.hour:02d}:{future_time.minute:02d}"
        next_daily = self.scheduler._calculate_next_run("DAILY", h_str, now)
        self.assertEqual(next_daily.hour, future_time.hour)
        self.assertEqual(next_daily.day, now.day)
        
        # DAILY (past today -> pushes to tomorrow)
        past_time = now - timedelta(hours=1)
        if past_time.day == now.day: # ensure we didn't cross midnight backward in test
            h_str2 = f"{past_time.hour:02d}:{past_time.minute:02d}"
            next_daily2 = self.scheduler._calculate_next_run("DAILY", h_str2, now)
            self.assertEqual(next_daily2.day, (now + timedelta(days=1)).day)
        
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
