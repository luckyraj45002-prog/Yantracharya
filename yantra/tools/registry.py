from yantra.core.permissions import PermissionEngine, PermissionLevel
from yantra.core.identity import AgentContext
from yantra.core.audit import AuditLogger
from typing import Callable, Any

class ToolRegistry:
    def __init__(self, permission_engine: PermissionEngine):
        self.permission_engine = permission_engine
        self.tools = {}

    def register(self, name: str, func: Callable, required_level: PermissionLevel):
        self.tools[name] = {
            "func": func,
            "required_level": required_level
        }
        
    def execute(self, agent_context: AgentContext, name: str, *args, **kwargs) -> Any:
        if name not in self.tools:
            AuditLogger.log_action(agent_context, "tool_execution", name, "FAILED", "Tool not found")
            raise ValueError(f"Tool {name} not found.")
            
        tool = self.tools[name]
        is_allowed = self.permission_engine.check_permission(
            tool["required_level"], 
            f"Agent {agent_context.identity.name} executing {name}"
        )
        
        if not is_allowed:
            AuditLogger.log_action(agent_context, "tool_execution", name, "FAILED", "Permission denied")
            raise PermissionError(f"Permission denied for tool {name}")
            
        try:
            result = tool["func"](*args, **kwargs)
            AuditLogger.log_action(agent_context, "tool_execution", name, "SUCCESS", "Execution completed")
            return result
        except Exception as e:
            AuditLogger.log_action(agent_context, "tool_execution", name, "FAILED", str(e))
            raise e

def get_default_registry(permission_engine: PermissionEngine) -> ToolRegistry:
    from yantra.tools.file_system import read_file, write_file
    from yantra.tools.system import inspect_directory, execute_terminal
    
    registry = ToolRegistry(permission_engine)
    registry.register("read_file", read_file, PermissionLevel.READ_ONLY)
    registry.register("write_file", write_file, PermissionLevel.SAFE_WRITE)
    registry.register("inspect_directory", inspect_directory, PermissionLevel.READ_ONLY)
    registry.register("execute_terminal", execute_terminal, PermissionLevel.CONTROLLED_EXECUTION)
    
    return registry
