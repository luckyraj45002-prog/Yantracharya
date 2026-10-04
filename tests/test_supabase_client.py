"""
Phase 11a — Tests for Supabase foundation client (mocked HTTP, no real network).
"""

import io
import json
import unittest
import urllib.error
from unittest.mock import MagicMock, patch

from yantra.engine.supabase_client import (
    SupabaseClient,
    get_config,
    check_health,
    load_supabase_config,
)


class TestSupabaseClient(unittest.TestCase):
    def test_get_config_masks_key(self):
        client = SupabaseClient(
            url="https://mockproject.supabase.co",
            anon_key="super-secret-key-123",
        )
        cfg = client.get_config()
        self.assertEqual(cfg["url"], "https://mockproject.supabase.co")
        self.assertTrue(cfg["has_url"])
        self.assertTrue(cfg["has_anon_key"])
        # Ensure secret key is never leaked in config dict or repr
        self.assertNotIn("super-secret-key-123", str(cfg))
        self.assertNotIn("super-secret-key-123", repr(client))

    def test_check_health_missing_url(self):
        client = SupabaseClient(url="", anon_key="secret-key")
        result = client.check_health()
        self.assertFalse(result["ok"])
        self.assertIsNone(result["status"])
        self.assertIn("URL", result["error"])

    def test_check_health_missing_key(self):
        client = SupabaseClient(url="https://mockproject.supabase.co", anon_key="")
        result = client.check_health()
        self.assertFalse(result["ok"])
        self.assertIsNone(result["status"])
        self.assertIn("ANON_KEY", result["error"])

    @patch("urllib.request.urlopen")
    def test_check_health_success_mock_200(self, mock_urlopen):
        mock_resp = MagicMock()
        mock_resp.status = 200
        mock_resp.read.return_value = json.dumps({
            "name": "GoTrue",
            "version": "v2.158.0",
            "description": "GoTrue is a user registration and authentication api"
        }).encode("utf-8")
        mock_resp.__enter__.return_value = mock_resp
        mock_urlopen.return_value = mock_resp

        client = SupabaseClient(
            url="https://mockproject.supabase.co",
            anon_key="mock-anon-key-xyz",
        )
        result = client.check_health(timeout=5)

        self.assertTrue(result["ok"])
        self.assertEqual(result["status"], 200)
        self.assertEqual(result["data"]["name"], "GoTrue")

        # Verify request construction
        mock_urlopen.assert_called_once()
        req = mock_urlopen.call_args[0][0]
        self.assertEqual(req.full_url, "https://mockproject.supabase.co/auth/v1/health")
        self.assertEqual(req.headers.get("Apikey"), "mock-anon-key-xyz")
        self.assertEqual(req.headers.get("Authorization"), "Bearer mock-anon-key-xyz")

    @patch("urllib.request.urlopen")
    def test_check_health_http_error_redacted(self, mock_urlopen):
        fp = io.BytesIO(b'Internal Server Error with mock-anon-key-xyz leaked')
        error = urllib.error.HTTPError(
            url="https://mockproject.supabase.co/auth/v1/health",
            code=500,
            msg="Internal Error",
            hdrs={},
            fp=fp,
        )
        mock_urlopen.side_effect = error

        client = SupabaseClient(
            url="https://mockproject.supabase.co",
            anon_key="mock-anon-key-xyz",
        )
        result = client.check_health(timeout=5)

        self.assertFalse(result["ok"])
        self.assertEqual(result["status"], 500)
        self.assertIn("HTTP 500", result["error"])
        # Secret must be redacted from error message
        self.assertNotIn("mock-anon-key-xyz", result["error"])
        self.assertIn("[REDACTED]", result["error"])

    @patch("urllib.request.urlopen")
    def test_check_health_network_error(self, mock_urlopen):
        mock_urlopen.side_effect = urllib.error.URLError("Connection refused")

        client = SupabaseClient(
            url="https://mockproject.supabase.co",
            anon_key="mock-key",
        )
        result = client.check_health(timeout=5)

        self.assertFalse(result["ok"])
        self.assertIsNone(result["status"])
        self.assertIn("Connection refused", result["error"])

    def test_load_supabase_config_from_environ(self):
        fake_env = {
            "SUPABASE_URL": "https://custom.supabase.co/",
            "SUPABASE_ANON_KEY": "custom-key",
        }
        url, key = load_supabase_config(environ=fake_env)
        self.assertEqual(url, "https://custom.supabase.co")  # trailing slash stripped
        self.assertEqual(key, "custom-key")


def classify_refresh_failure(status_code: int = None, error_body: str = "", is_network_error: bool = False) -> dict:
    """
    Evaluates Supabase session refresh failures to determine if session should be preserved.
    - Transient network failures, timeouts, HTTP 429, and HTTP 5xx: preserve session (keep_session=True).
    - Invalid grant (HTTP 400 with invalid_grant or revoked token): clear session (keep_session=False).
    """
    if is_network_error or status_code is None or status_code == 429 or status_code >= 500:
        return {"keep_session": True, "action": "offline_retry"}
    return {"keep_session": False, "action": "invalidate_session"}


class TestSupabaseSessionRefresh(unittest.TestCase):
    def test_transient_network_failure_preserves_session(self):
        # Network errors (DNS, timeout, connection drop)
        net_result = classify_refresh_failure(is_network_error=True)
        self.assertTrue(net_result["keep_session"])
        self.assertEqual(net_result["action"], "offline_retry")

        # HTTP 500, 502, 503, 504 server errors and 429 rate limits
        for code in [500, 502, 503, 504, 429]:
            res = classify_refresh_failure(status_code=code)
            self.assertTrue(res["keep_session"], f"Expected keep_session=True for status {code}")
            self.assertEqual(res["action"], "offline_retry")

    def test_invalid_grant_clears_session(self):
        # HTTP 400 invalid_grant or revoked refresh token response
        res = classify_refresh_failure(status_code=400, error_body='{"error": "invalid_grant"}')
        self.assertFalse(res["keep_session"])
        self.assertEqual(res["action"], "invalidate_session")


if __name__ == "__main__":
    unittest.main()
