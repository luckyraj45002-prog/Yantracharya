import unittest
import time
from yantra.daemon.ipc import DaemonEndpoint, DaemonClient, DaemonProtocol
from yantra.comm.transport import TransportError

class TestDaemonIPC(unittest.TestCase):
    def setUp(self):
        self.received = []
        def mock_callback(payload):
            self.received.append(payload)
            return {"type": DaemonProtocol.RESPONSE, "payload": {"success": True}}
            
        self.endpoint = DaemonEndpoint(secret=b"correct_secret")
        self.endpoint.start(mock_callback)
        time.sleep(0.1) # Let server bind
        
    def tearDown(self):
        self.endpoint.stop()
        
    def test_valid_request(self):
        client = DaemonClient(secret=b"correct_secret")
        client.connect()
        resp = client.send_request(DaemonProtocol.SUBMIT_TASK, {"task_id": 123})
        self.assertEqual(resp["type"], DaemonProtocol.RESPONSE)
        self.assertTrue(resp["payload"]["success"])
        self.assertEqual(self.received[0]["data"]["task_id"], 123)
        client.disconnect()
        
    def test_invalid_secret(self):
        client = DaemonClient(secret=b"wrong_secret")
        client.connect()
        resp = client.send_request(DaemonProtocol.SUBMIT_TASK, {"task_id": 123})
        self.assertEqual(resp["type"], DaemonProtocol.ERROR)
        self.assertEqual(resp["payload"]["error"], "Authentication failed")
        self.assertEqual(len(self.received), 0)
        client.disconnect()
        
    def test_daemon_unavailable(self):
        client = DaemonClient(port=9997) # Wrong port
        with self.assertRaises(TransportError):
            client.connect()

if __name__ == '__main__':
    unittest.main()
