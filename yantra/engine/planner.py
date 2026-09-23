from yantra.tools.registry import ToolRegistry
from yantra.core.identity import AgentContext
from yantra.engine.ai_schema import TaskPlan
from yantra.agents.anya.core import AnyaIdentity

class Planner:
    def __init__(self, tool_registry: ToolRegistry):
        self.tool_registry = tool_registry
        self._valid_anya_caps = {cap.capability_id for cap in AnyaIdentity.get_supported_capabilities()}

    def execute_plan(self, agent_context: AgentContext, plan: TaskPlan, check_cancelled_cb=None, anya_dispatcher=None) -> list[dict]:
        """
        Executes a plan securely.
        - validates structure and arguments
        - verifies tools/capabilities exist
        - checks cancellation between steps
        - invokes via ToolRegistry
        """
        if not isinstance(plan, TaskPlan):
            raise ValueError("Plan must be a TaskPlan object")
            
        results = []
        for step in plan.actions:
            # Cancellation check before step execution
            if check_cancelled_cb and check_cancelled_cb():
                raise InterruptedError("Execution cancelled by controller")
                
            tool_or_cap = step.tool_or_capability
            args = step.arguments
            
            # Execute
            try:
                if not isinstance(args, dict):
                    raise ValueError(f"Arguments for {tool_or_cap} must be a dictionary.")
                
                # Security Rule: The AI cannot register or discover hidden tools.
                # It must be a known desktop tool or a known Anya capability.
                is_desktop_tool = tool_or_cap in self.tool_registry.tools
                is_anya_cap = tool_or_cap in self._valid_anya_caps
                
                if not is_desktop_tool and not is_anya_cap:
                    raise ValueError(f"Unknown tool or capability: {tool_or_cap}")
                    
                if is_desktop_tool:
                    result = self.tool_registry.execute(agent_context, tool_or_cap, **args)
                else:
                    if not anya_dispatcher:
                        raise ValueError(f"Anya capability requested ({tool_or_cap}) but no dispatcher is available.")
                    result = anya_dispatcher(agent_context, tool_or_cap, args)
                    
                results.append({
                    "request_id": step.request_id,
                    "status": "success",
                    "result": result
                })
            except Exception as e:
                # Local execution failures are caught and reported back to the AI
                results.append({
                    "request_id": step.request_id,
                    "status": "error",
                    "error": str(e)
                })
                # Break execution sequence on failure
                break
            
        return results
