from yantra.core.identity import AgentIdentity, AgentContext
from yantra.agents.state import AgentState
from yantra.agents.context import TaskContextManager
from yantra.engine.task import TaskEngine, TaskStatus
from yantra.engine.ai_schema import TaskPlan
import logging

class MultiStepLuckyController:
    """
    Phase 15: Multi-step loop execution.
    Takes a structured TaskPlan, executes step 1 through the existing Planner + Permission Engine path,
    observes the result, then loops back to re-plan. Propose-only invariant intact.
    """
    def __init__(self, ai_provider, planner, health_provider=None):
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

    def _check_cancelled(self) -> bool:
        return self._cancel_requested

    def run_task(self, task_id: int, device_id: str = None, anya_dispatcher=None):
        self.current_task_id = task_id
        self._cancel_requested = False
        
        try:
            self.state = AgentState.PLANNING
            context = TaskContextManager.get_context(self.identity.name, task_id)
            TaskEngine.update_task_status(task_id, TaskStatus.IN_PROGRESS)
            
            from yantra.engine.tool_discovery import ToolDiscovery
            discovery = ToolDiscovery(self.planner.tool_registry)
            context["available_tools"] = discovery.get_discovery_schema()
            if "execution_history" not in context:
                context["execution_history"] = []
                
            step_count = 0
            max_steps = 15
            
            if not anya_dispatcher:
                def dummy_anya_dispatcher(ctx, cap, args):
                    raise NotImplementedError("Anya dispatch not fully connected")
                anya_dispatcher = dummy_anya_dispatcher

            from yantra.engine.memory import MemoryLayer
            # Recall past episodes and inject into context
            task_info = TaskEngine.get_task(task_id)
            context["memory_episodes"] = MemoryLayer.recall_episodes(task_info.get("title", ""), limit=3)
            
            while step_count < max_steps:
                if self._check_cancelled():
                    self._handle_stop(context)
                    return
                
                if device_id and self.health_provider:
                    from yantra.device.model import DeviceHealthState
                    health = self.health_provider.get_health(device_id)
                    if health.state in [DeviceHealthState.CONSTRAINED, DeviceHealthState.UNAVAILABLE]:
                        self._handle_stop(context, migration_requested=True)
                        return

                plan = self.ai_provider.generate_plan(context)
                
                if plan.is_complete:
                    self.state = AgentState.COMPLETED
                    TaskEngine.update_task_status(task_id, TaskStatus.COMPLETED)
                    # Record the successful episode
                    MemoryLayer.record_episode(
                        task_info.get("title", ""), 
                        {"actions": [act.__dict__ for act in getattr(plan, "actions", [])], "summary": plan.completion_summary}, 
                        "SUCCESS"
                    )
                    return
                    
                if not plan.actions:
                    raise RuntimeError("AI proposed no actions and is not complete.")

                self.state = AgentState.EXECUTING
                
                # Execute step 1 ONLY
                first_action = plan.actions[0]
                single_step_plan = TaskPlan(
                    actions=[first_action],
                    is_complete=False,
                    completion_summary=None
                )
                
                # Existing Planner + Permission Engine path intact
                step_results = self.planner.execute_plan(
                    self.agent_context,
                    single_step_plan,
                    check_cancelled_cb=self._check_cancelled,
                    anya_dispatcher=anya_dispatcher
                )
                
                context["execution_history"].extend(step_results)
                step_count += 1
                
            raise RuntimeError("Maximum AI steps exceeded without completion.")
            
        except InterruptedError:
            self._handle_stop(context)
        except Exception as e:
            self.state = AgentState.FAILED
            TaskEngine.update_task_status(task_id, TaskStatus.FAILED)
            # Record failed episode
            try:
                task_info = TaskEngine.get_task(task_id)
                from yantra.engine.memory import MemoryLayer
                MemoryLayer.record_episode(
                    task_info.get("title", ""),
                    {"error": str(e), "history": context.get("execution_history", [])},
                    "FAILED"
                )
            except Exception:
                pass
            raise e

    def _handle_stop(self, context=None, migration_requested=False):
        self.state = AgentState.STOPPED
        if self.current_task_id:
            has_uncertain_effects = False
            if context and "execution_history" in context:
                for step in context["execution_history"]:
                    if step.get("requires_confirmation") or step.get("tool_name", "") in ["send_message", "make_call", "external_upload"]:
                        has_uncertain_effects = True
                        break
                        
            if has_uncertain_effects:
                TaskEngine.update_task_status(self.current_task_id, TaskStatus.REVIEW_REQUIRED)
            elif migration_requested:
                TaskEngine.update_task_status(self.current_task_id, TaskStatus.PENDING)
            else:
                TaskEngine.update_task_status(self.current_task_id, TaskStatus.STOPPED)
