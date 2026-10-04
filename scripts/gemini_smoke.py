"""
Phase 13 — Gemini provider smoke test.

DEFAULT (offline, no network, no key):
    python scripts/gemini_smoke.py
Prints one structured sample plan produced by the safe offline fallback
(MockAIProvider).

OPTIONAL LIVE MODE (reads .env / GOOGLE_API_KEY and calls the real Gemini API):
    python scripts/gemini_smoke.py --live
Do NOT run --live unless you deliberately want a real API call. In live mode
any failure (missing key, network error, malformed response, exhausted 429
retries) falls back to the offline mock provider — the script never prints the
API key or raw HTTP payloads.
"""

import argparse
import json
import sys
import os

# Allow running as a plain script from the project root.
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from yantra.engine.ai_schema import TaskPlan  # noqa: E402
from yantra.engine.remote_ai_gemini import GeminiProvider, GEMINI_MODEL  # noqa: E402


def _print_plan(plan: TaskPlan, provider_label: str):
    print(f"provider: {provider_label}")
    print(f"model:    {GEMINI_MODEL if provider_label == 'gemini' else 'offline-mock'}")
    print(f"is_complete: {plan.is_complete}")
    if plan.completion_summary:
        print(f"completion_summary: {plan.completion_summary}")
    print("actions:")
    for action in plan.actions:
        print(json.dumps({
            "request_id": action.request_id,
            "tool_or_capability": action.tool_or_capability,
            "arguments": action.arguments,
            "rationale_summary": action.rationale_summary,
            "requires_confirmation": action.requires_confirmation,
        }, indent=2))


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description="Gemini provider smoke test")
    parser.add_argument(
        "--live",
        action="store_true",
        help="call the real Gemini API (reads .env / GOOGLE_API_KEY); "
             "default is offline mock only",
    )
    parser.add_argument(
        "--debug",
        "-v",
        action="store_true",
        help="enable verbose diagnostic logging (secrets redacted)",
    )
    args = parser.parse_args(argv)

    if args.debug:
        os.environ["GEMINI_DEBUG"] = "1"

    context = {
        "task_id": 0,
        "task_description": "Smoke test: inspect the workspace directory.",
        "available_tools": [],
        "execution_history": [],
    }

    if not args.live:
        # Empty key bypasses key loading entirely (env and .env), guaranteeing
        # the offline mock path even if GOOGLE_API_KEY is configured.
        provider = GeminiProvider(api_key="")
        plan = provider.generate_plan(context)
        _print_plan(plan, provider_label="offline-mock")
        print("smoke: OK (offline fallback plan emitted)")
        return 0

    # --live: real API attempt with automatic safe fallback. The key is read
    # from the environment/.env by the provider itself and only ever sent as
    # the x-goog-api-key header.
    provider = GeminiProvider()
    plan = provider.generate_plan(context)
    used_fallback = provider.last_fallback_reason is not None
    _print_plan(plan, provider_label="offline-mock" if used_fallback else "gemini")
    if used_fallback:
        print(f"smoke: fell back to offline mock ({provider.last_fallback_reason})")
    else:
        print("smoke: OK (live Gemini plan emitted)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
