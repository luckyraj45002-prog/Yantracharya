"""
Phase 11a — Supabase foundation smoke test.

DEFAULT (offline, no network):
    python scripts/supabase_smoke.py
Prints config presence (URL configured yes/no, Anon key present yes/no).
Never prints raw secret key.

OPTIONAL LIVE MODE:
    python scripts/supabase_smoke.py --live
Performs a single HTTPS GET health check to {SUPABASE_URL}/auth/v1/health.
Prints ok, HTTP status, and sanitized response data without secrets.
"""

import argparse
import sys
import os

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from yantra.engine.supabase_client import SupabaseClient


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description="Supabase foundation smoke test")
    parser.add_argument(
        "--live",
        action="store_true",
        help="perform live health check GET to {SUPABASE_URL}/auth/v1/health (default is offline presence check only)",
    )
    args = parser.parse_args(argv)

    client = SupabaseClient()
    config = client.get_config()

    print(f"supabase_url_configured: {config['has_url']}")
    if config["has_url"]:
        print(f"supabase_url: {config['url']}")
    print(f"supabase_anon_key_present: {config['has_anon_key']}")

    if not args.live:
        print("smoke: OK (offline config presence verified)")
        return 0

    print("checking live health: {SUPABASE_URL}/auth/v1/health ...")
    health = client.check_health(timeout=10)
    print(f"health_ok: {health.get('ok')}")
    print(f"http_status: {health.get('status')}")
    if health.get("ok"):
        print(f"details: {health.get('data')}")
        print("smoke: OK (live health check succeeded)")
        return 0
    else:
        print(f"error: {health.get('error')}")
        print("smoke: FAILED (live health check failed)")
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
