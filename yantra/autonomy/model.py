from enum import Enum, auto
from dataclasses import dataclass, field
from typing import List, Optional, Dict

class AutonomyLevel(Enum):
    MANUAL = 0
    SCHEDULED_SAFE = 1
    SCHEDULED_CONTROLLED = 2
    AUTONOMOUS_MULTISTEP = 3
    EXTERNAL_ACTION = 4

class NetworkPolicy(Enum):
    OFFLINE = auto()
    LOCAL_ONLY = auto()
    APPROVED_EXTERNAL = auto()
    UNRESTRICTED = auto()

class ExecutionClass(Enum):
    MINIMAL = auto()
    MEDIUM = auto()
    HEAVY = auto()

@dataclass
class TaskLimits:
    max_runtime_sec: int = 60
    max_steps: int = 5
    max_tool_calls: int = 10
    max_retries: int = 2
    concurrency_limit: int = 1

@dataclass
class AutonomousTaskPolicy:
    level: AutonomyLevel
    network: NetworkPolicy
    allowed_workspace: str
    allowed_tools: List[str]
    allowed_capabilities: List[str]
    limits: TaskLimits

@dataclass
class AutonomousTask:
    task_id: int
    name: str
    description: str
    policy: AutonomousTaskPolicy
    
@dataclass
class ResourceProfile:
    cpu_level: str
    memory_level: str
    gpu_required: bool
    npu_required: bool
    network_required: bool
    storage_required: bool
    estimated_runtime_sec: int
    execution_class: ExecutionClass
