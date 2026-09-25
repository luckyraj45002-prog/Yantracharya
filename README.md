# Yantracharya

An autonomous dual-agent orchestration system consisting of:
- **Lucky**: A python-based desktop supervisor daemon, capable of planning and issuing task executions via Gemini 3.1 Pro (or fallbacks).
- **Anya**: An Android client dashboard indicating statuses and relaying capabilities.

## Features implemented
- **P1: Gemini Fallback**: Live AI calls fall back seamlessly on failure/missing key to a local Mock provider.
- **P2: Anya Dashboard UI**: Programmatic, dark-themed dashboard built entirely without external dependencies.
- **P3: Multi-step Execution Loop**: Lucky generates plans, executes step 1 via a Permission Engine, and replans continuously until done.
- **P4: Memory Layer**: Episodes (plan execution and outcomes) are saved to SQLite and recalled to provide context to the LLM during multi-step execution.
- **P5: Local Authentication**: HMAC-SHA256 handshake and replay protection protocol verified via `LuckyCommunicationClient` and `AnyaEndpoint`.

## How to test
- Run `python -m pytest` for unit tests.
- Run `python anya-android/mock_server.py` in one terminal, and `python lucky_hello.py` in another to verify the secure local socket handshake.
