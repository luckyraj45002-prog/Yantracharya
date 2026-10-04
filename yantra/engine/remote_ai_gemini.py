"""
Phase 13 — Optional Gemini provider for Lucky.

Implements the existing RemoteAIProvider interface (see yantra/engine/remote_ai.py)
and returns the project's existing structured plan format (TaskPlan / ActionRequest
from yantra/engine/ai_schema.py).

Safety properties:
- The API key is read from the environment or the project-root .env and is sent
  ONLY as the "x-goog-api-key" HTTP header. It never appears in URLs, logs,
  error messages, or the returned plan.
- The model may only PROPOSE structured plans. Plan execution, permissions,
  confirmation, tool dispatch, and audit remain unchanged in the existing engine.
- Any failure (missing key, network error, provider error, malformed/schema-invalid
  response, exhausted rate-limit retries) falls back to the project's
  MockAIProvider, preserving the current offline behavior.
- HTTP 429 retries use bounded exponential backoff with a maximum of 3 retries;
  retries are never unbounded.

Networking uses the Python standard library only (urllib); no new dependencies.
"""

import json
import os
import sys
import time
import urllib.error
import urllib.request

from yantra.engine.ai_provider import MockAIProvider
from yantra.engine.ai_schema import ActionRequest, TaskPlan
from yantra.engine.remote_ai import RemoteAIProvider

GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-3.8-flash")
GEMINI_ENDPOINT = (
    f"https://generativelanguage.googleapis.com/v1beta/models/"
    f"{GEMINI_MODEL}:generateContent"
)

API_KEY_ENV_VAR = "GOOGLE_API_KEY"
_MAX_429_RETRIES = 3

# The project root is derived from this module's own location
# (<root>/yantra/engine/remote_ai_gemini.py) so the default .env lookup works
# regardless of the current working directory.
_MODULE_DIR = os.path.dirname(os.path.abspath(__file__))
_PROJECT_ROOT_DIR = os.path.dirname(os.path.dirname(_MODULE_DIR))
_DEFAULT_ENV_FILENAME = ".env"


def _default_env_path(project_root=None):
    """Absolute path to the project-root .env (or <project_root>/.env when given)."""
    return os.path.join(project_root or _PROJECT_ROOT_DIR, _DEFAULT_ENV_FILENAME)

# Internal sentinel: lets us distinguish "no key found" from a legitimately
# empty/blank key without ever storing the key itself in a message.
_KEY_NOT_FOUND = object()


def load_gemini_api_key(env_file_path=None, environ=None, project_root=None):
    """
    Load the Gemini API key from the environment first, then from the
    project-root .env file. The default .env path is resolved from this
    module's own location (independent of the current working directory);
    pass project_root to override the root, or env_file_path to point at a
    specific file. Returns None when no key is found.

    The key value is never printed or logged anywhere by this module.
    """
    env = os.environ if environ is None else environ

    value = env.get(API_KEY_ENV_VAR)
    if value is not None and value.strip():
        return value.strip()

    if env_file_path is None:
        env_file_path = _default_env_path(project_root)

    try:
        with open(env_file_path, "r", encoding="utf-8") as handle:
            for raw_line in handle:
                line = raw_line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                name, _, raw_value = line.partition("=")
                if name.strip() != API_KEY_ENV_VAR:
                    continue
                value = raw_value.strip().strip('"').strip("'")
                if value:
                    return value
                break
    except OSError:
        # .env absent or unreadable: not an error, just no key from this source.
        pass

    return None


def _extract_gemini_text(resp_data):
    """Extract the model's text payload from a Gemini generateContent response."""
    candidates = resp_data.get("candidates")
    if not isinstance(candidates, list) or not candidates:
        feedback = resp_data.get("promptFeedback", {})
        block_reason = feedback.get("blockReason")
        if block_reason:
            raise ValueError(f"Gemini prompt blocked by safety filters: {block_reason}")
        raise ValueError("Gemini response contains no candidates.")
    first = candidates[0]
    if not isinstance(first, dict):
        raise ValueError("Gemini candidate is malformed.")
    finish_reason = first.get("finishReason")
    content = first.get("content")
    if not isinstance(content, dict):
        raise ValueError(f"Gemini candidate content is malformed (finishReason: {finish_reason}).")
    parts = content.get("parts")
    if not isinstance(parts, list) or not parts:
        raise ValueError(f"Gemini response contains no content parts (finishReason: {finish_reason}).")
    text_chunks = []
    for part in parts:
        if isinstance(part, dict) and isinstance(part.get("text"), str):
            # Skip internal thought/reasoning parts from thinking-capable models
            if part.get("thought"):
                continue
            text_chunks.append(part["text"])
    if not text_chunks:
        raise ValueError(f"Gemini response contains no text parts (finishReason: {finish_reason}).")
    return "".join(text_chunks)


