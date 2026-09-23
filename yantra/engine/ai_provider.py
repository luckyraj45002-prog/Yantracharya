from abc import ABC, abstractmethod
from yantra.engine.ai_schema import TaskPlan, ActionRequest
import uuid

class AIProvider(ABC):
    @abstractmethod
    def generate_plan(self, context: dict) -> TaskPlan:
        """
        Receives task/context and generates a structured plan.
        Raises an exception on provider errors.
        """
        pass

class MockAIProvider(AIProvider):
    def __init__(self, mock_actions=None, fail_generation=False, is_complete=False):
        self.mock_actions = mock_actions or [
            ActionRequest(
                request_id=str(uuid.uuid4()),
                tool_or_capability="inspect_directory",
                arguments={"path": "."},
                rationale_summary="Inspecting workspace directory",
                requires_confirmation=False
            )
        ]
        self.fail_generation = fail_generation
        self.is_complete = is_complete
        
    def generate_plan(self, context: dict) -> TaskPlan:
        if self.fail_generation:
            raise RuntimeError("MockAIProvider generation failed")
            
        return TaskPlan(
            actions=self.mock_actions,
            is_complete=self.is_complete,
            completion_summary="Done." if self.is_complete else None
        )
