"""
Phase 13 — Tests for the optional Gemini provider (no real key, no real network).

Uses a local loopback HTTPServer to mock Gemini responses, mirroring the style
of tests/test_remote_ai.py. Covers:
- offline fallback when the API key is missing (no HTTP request is made)
- structured response parsing into the project's TaskPlan schema
- the key travels in the x-goog-api-key header and never in the URL
- malformed / schema-invalid responses are rejected safely via fallback
- HTTP 429 uses bounded exponential backoff (max 3 retries), then falls back
"""

import json
import threading
import unittest
from http.server import BaseHTTPRequestHandler, HTTPServer

from yantra.engine.ai_provider import AIProvider, MockAIProvider
from yantra.engine.ai_schema import ActionRequest, TaskPlan
from yantra.engine.remote_ai_gemini import (
    GeminiProvider,
    load_gemini_api_key,
)

VALID_PLAN_JSON = json.dumps({
    "actions": [{
        "request_id": "req123",
        "tool_or_capability": "inspect_directory",
        "arguments": {"path": "."},
        "rationale_summary": "Looking around",
        "requires_confirmation": False,
    }],
    "is_complete": False,
})


def gemini_envelope(text):
    return json.dumps({"candidates": [{"content": {"parts": [{"text": text}]}}]}).encode("utf-8")


class MockGeminiHandler(BaseHTTPRequestHandler):
    # Test-controlled behavior and recording.
    mode = "valid"
    seen = []

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        self.rfile.read(length)
        MockGeminiHandler.seen.append({
            "path": self.path,
            "api_key_header": self.headers.get("x-goog-api-key"),
            "authorization_header": self.headers.get("Authorization"),
        })

        mode = MockGeminiHandler.mode
        if mode == "429-always":
            self.send_response(429)
            self.end_headers()
            return
        if mode == "429-twice-then-valid":
            if len(MockGeminiHandler.seen) <= 2:
                self.send_response(429)
                self.end_headers()
                return
        if mode == "malformed-json":
            body = gemini_envelope("not json")
        elif mode == "bad-schema":
            body = gemini_envelope(json.dumps({"actions": "this should be a list"}))
        elif mode == "markdown-json":
            body = gemini_envelope(f"Here is the plan:\n```json\n{VALID_PLAN_JSON}\n```\nHope this helps.")
        elif mode == "empty-candidates":
            body = json.dumps({"candidates": []}).encode("utf-8")
        elif mode == "empty-parts":
            body = json.dumps({"candidates": [{"content": {"parts": []}, "finishReason": "SAFETY"}]}).encode("utf-8")
        elif mode == "omitted-request-id":
            plan_no_id = json.dumps({
                "actions": [{
                    "tool_or_capability": "inspect_directory",
                    "arguments": {"path": "."},
                    "rationale_summary": "Looking around",
                    "requires_confirmation": False,
                }],
                "is_complete": False,
            })
            body = gemini_envelope(plan_no_id)
        else:
            body = gemini_envelope(VALID_PLAN_JSON)

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        pass  # suppress logs