def _extract_json_payload(content: str) -> str:
    """Extract JSON string, safely unwrapping markdown code blocks and external commentary."""
    text = content.strip()
    if "```" in text:
        parts = text.split("```")
        if len(parts) >= 3:
            inner = parts[1].strip()
            if inner.lower().startswith("json"):
                inner = inner[4:].strip()
            text = inner
        else:
            text = text.replace("```json", "").replace("```JSON", "").replace("```", "").strip()

    first_brace = text.find("{")
    last_brace = text.rfind("}")
    if first_brace != -1 and last_brace != -1 and last_brace > first_brace:
        return text[first_brace:last_brace + 1]
    return text


class GeminiProvider(RemoteAIProvider):
    """
    Optional remote AI provider backed by the Gemini generateContent REST API.

    Drop-in compatible with the project's RemoteAIProvider interface:
        provider = GeminiProvider(api_key=...)
        plan = provider.generate_plan(context)  # -> TaskPlan

    On any failure it falls back to MockAIProvider (offline-safe).
    """

    def __init__(
        self,
        api_key=None,
        endpoint=None,
        model=None,
        timeout=30,
        max_429_retries=_MAX_429_RETRIES,
        env_file_path=None,
        project_root=None,
        fallback_provider=None,
        sleep_fn=time.sleep,
    ):
        self.api_key = api_key if api_key is not None else load_gemini_api_key(
            env_file_path=env_file_path, project_root=project_root
        )
        self.model = model or GEMINI_MODEL
        self.endpoint = endpoint or (
            f"https://generativelanguage.googleapis.com/v1beta/models/"
            f"{self.model}:generateContent"
        )
        self.timeout = timeout
        self.max_429_retries = max_429_retries
        self.fallback_provider = fallback_provider or MockAIProvider()
        # Single owner of fallback state: None until a fallback occurs.
        self.last_fallback_reason = None
        # Injectable for tests; kept private so it never shows up in repr/logs.
        self._sleep_fn = sleep_fn

    def _log_debug(self, msg: str):
        """Bounded diagnostic logging with guaranteed secret redaction."""
        if os.environ.get("GEMINI_DEBUG", "").strip().lower() in ("1", "true", "yes"):
            if self.api_key and self.api_key in msg:
                msg = msg.replace(self.api_key, "[REDACTED]")
            print(f"[GeminiProvider DEBUG] {msg}", file=sys.stderr)

    def __repr__(self):  # keep the key out of any incidental representation
        return "GeminiProvider(model=%r, endpoint=%r)" % (self.model, self.endpoint)

    # -- public interface ---------------------------------------------------

    def generate_plan(self, context: dict) -> TaskPlan:
        if not self.api_key:
            # Missing key: fall back to the existing offline provider.
            return self._fallback(
                "Gemini API key not configured; using offline mock provider."
            )
        try:
            return self._request_plan(context)
        except _RetryLimitExceeded as e:
            self._log_debug("Retry limit exceeded on 429 rate limiting.")
            return self._fallback(
                "Gemini rate limit persisted after bounded retries; "
                "using offline mock provider."
            )
        except ValueError as e:
            self._log_debug(f"Schema/Parsing ValueError: {str(e)[:200]}")
            # Schema/malformed-response failures: reject safely via fallback.
            return self._fallback(
                "Gemini response was malformed or schema-invalid; "
                "using offline mock provider."
            )
        except Exception as e:
            self._log_debug(f"Request Exception {type(e).__name__}: {str(e)[:200]}")
            # Network errors, HTTP errors, and anything unexpected.
            return self._fallback(
                "Gemini request failed; using offline mock provider."
            )

    # -- internals ----------------------------------------------------------

    def _fallback(self, reason):
        # The reason strings above never contain the key or response bodies.
        self.last_fallback_reason = reason
        return self.fallback_provider.generate_plan({})

    def _request_plan(self, context: dict) -> TaskPlan:
        system_prompt = (
            "You are the Yantracharya AI Planner. You must respond ONLY with a "
            "JSON object matching this schema:\n"
            "{\n"
            '  "is_complete": boolean,\n'
            '  "completion_summary": string | null,\n'
            '  "actions": [\n'
            "    {\n"
            '      "request_id": string,\n'
            '      "tool_or_capability": string,\n'
            '      "arguments": dict,\n'
            '      "rationale_summary": string,\n'
            '      "requires_confirmation": boolean\n'
            "    }\n"
            "  ]\n"
            "}\n"
            "Do not output markdown code blocks. Output raw JSON only."
        )

        payload = {
            "contents": [
                {
                    "parts": [
                        {"text": system_prompt + "\n\nTask context:\n" + json.dumps(context)},
                    ],
                }
            ],
            "generationConfig": {
                "responseMimeType": "application/json"
            }
        }

        body = json.dumps(payload).encode("utf-8")

        attempt = 0
        while True:
            # The key travels ONLY in this header — never in the URL, query
            # string, body, logs, or error text.
            req = urllib.request.Request(
                self.endpoint,
                data=body,
                headers={
                    "Content-Type": "application/json",
                    "x-goog-api-key": self.api_key,
                },
                method="POST",
            )
            try:
                with urllib.request.urlopen(req, timeout=self.timeout) as response:
                    status_code = getattr(response, "status", 200)
                    resp_bytes = response.read()
                    resp_data = json.loads(resp_bytes.decode("utf-8"))
                    self._log_debug(
                        f"HTTP {status_code} received. Keys: {list(resp_data.keys())}. "
                        f"Candidates: {len(resp_data.get('candidates', []))}."
                    )
                    if resp_data.get("candidates"):
                        cand = resp_data["candidates"][0]
                        parts = cand.get("content", {}).get("parts", [])
                        self._log_debug(
                            f"Candidate finishReason: {cand.get('finishReason')}, "
                            f"parts count: {len(parts)}."
                        )
                break
            except urllib.error.HTTPError as e:
                if e.code == 429 and attempt < self.max_429_retries:
                    self._log_debug(f"HTTP 429 received; retry {attempt + 1}/{self.max_429_retries}")
                    # Bounded exponential backoff: 1s, 2s, 4s (max 3 retries).
                    self._sleep_fn(2 ** attempt)
                    attempt += 1
                    continue
                body_snippet = ""
                try:
                    raw_err = e.read(400).decode("utf-8", "replace")
                    body_snippet = raw_err
                    if self.api_key:
                        body_snippet = body_snippet.replace(self.api_key, "[REDACTED]")
                except Exception:
                    pass
                self._log_debug(f"HTTPError {e.code}: {body_snippet[:200]}")
                # Close/exit without echoing response bodies or headers.
                try:
                    e.close()
                except Exception:
                    pass
                if e.code == 429:
                    raise _RetryLimitExceeded()
                raise RuntimeError(f"Gemini HTTP error {e.code}.")
            except (urllib.error.URLError, TimeoutError) as e:
                self._log_debug(f"Network error: {type(e).__name__} ({str(e)[:150]})")
                raise RuntimeError(
                    "Network error communicating with Gemini: %s"
                    % type(e).__name__
                )

        content = _extract_gemini_text(resp_data)
        return self._parse_and_validate(content)

    def _parse_and_validate(self, content: str) -> TaskPlan:
        """Strict validation of the project's structured-plan schema (ai_schema.TaskPlan)."""
        clean_content = _extract_json_payload(content)

        try:
            data = json.loads(clean_content)
        except json.JSONDecodeError:
            raise ValueError("Provider output is not valid JSON.")

        if not isinstance(data, dict):
            raise ValueError("Root of provider output must be a JSON object.")

        raw_actions = data.get("actions", [])
        if not isinstance(raw_actions, list):
            raise ValueError("'actions' field must be a list.")

        actions = []
        for idx, act in enumerate(raw_actions):
            if not isinstance(act, dict):
                continue

            req_id = str(act.get("request_id", "")).strip() or f"req_{idx + 1}"
            tool = str(act.get("tool_or_capability", "")).strip()
            args = act.get("arguments", {})
            rationale = str(act.get("rationale_summary", "")).strip()
            req_conf = bool(act.get("requires_confirmation", True))  # default secure

            if not tool or not isinstance(args, dict):
                raise ValueError("Malformed action request encountered.")

            actions.append(
                ActionRequest(
                    request_id=req_id,
                    tool_or_capability=tool,
                    arguments=args,
                    rationale_summary=rationale,
                    requires_confirmation=req_conf,
                )
            )

        completion_summary = data.get("completion_summary")
        if completion_summary is not None and not isinstance(completion_summary, str):
            raise ValueError("'completion_summary' must be a string or null.")

        return TaskPlan(
            actions=actions,
            is_complete=bool(data.get("is_complete", False)),
            completion_summary=completion_summary,
        )


class _RetryLimitExceeded(Exception):
    """Internal: HTTP 429 persisted past the bounded retry budget."""
