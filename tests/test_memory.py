import unittest
from yantra.engine import db
from yantra.engine.memory import MemoryLayer

class TestMemoryLayer(unittest.TestCase):
    def setUp(self):
        db.init_db()

    def test_record_and_recall_episode(self):
        MemoryLayer.record_episode(
            "Test Memory Task",
            {"actions": [{"tool_or_capability": "test"}], "summary": "Done"},
            "SUCCESS"
        )
        
        episodes = MemoryLayer.recall_episodes("Test Memory Task")
        self.assertEqual(len(episodes), 1)
        self.assertEqual(episodes[0]["task"], "Test Memory Task")
        self.assertEqual(episodes[0]["outcome"], "SUCCESS")
        self.assertEqual(episodes[0]["plan"]["summary"], "Done")
