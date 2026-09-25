"""
Phase 13 — Optional runner wiring Lucky to the Gemini provider.

New-file integration: mirrors how yantra/cli.py constructs LuckyController
(permission engine, default tool registry, planner) but swaps the AI provider
for GeminiProvider when enabled. No existing file is modified; the CLI and
daemon keep their current MockAIProvider default behavior unchanged.

Permissions, planning, tool execution, confirmation, and audit boundaries are
untouched: GeminiProvider only PROPOSES structured TaskPlan objects — the same
Planner.execute_plan pipeline validates and runs them, exactly as with
MockAIProvider or OpenAICompatibleProvider today.

Usage (offline default, zero network):
    from yantra.engine.task import TaskEngine
    from yantra.agents.lucky.gemini_runner import run_lucky_with_gemini

    # run_task requires a REAL task row (engine contract): seed one first.
    task_id = TaskEngine.create_task("My task", "description")
    controller = run_lucky_with_gemini(task_id)

Usage (Gemini when configured, automatic offline fallback otherwise):
    run_lucky_with_gemini(task_id, use_gemini=True)

CLI-equivalent manual wiring:
    provider = make_gemini_or_mock_provider(use_gemini=True)
    planner = build_default_planner()
    controller = LuckyController(provider, planner)
"""

import logging

from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import CLIConfirmationProvider
from yantra.engine.ai_provider import AIProvider, MockAIProvider
from yantra.engine.planner import Planner
from yantra.engine.remote_ai_gemini import GeminiProvider
from yantra.tools.registry import ToolRegistry, get_default_registry
from yantra.agents.lucky.controller import LuckyController

logger = logging.getLogger(__name__)


def build_default_planner(permission_engine=None) -> Planner:
    """
    Build the same Planner stack the existing CLI uses:
    Planner(ToolRegistry(PermissionEngine(CLIConfirmationProvider()))).
    """
    permission_engine = permission_engine or PermissionEngine(CLIConfirmationProvider())
    return Planner(ToolRegistry(permission_engine))


def make_gemini_or_mock_provider(use_gemini=False, **gemini_kwargs) -> AIProvider:
    """
    Factory for Lucky's AI provider.

    - use_gemini=False (default): plain MockAIProvider — identical to the
      current offline behavior.
    - use_gemini=True: GeminiProvider, which itself falls back to
      MockAIProvider on missing key / network failure / bad schema /
      exhausted 429 retries.
    """
    if not use_gemini:
        return MockAIProvider()
    return GeminiProvider(**gemini_kwargs)


def run_lucky_with_gemini(task_id, device_id=None, use_gemini=False,
                          health_provider=None, ai_provider=None,
                          **gemini_kwargs) -> LuckyController:
    """
    Run one Lucky task with the optional Gemini provider.

    Default (use_gemini=False) is fully offline and matches existing behavior.
    Pass ai_provider explicitly to inject a provider directly (used by tests);
    otherwise the factory above selects Gemini or the offline mock.
    """
    provider = ai_provider or make_gemini_or_mock_provider(
        use_gemini=use_gemini, **gemini_kwargs
    )
    planner = build_default_planner()
    controller = LuckyController(provider, planner, health_provider=health_provider)
    controller.run_task(task_id, device_id=device_id)
    return controller
