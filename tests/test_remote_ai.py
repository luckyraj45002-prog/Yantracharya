import unittest
import json
from http.server import BaseHTTPRequestHandler, HTTPServer
import threading
import time
import os
from yantra.engine.remote_ai import OpenAICompatibleProvider
from yantra.engine.ai_schema import TaskPlan

class MockAIHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        content_length = int(self.headers['Content-Length'])
        post_data = self.rfile.read(content_length)
        
        # We can inspect post_data here if needed
        req = json.loads(post_data.decode('utf-8'))
        
        if req["model"] == "timeout-model":
            time.sleep(2) # Simulate delay
            
        if req["model"] == "malformed-json-model":
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            self.wfile.write(b'{"choices": [{"message": {"content": "not json"}}]}')
            return
            
        if req["model"] == "bad-schema-model":
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            bad_schema = {"actions": "this should be a list"}
            self.wfile.write(json.dumps({"choices": [{"message": {"content": json.dumps(bad_schema)}}]}).encode('utf-8'))
            return
            
        # Valid response
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.end_headers()
        valid_schema = {
            "actions": [{
                "request_id": "req123",
                "tool_or_capability": "inspect_directory",
                "arguments": {"path": "."},
                "rationale_summary": "Looking around",
                "requires_confirmation": False
            }],
            "is_complete": False
        }
        resp = {"choices": [{"message": {"content": json.dumps(valid_schema)}}]}
        self.wfile.write(json.dumps(resp).encode('utf-8'))

    def log_message(self, format, *args):
        pass # Suppress logs

class TestRemoteAIProvider(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = HTTPServer(('127.0.0.1', 0), MockAIHandler)
        cls.port = cls.server.server_port
        cls.endpoint = f"http://127.0.0.1:{cls.port}/v1/chat/completions"
        cls.thread = threading.Thread(target=cls.server.serve_forever)
        cls.thread.daemon = True
        cls.thread.start()
        
    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.thread.join(timeout=1)

    def test_missing_api_key(self):
        provider = OpenAICompatibleProvider(endpoint=self.endpoint, api_key="")
        with self.assertRaises(ValueError):
            provider.generate_plan({})
            
    def test_valid_response(self):
        provider = OpenAICompatibleProvider(endpoint=self.endpoint, api_key="test-key", model="good-model")
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertEqual(len(plan.actions), 1)
        self.assertEqual(plan.actions[0].tool_or_capability, "inspect_directory")
        self.assertFalse(plan.is_complete)

    def test_timeout(self):
        provider = OpenAICompatibleProvider(endpoint=self.endpoint, api_key="test-key", model="timeout-model", timeout=0.5)
        with self.assertRaises(RuntimeError) as ctx:
            provider.generate_plan({"task": "test"})
        self.assertIn("Network error", str(ctx.exception))
        
    def test_malformed_json_content(self):
        provider = OpenAICompatibleProvider(endpoint=self.endpoint, api_key="test-key", model="malformed-json-model")
        with self.assertRaises(ValueError) as ctx:
            provider.generate_plan({"task": "test"})
        self.assertIn("not valid JSON", str(ctx.exception))

    def test_bad_schema_content(self):
        provider = OpenAICompatibleProvider(endpoint=self.endpoint, api_key="test-key", model="bad-schema-model")
        with self.assertRaises(ValueError) as ctx:
            provider.generate_plan({"task": "test"})
        self.assertIn("must be a list", str(ctx.exception))
