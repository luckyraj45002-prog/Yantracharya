import unittest
import threading
import time
from yantra.voice.providers import MockSTTProvider, MockTTSProvider
from yantra.voice.core import VoiceController
from yantra.daemon.ipc import DaemonEndpoint, DaemonProtocol
from yantra.engine.db import init_db
from yantra.engine.task import TaskEngine

class TestVoiceController(unittest.TestCase):
    def setUp(self):
        init_db()
        self.stt = MockSTTProvider("Create a new task")
        self.tts = MockTTSProvider()
        
        # Start a dummy daemon endpoint to catch the task
        self.received_task = None
        def mock_callback(payload):
            self.received_task = payload.get("data", {}).get("task_id")
            return {"type": DaemonProtocol.RESPONSE, "payload": {"enqueued": True}}
            
        self.endpoint = DaemonEndpoint(secret=b"yantra_ipc_secret")
        self.endpoint.start(mock_callback)
        time.sleep(0.1) # Let server bind
        
        self.voice = VoiceController(self.stt, self.tts)
        
    def tearDown(self):
        self.endpoint.stop()
        
    def test_voice_inactive(self):
        # Should not process if inactive
        res = self.voice.handle_voice_input(b"dummy")
        self.assertFalse(res)
        self.assertIsNone(self.received_task)
        
    def test_voice_to_task(self):
        self.voice.activate()
        res = self.voice.handle_voice_input(b"dummy_audio")
        self.assertTrue(res)
        
        # Verify TTS triggered
        self.assertEqual(self.tts.last_spoken, "Got it. I'm working on it.")
        
        # Verify task was created in DB and sent to Daemon
        self.assertIsNotNone(self.received_task)
        db_task = TaskEngine.get_task(self.received_task)
        self.assertEqual(db_task['description'], "Create a new task")

if __name__ == '__main__':
    unittest.main()