class TestGeminiProvider(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = HTTPServer(("127.0.0.1", 0), MockGeminiHandler)
        cls.port = cls.server.server_port
        cls.endpoint = (
            f"http://127.0.0.1:{cls.port}/v1beta/models/"
            "gemini-3.8-flash:generateContent"
        )
        cls.thread = threading.Thread(target=cls.server.serve_forever)
        cls.thread.daemon = True
        cls.thread.start()

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.thread.join(timeout=1)

    def setUp(self):
        MockGeminiHandler.mode = "valid"
        MockGeminiHandler.seen = []
        self.sleeps = []
        self.fallback = MockAIProvider(is_complete=True)  # sentinel: is_complete flags fallback

    def make_provider(self, **kwargs):
        defaults = {
            "api_key": "test-key",
            "endpoint": self.endpoint,
            "fallback_provider": self.fallback,
            "sleep_fn": self.sleeps.append,
        }
        defaults.update(kwargs)
        return GeminiProvider(**defaults)

    # -- offline fallback ---------------------------------------------------

    def test_missing_key_falls_back_offline_without_http(self):
        provider = self.make_provider(api_key="")
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertTrue(plan.is_complete)  # sentinel fallback plan
        self.assertIn("key", provider.last_fallback_reason.lower())
        self.assertEqual(MockGeminiHandler.seen, [])  # no HTTP request attempted

    # -- structured parsing + key handling ----------------------------------

    def test_valid_response_parses_structured_plan(self):
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertFalse(plan.is_complete)
        self.assertEqual(len(plan.actions), 1)
        action = plan.actions[0]
        self.assertEqual(action.request_id, "req123")
        self.assertEqual(action.tool_or_capability, "inspect_directory")
        self.assertEqual(action.arguments, {"path": "."})
        self.assertEqual(action.rationale_summary, "Looking around")
        self.assertFalse(action.requires_confirmation)

    def test_key_sent_in_header_only_never_in_url(self):
        provider = self.make_provider()
        provider.generate_plan({"task": "test"})
        self.assertEqual(len(MockGeminiHandler.seen), 1)
        seen = MockGeminiHandler.seen[0]
        self.assertEqual(seen["api_key_header"], "test-key")
        self.assertNotIn("test-key", seen["path"])
        self.assertNotIn("test-key", provider.endpoint)
        self.assertIsNone(seen["authorization_header"])

    # -- safe rejection of bad responses ------------------------------------

    def test_malformed_json_falls_back(self):
        MockGeminiHandler.mode = "malformed-json"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertTrue(plan.is_complete)  # sentinel fallback plan
        self.assertIn("malformed", provider.last_fallback_reason.lower())
        self.assertNotIn("test-key", provider.last_fallback_reason)

    def test_bad_schema_falls_back(self):
        MockGeminiHandler.mode = "bad-schema"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertTrue(plan.is_complete)  # sentinel fallback plan
        self.assertNotIn("test-key", provider.last_fallback_reason)

    def test_markdown_wrapped_json_response_parses_successfully(self):
        MockGeminiHandler.mode = "markdown-json"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertFalse(plan.is_complete)
        self.assertEqual(len(plan.actions), 1)
        self.assertEqual(plan.actions[0].request_id, "req123")

    def test_empty_candidates_falls_back(self):
        MockGeminiHandler.mode = "empty-candidates"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertTrue(plan.is_complete)  # sentinel fallback plan
        self.assertIn("response was malformed", provider.last_fallback_reason.lower())

    def test_empty_parts_falls_back(self):
        MockGeminiHandler.mode = "empty-parts"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertTrue(plan.is_complete)  # sentinel fallback plan

    def test_action_defaults_request_id_if_omitted(self):
        MockGeminiHandler.mode = "omitted-request-id"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertFalse(plan.is_complete)
        self.assertEqual(len(plan.actions), 1)
        self.assertTrue(plan.actions[0].request_id.startswith("req_"))

    # -- bounded 429 retries -------------------------------------------------

    def test_429_retries_bounded_then_succeeds(self):
        MockGeminiHandler.mode = "429-twice-then-valid"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertIsInstance(plan, TaskPlan)
        self.assertFalse(plan.is_complete)  # real Gemini-derived plan, not fallback
        # Two 429s -> two backoff sleeps (1s, 2s), then success.
        self.assertEqual(self.sleeps, [1, 2])
        self.assertEqual(len(MockGeminiHandler.seen), 3)  # 1 initial + 2 retries

    def test_429_retry_budget_exhausted_falls_back(self):
        MockGeminiHandler.mode = "429-always"
        provider = self.make_provider()
        plan = provider.generate_plan({"task": "test"})
        self.assertTrue(plan.is_complete)  # sentinel fallback plan
        # Bounded: exactly 3 retries with exponential backoff 1s, 2s, 4s.
        self.assertEqual(self.sleeps, [1, 2, 4])
        self.assertEqual(len(MockGeminiHandler.seen), 4)  # 1 initial + 3 retries
        self.assertIn("rate limit", provider.last_fallback_reason.lower())
        # Key never leaks into the fallback reason or the object repr.
        self.assertNotIn("test-key", provider.last_fallback_reason)
        self.assertNotIn("test-key", repr(provider))


class TestLoadGeminiApiKey(unittest.TestCase):
    def test_prefers_environment(self):
        env = {"GOOGLE_API_KEY": "env-key"}
        self.assertEqual(load_gemini_api_key(env_file_path="definitely-missing.env", environ=env),
                         "env-key")

    def test_missing_everywhere_returns_none(self):
        self.assertIsNone(
            load_gemini_api_key(env_file_path="definitely-missing.env", environ={}))

    def test_reads_env_file_with_quotes(self):
        import os
        import tempfile
        with tempfile.TemporaryDirectory() as tmp:
            env_path = os.path.join(tmp, ".env")
            with open(env_path, "w", encoding="utf-8") as fh:
                fh.write("# comment\nOTHER=value\nGOOGLE_API_KEY=\"file-key\"\n")
            self.assertEqual(load_gemini_api_key(env_file_path=env_path, environ={}),
                             "file-key")


class TestProjectRootEnvResolution(unittest.TestCase):
    """Phase 13 audit fix: the default .env must resolve from the project
    root, independent of the current working directory."""

    def test_loads_key_from_project_root_regardless_of_cwd(self):
        import os
        import tempfile
        from yantra.engine.remote_ai_gemini import _default_env_path

        original_cwd = os.getcwd()
        tmp = tempfile.TemporaryDirectory()
        try:
            tmp_path = tmp.name
            # Fake project root with its own .env (no real .env needed).
            fake_root = os.path.join(tmp_path, "fake-project-root")
            os.makedirs(fake_root)
            with open(os.path.join(fake_root, ".env"), "w", encoding="utf-8") as fh:
                fh.write("GOOGLE_API_KEY=\"root-key\"\n")
            # Decoy .env in the new CWD: the old CWD-relative default
            # would have read this one.
            with open(os.path.join(tmp_path, ".env"), "w", encoding="utf-8") as fh:
                fh.write("GOOGLE_API_KEY=decoy-key\n")

            os.chdir(tmp_path)
            env = {}  # key absent from the environment

            # Explicit root override wins despite the foreign CWD.
            self.assertEqual(
                load_gemini_api_key(environ=env, project_root=fake_root),
                "root-key",
            )
            # Default resolution ignores the CWD decoy entirely; it only
            # ever consults the module-anchored project-root .env.
            if not os.path.isfile(_default_env_path()):
                self.assertIsNone(load_gemini_api_key(environ=env))
        finally:
            # Restore CWD before cleanup: Windows locks the current
            # directory, so cleanup must run from outside the temp tree.
            os.chdir(original_cwd)
            tmp.cleanup()


class TestLuckyRunnerEndToEnd(unittest.TestCase):
    """Phase 13 audit fix: prove the headline wiring — Lucky completes a task
    through the runner with a structured-plan provider."""

    class CompletingStubProvider(AIProvider):
        def generate_plan(self, context: dict) -> TaskPlan:
            return TaskPlan(
                actions=[
                    ActionRequest(
                        request_id="stub-1",
                        tool_or_capability="inspect_directory",
                        arguments={"path": "."},
                        rationale_summary="Stub plan",
                        requires_confirmation=True,
                    )
                ],
                is_complete=True,
                completion_summary="Stub completed",
            )

    def test_runner_completes_seeded_task_end_to_end(self):
        from yantra.engine.task import TaskEngine, TaskStatus
        from yantra.agents.lucky.gemini_runner import run_lucky_with_gemini

        task_id = TaskEngine.create_task("Phase13 runner proof", "")
        controller = run_lucky_with_gemini(
            task_id, ai_provider=self.CompletingStubProvider()
        )
        self.assertEqual(controller.state.name, "COMPLETED")
        self.assertEqual(
            TaskEngine.get_task(task_id)["status"], TaskStatus.COMPLETED
        )


if __name__ == "__main__":
    unittest.main()
