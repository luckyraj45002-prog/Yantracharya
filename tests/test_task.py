import unittest
import os
from yantra.engine import db, task
from yantra.config import DB_PATH

class TestTaskEngine(unittest.TestCase):
    def setUp(self):
        # Init db
        db.init_db()
        
    def test_task_lifecycle(self):
        # Create
        task_id = task.TaskEngine.create_task("Test Task", "Desc")
        self.assertIsNotNone(task_id)
        
        # Get
        t = task.TaskEngine.get_task(task_id)
        self.assertEqual(t['title'], "Test Task")
        self.assertEqual(t['status'], task.TaskStatus.PENDING)
        
        # Update
        task.TaskEngine.update_task_status(task_id, task.TaskStatus.COMPLETED)
        t_updated = task.TaskEngine.get_task(task_id)
        self.assertEqual(t_updated['status'], task.TaskStatus.COMPLETED)
        
        # List
        tasks = task.TaskEngine.list_tasks()
        self.assertTrue(len(tasks) > 0)
