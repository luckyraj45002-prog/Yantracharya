import unittest
import tempfile
from pathlib import Path
from yantra.engine import db
from yantra.engine.memory import MemoryLayer

class TestMemoryLayer(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.temp_db = Path(self.temp_dir.name) / "test_memory.db"
        self.orig_db_path = db.DB_PATH
        db.DB_PATH = self.temp_db
        db.init_db()

    def tearDown(self):
        db.DB_PATH = self.orig_db_path
        self.temp_dir.cleanup()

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

