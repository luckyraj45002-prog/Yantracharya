from yantra.core.identity import AgentIdentity, AgentContext
from yantra.agents.state import AgentState
from yantra.agents.context import TaskContextManager
from yantra.engine.ai_provider import AIProvider
from yantra.engine.planner import Planner
from yantra.engine.task import TaskEngine, TaskStatus
import logging

class LuckyController:
    def __init__(self, ai_provider: AIProvider, planner: Planner, health_provider=None):
        self.identity = AgentIdentity.LUCKY
        self.agent_context = AgentContext(self.identity)
        self.ai_provider = ai_provider
        self.planner = planner
        self.health_provider = health_provider
        self.state = AgentState.IDLE
        self.current_task_id = None
        self._cancel_requested = False
        
    def cancel(self):
        self._cancel_requested = True
        
    def reset(self):
        self.state = AgentState.IDLE
        self.current_task_id = None
        self._cancel_requested = False
        
    def _check_cancelled(self) -> bool:
        return self._cancel_requested
        
    def run_task(self, task_id: int, device_id: str = None):
        self.current_task_id = task_id
        self._cancel_requested = False
        
        try:
            self.state = AgentState.PLANNING
            context = TaskContextManager.get_context(self.identity.name, task_id)
            TaskEngine.update_task_status(task_id, TaskStatus.IN_PROGRESS)
            
            # For Phase 6 we inject tool_discovery logic directly to context
            # In a real system, the TaskContextManager would fetch this.
            from yantra.engine.tool_discovery import ToolDiscovery
            discovery = ToolDiscovery(self.planner.tool_registry)
            context["available_tools"] = discovery.get_discovery_schema()
            context["execution_history"] = []
            
            max_steps = 10
            step_count = 0
            
            while step_count < max_steps:
                if self._check_cancelled():
                    self._handle_stop(context)
                    return
                    
                # Migration check
                if device_id and self.health_provider:
                    from yantra.device.model import DeviceHealthState
                    health = self.health_provider.get_health(device_id)
                    if health.state in [DeviceHealthState.CONSTRAINED, DeviceHealthState.UNAVAILABLE]:
                        # Device degraded or disconnected mid-task
                        # Evaluate checkpoint availability (assume check-pointable by default for AI plans)
                        self._handle_stop(context, migration_requested=True)
                        return
                    
                # Generate plan
                plan = self.ai_provider.generate_plan(context)
                
                if plan.is_complete:
                    self.state = AgentState.COMPLETED
                    TaskEngine.update_task_status(task_id, TaskStatus.COMPLETED)
                    return
                    
                self.state = AgentState.EXECUTING
                
                # We need to dispatch Anya capabilities if requested
                # For Phase 6 Mock we pass a dummy dispatcher if the client isn't fully linked
                def dummy_anya_dispatcher(ctx, cap, args):
                    raise NotImplementedError("Anya dispatch not fully connected in this mock test context.")
                
                # Execute plan
                step_results = self.planner.execute_plan(
                    self.agent_context, 
                    plan, 
                    check_cancelled_cb=self._check_cancelled,
                    anya_dispatcher=dummy_anya_dispatcher
                )
                
                # Update context with results
                context["execution_history"].extend(step_results)
                
                # If everything failed, we might want to bail early, but the AI will see the errors in context.
                step_count += 1
                
            raise RuntimeError("Maximum AI steps exceeded without completion.")
            
        except InterruptedError:
            self._handle_stop(context)
        except Exception as e:
            self.state = AgentState.FAILED
            TaskEngine.update_task_status(task_id, TaskStatus.FAILED)
            raise e
            
    def _handle_stop(self, context=None, migration_requested=False):
        self.state = AgentState.STOPPED
        if self.current_task_id:
            # Determine if uncertain side effects occurred
            has_uncertain_effects = False
            if context and "execution_history" in context:
                for step in context["execution_history"]:
                    if step.get("requires_confirmation") or step.get("tool_name", "") in ["send_message", "make_call", "external_upload"]:
                        has_uncertain_effects = True
                        break
                        
            if has_uncertain_effects:
                final_status = TaskStatus.REVIEW_REQUIRED
            elif migration_requested:
                final_status = TaskStatus.PENDING # Checkpoint/Pause for reroute
            else:
                final_status = TaskStatus.STOPPED
                
            TaskEngine.update_task_status(self.current_task_id, final_status)
