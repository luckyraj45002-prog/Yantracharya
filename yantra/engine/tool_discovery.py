from yantra.tools.registry import ToolRegistry
from yantra.agents.anya.core import AnyaIdentity

class ToolDiscovery:
    def __init__(self, tool_registry: ToolRegistry):
        self.tool_registry = tool_registry
        
    def get_discovery_schema(self) -> dict:
        schema = {
            "desktop_tools": [],
            "mobile_capabilities": []
        }
        
        # Expose desktop tools securely
        for tool_name, tool_func in self.tool_registry.tools.items():
            schema["desktop_tools"].append({
                "identifier": tool_name,
                "description": tool_func.__doc__ or "No description provided.",
                "requires_confirmation": True  # By default assume external safety
            })
            
        # Expose Anya capabilities securely
        for cap in AnyaIdentity.get_supported_capabilities():
            schema["mobile_capabilities"].append({
                "identifier": cap.capability_id,
                "description": cap.description,
                "requires_confirmation": cap.requires_confirmation
            })
            
        return schema
