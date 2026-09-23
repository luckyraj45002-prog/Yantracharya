from dataclasses import dataclass, field
from typing import List, Dict, Any, Optional

@dataclass
class ActionRequest:
    request_id: str
    tool_or_capability: str
    arguments: Dict[str, Any]
    rationale_summary: str
    requires_confirmation: bool

@dataclass
class TaskPlan:
    actions: List[ActionRequest]
    is_complete: bool
    completion_summary: Optional[str] = None
    error: Optional[str] = None

@dataclass
class TaskResult:
    request_id: str
    status: str
    result: Any
    error: Optional[str] = None
