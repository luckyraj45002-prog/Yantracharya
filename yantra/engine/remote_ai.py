import os
import json
import urllib.request
import urllib.error
from yantra.engine.ai_provider import AIProvider
from yantra.engine.ai_schema import TaskPlan, ActionRequest

class RemoteAIProvider(AIProvider):
    """Base class for remote HTTP AI providers."""
    pass

class OpenAICompatibleProvider(RemoteAIProvider):
    def __init__(self, endpoint=None, model=None, api_key=None, timeout=30):
        self.endpoint = endpoint or os.environ.get("YAN_AI_ENDPOINT", "https://api.openai.com/v1/chat/completions")
        self.model = model or os.environ.get("YAN_AI_MODEL", "gpt-4o")
        self.api_key = api_key or os.environ.get("YAN_AI_API_KEY")
        self.timeout = timeout
        
    def generate_plan(self, context: dict) -> TaskPlan:
        if not self.api_key:
            raise ValueError("API key not configured (YAN_AI_API_KEY).")

        # Basic system prompt teaching the schema
        system_prompt = (
            "You are the Yantracharya AI Planner. You must respond ONLY with a JSON object matching this schema:\n"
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
            "model": self.model,
            "messages": [
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": json.dumps(context)}
            ],
            "response_format": {"type": "json_object"}
        }

        req = urllib.request.Request(
            self.endpoint,
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "Content-Type": "application/json",
                "Authorization": f"Bearer {self.api_key}"
            },
            method="POST"
        )

        try:
            with urllib.request.urlopen(req, timeout=self.timeout) as response:
                resp_data = json.loads(response.read().decode("utf-8"))
                
            # Extract content
            content = resp_data.get("choices", [])[0].get("message", {}).get("content", "")
            return self._parse_and_validate(content)
            
        except (urllib.error.URLError, TimeoutError) as e:
            raise RuntimeError(f"Network error communicating with remote AI: {e}")
        except json.JSONDecodeError as e:
            raise ValueError(f"Failed to parse AI response as JSON: {e}")
            
    def _parse_and_validate(self, content: str) -> TaskPlan:
        try:
            data = json.loads(content)
        except json.JSONDecodeError:
            raise ValueError("Provider output is not valid JSON.")
            
        if not isinstance(data, dict):
            raise ValueError("Root of provider output must be a JSON object.")
            
        actions = []
        raw_actions = data.get("actions", [])
        if not isinstance(raw_actions, list):
            raise ValueError("'actions' field must be a list.")
            
        for act in raw_actions:
            if not isinstance(act, dict):
                continue
                
            req_id = str(act.get("request_id", ""))
            tool = str(act.get("tool_or_capability", ""))
            args = act.get("arguments", {})
            rationale = str(act.get("rationale_summary", ""))
            req_conf = bool(act.get("requires_confirmation", True)) # default secure
            
            if not req_id or not tool or not isinstance(args, dict):
                raise ValueError(f"Malformed action request: {act}")
                
            actions.append(ActionRequest(
                request_id=req_id,
                tool_or_capability=tool,
                arguments=args,
                rationale_summary=rationale,
                requires_confirmation=req_conf
            ))
            
        return TaskPlan(
            actions=actions,
            is_complete=bool(data.get("is_complete", False)),
            completion_summary=data.get("completion_summary")
        )
