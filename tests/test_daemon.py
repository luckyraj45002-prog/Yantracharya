import unittest
import threading
import time
from yantra.daemon.core import YantraDaemon, DaemonState
from yantra.daemon.queue import MemoryTaskQueue
from yantra.engine.task import TaskEngine, TaskStatus
from yantra.engine.db import init_db, get_connection
from yantra.agents.lucky.controller import LuckyController
from yantra.engine.ai_provider import MockAIProvider
from yantra.engine.planner import Planner
from yantra.tools.registry import ToolRegistry
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import CLIConfirmationProvider

class DummyController:
    def __init__(self):
        self.state = None
        self.run_called = False
        
    def run_task(self, task_id):
        self.run_called = True
        
    def reset(self):
        self.run_called = False
        
    def cancel(self):
        pass

class TestDaemonQueue(unittest.TestCase):
    def setUp(self):
        init_db()
        conn = get_connection()
        conn.execute("DELETE FROM tasks")
        conn.commit()
        conn.close()
        self.queue = MemoryTaskQueue(maxsize=10)
        
    def test_enqueue_dequeue(self):
        self.queue.enqueue_task(1)
        self.assertEqual(self.queue.get_task(block=False), 1)
        
    def test_cancellation(self):
        t1 = TaskEngine.create_task("T1")
        self.queue.enqueue_task(t1)
        self.queue.cancel_task(t1)
        # Should skip t1 when popping
        self.assertIsNone(self.queue.get_task(block=False))
        
    def test_priority(self):
        self.queue.enqueue_task(1, priority=10)
        self.queue.enqueue_task(2, priority=1)
        # priority 1 comes before 10
        self.assertEqual(self.queue.get_task(block=False), 2)
        self.assertEqual(self.queue.get_task(block=False), 1)

class TestDaemonLifecycle(unittest.TestCase):
    def setUp(self):
        init_db()
        conn = get_connection()
        conn.execute("DELETE FROM tasks")
        conn.commit()
        conn.close()
        self.controller = DummyController()
        self.daemon = YantraDaemon(self.controller, ipc_secret=b"test_secret")
        
    def tearDown(self):
        self.daemon.stop()
        
    def test_lifecycle(self):
        self.assertEqual(self.daemon.state, DaemonState.STOPPED)
        self.daemon.start()
        time.sleep(0.1)
        self.assertEqual(self.daemon.state, DaemonState.IDLE)
        
        self.daemon.pause()
        self.assertEqual(self.daemon.state, DaemonState.PAUSED)
        
        self.daemon.resume()
        self.assertEqual(self.daemon.state, DaemonState.IDLE)
        
        self.daemon.stop()
        self.assertEqual(self.daemon.state, DaemonState.STOPPED)

if __name__ == '__main__':
    unittest.main()
