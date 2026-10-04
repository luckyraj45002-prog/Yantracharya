"""
Phase 11a — Supabase foundation module for Yantracharya.

Provides lightweight, dependency-free configuration loading and connectivity
health-checking against Supabase Auth endpoints using urllib.

Safety properties:
- The SUPABASE_ANON_KEY is never printed, logged, or returned in diagnostics.
- Config presence can be queried (has_anon_key boolean) without revealing secrets.
- Connectivity check does a single bounded GET to /auth/v1/health.
"""

import json
import os
import sys
import urllib.error
import urllib.request
from typing import Dict, Optional, Tuple

ENV_SUPABASE_URL = "SUPABASE_URL"
ENV_SUPABASE_ANON_KEY = "SUPABASE_ANON_KEY"

_MODULE_DIR = os.path.dirname(os.path.abspath(__file__))
_PROJECT_ROOT_DIR = os.path.dirname(os.path.dirname(_MODULE_DIR))
_DEFAULT_ENV_FILENAME = ".env"


def _default_env_path(project_root: Optional[str] = None) -> str:
    """Absolute path to the project-root .env (or <project_root>/.env when given)."""
    return os.path.join(project_root or _PROJECT_ROOT_DIR, _DEFAULT_ENV_FILENAME)


def load_supabase_config(
    env_file_path: Optional[str] = None,
    environ: Optional[Dict[str, str]] = None,
    project_root: Optional[str] = None,
) -> Tuple[Optional[str], Optional[str]]:
    """
    Safely load SUPABASE_URL and SUPABASE_ANON_KEY from the environment or .env file.
    Does not log or print values.
    """
    env = os.environ if environ is None else environ

    url = env.get(ENV_SUPABASE_URL)
    anon_key = env.get(ENV_SUPABASE_ANON_KEY)

    # If both already in environment, return immediately
    if url is not None and anon_key is not None:
        url_clean = url.strip().rstrip("/") if url.strip() else None
        key_clean = anon_key.strip() if anon_key.strip() else None
        return url_clean, key_clean

    if env_file_path is None:
        env_file_path = _default_env_path(project_root)

    try:
        with open(env_file_path, "r", encoding="utf-8") as handle:
            for raw_line in handle:
                line = raw_line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                name, _, raw_value = line.partition("=")
                var_name = name.strip()
                val = raw_value.strip().strip('"').strip("'")
                if var_name == ENV_SUPABASE_URL and not url:
                    url = val
                elif var_name == ENV_SUPABASE_ANON_KEY and not anon_key:
                    anon_key = val
    except OSError:
        pass

    url_clean = url.strip().rstrip("/") if (url and url.strip()) else None
    key_clean = anon_key.strip() if (anon_key and anon_key.strip()) else None
    return url_clean, key_clean


class SupabaseClient:
    """
    Dependency-free client wrapper for Supabase foundation checks.
    """

    def __init__(
        self,
        url: Optional[str] = None,
        anon_key: Optional[str] = None,
        env_file_path: Optional[str] = None,
        project_root: Optional[str] = None,
    ):
        env_url, env_key = load_supabase_config(
            env_file_path=env_file_path, project_root=project_root
        )
        self.url = (url if url is not None else env_url) or ""
        if self.url:
            self.url = self.url.rstrip("/")
        self.anon_key = (anon_key if anon_key is not None else env_key) or ""

    def __repr__(self) -> str:
        return f"SupabaseClient(url={self.url!r}, has_anon_key={bool(self.anon_key)})"

    def get_config(self) -> Dict[str, object]:
        """
        Returns URL and key presence. Never returns the raw anon_key value.
        """
        return {
            "url": self.url,
            "has_url": bool(self.url),
            "has_anon_key": bool(self.anon_key),
        }

    def check_health(self, timeout: int = 10) -> Dict[str, object]:
        """
        Performs ONE HTTPS GET to {SUPABASE_URL}/auth/v1/health with apikey header.
        Never embeds or prints the key; redacts any incidental secrets in errors.
        """
        if not self.url:
            return {
                "ok": False,
                "status": None,
                "error": "SUPABASE_URL is not configured",
            }
        if not self.anon_key:
            return {
                "ok": False,
                "status": None,
                "error": "SUPABASE_ANON_KEY is not configured",
            }

        base_url = self.url
        for suffix in ("/rest/v1", "/rest", "/auth/v1", "/auth"):
            if base_url.endswith(suffix):
                base_url = base_url[:-len(suffix)].rstrip("/")
                break

        endpoint = f"{base_url}/auth/v1/health"
        headers = {
            "apikey": self.anon_key,
            "Authorization": f"Bearer {self.anon_key}",
            "User-Agent": "Yantracharya-SupabaseClient/1.0",
        }

        req = urllib.request.Request(endpoint, headers=headers, method="GET")

        try:
            with urllib.request.urlopen(req, timeout=timeout) as response:
                status = getattr(response, "status", 200)
                raw_bytes = response.read(1024)
                try:
                    payload = json.loads(raw_bytes.decode("utf-8"))
                except Exception:
                    payload = {"raw": raw_bytes.decode("utf-8", "replace")[:100]}

                return {
                    "ok": 200 <= status < 300,
                    "status": status,
                    "data": payload,
                }
        except urllib.error.HTTPError as e:
            body = ""
            try:
                raw_err = e.read(500).decode("utf-8", "replace")
                if self.anon_key:
                    raw_err = raw_err.replace(self.anon_key, "[REDACTED]")
                body = raw_err[:200]
            except Exception:
                pass
            try:
                e.close()
            except Exception:
                pass
            return {
                "ok": False,
                "status": e.code,
                "error": f"HTTP {e.code}: {body}",
            }
        except (urllib.error.URLError, TimeoutError) as e:
            err_msg = str(getattr(e, "reason", e))
            if self.anon_key:
                err_msg = err_msg.replace(self.anon_key, "[REDACTED]")
            return {
                "ok": False,
                "status": None,
                "error": f"Network error: {err_msg[:200]}",
            }
        except Exception as e:
            err_msg = str(e)
            if self.anon_key:
                err_msg = err_msg.replace(self.anon_key, "[REDACTED]")
            return {
                "ok": False,
                "status": None,
                "error": f"Unexpected error {type(e).__name__}: {err_msg[:200]}",
            }


def get_config(
    env_file_path: Optional[str] = None, project_root: Optional[str] = None
) -> Dict[str, object]:
    """Convenience module function to query Supabase config presence."""
    return SupabaseClient(
        env_file_path=env_file_path, project_root=project_root
    ).get_config()


def check_health(
    timeout: int = 10,
    env_file_path: Optional[str] = None,
    project_root: Optional[str] = None,
) -> Dict[str, object]:
    """Convenience module function to check Supabase auth health."""
    return SupabaseClient(
        env_file_path=env_file_path, project_root=project_root
    ).check_health(timeout=timeout)
