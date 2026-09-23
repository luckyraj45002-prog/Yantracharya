from yantra.engine.task import TaskEngine
from yantra.config import ALLOWLISTED_WORKSPACES

class TaskContextManager:
    @staticmethod
    def get_context(agent_identity_name: str, task_id: int) -> dict:
        """
        Provides only the minimum context required by the current task.
        Ensures unrelated project state is isolated.
        """
        task = TaskEngine.get_task(task_id)
        if not task:
            raise ValueError(f"Task {task_id} not found")
            
        # Context explicitly scoped to the agent identity and this specific task
        context = {
            "agent_identity": agent_identity_name,
            "task_id": task_id,
            "task_title": task['title'],
            "task_description": task['description'],
            "allowed_workspaces": [str(ws) for ws in ALLOWLISTED_WORKSPACES]
        }
        return context
