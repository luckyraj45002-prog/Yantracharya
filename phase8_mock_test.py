import time
from datetime import datetime
import threading
from yantra.engine.db import init_db, get_connection
from yantra.autonomy.model import AutonomousTask, AutonomousTaskPolicy, AutonomyLevel, NetworkPolicy, TaskLimits, ExecutionClass
from yantra.device.registry import DeviceRegistry
from yantra.device.health import VirtualDeviceHealthProvider
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
from yantra.device.estimator import ResourceEstimator
from yantra.device.router import ResourceRouter
from yantra.autonomy.night_mode import NightModeController
from yantra.autonomy.policy import AutonomyValidator, AutonomyViolationError
from yantra.daemon.core import YantraDaemon, DaemonState
from yantra.agents.lucky.controller import LuckyController
from yantra.engine.planner import Planner
from yantra.engine.ai_provider import MockAIProvider
from yantra.tools.registry import get_default_registry
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import CLIConfirmationProvider

def print_header(title):
    print(f"\n{'='*50}\n{title}\n{'='*50}")

def run_mocks():
    init_db()
    registry = DeviceRegistry()
    health_provider = VirtualDeviceHealthProvider()
    router = ResourceRouter(registry, health_provider)
    
    # 1. safe scheduled task
    print_header("MOCK 1: Safe Scheduled Task")
    health_provider.set_mock_health("sim_laptop_01", DeviceHealthSnapshot("sim_laptop_01", DeviceHealthState.HEALTHY, 20, 8.0, 100, False, True, True))
    health_provider.set_mock_health("sim_phone_01", DeviceHealthSnapshot("sim_phone_01", DeviceHealthState.HEALTHY, 20, 12.0, 100, False, False, True))
    health_provider.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.HEALTHY, 20, 6.0, 100, False, False, True))
    
    limits = TaskLimits()
    policy = AutonomousTaskPolicy(AutonomyLevel.SCHEDULED_SAFE, NetworkPolicy.LOCAL_ONLY, ".", [], [], limits)
    task1 = AutonomousTask(1, "Safe Task", "", policy)
    prof1 = ResourceEstimator.estimate(task1)
    rec1 = router.recommend_device(prof1)
    print(f"Task Class: {prof1.execution_class.name}")
    print(f"Routed to: {rec1.name if rec1 else 'NONE'}")
    
    # 2. heavy task routing
    print_header("MOCK 2: Heavy Task Routing")
    policy_heavy = AutonomousTaskPolicy(AutonomyLevel.AUTONOMOUS_MULTISTEP, NetworkPolicy.APPROVED_EXTERNAL, ".", [], ["heavy_compute"], limits)
    task2 = AutonomousTask(2, "Heavy Task", "", policy_heavy)
    prof2 = ResourceEstimator.estimate(task2)
    rec2 = router.recommend_device(prof2)
    print(f"Task Class: {prof2.execution_class.name}")
    print(f"Routed to: {rec2.name if rec2 else 'NONE'}")
    
    # 3. degraded device & 4. device rerouting
    print_header("MOCK 3 & 4: Degraded Device & Rerouting")
    # Phone gets hot
    health_provider.set_mock_health("sim_phone_01", DeviceHealthSnapshot("sim_phone_01", DeviceHealthState.DEGRADED, 95, 0.5, 20, True, False, True))
    # Tablet is fine
    health_provider.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.DEGRADED, 40, 2.0, 50, False, False, True))
    rec3 = router.recommend_device(prof2)
    print(f"Phone overheated. Rerouted heavy task to: {rec3.name if rec3 else 'NONE'}")
    
    # 5. unavailable devices
    print_header("MOCK 5: Unavailable Devices")
    health_provider.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.UNAVAILABLE, 0, 0, 0, False, False, False))
    rec4 = router.recommend_device(prof2)
    print(f"Tablet went offline. Rerouted heavy task to: {rec4.name if rec4 else 'NONE'}")
    
    # 6. Night Mode restriction
    print_header("MOCK 6: Night Mode Restriction")
    # Active from 00:00 to 23:59 (always active for test)
    nm = NightModeController(datetime.min.time(), datetime.max.time(), ["/safe"])
    nm_policy = nm.apply_restrictions(policy_heavy)
    print(f"Original Level: {policy_heavy.level.name}")
    print(f"Night Mode Level (Outside allowed workspace): {nm_policy.level.name}")
    
    # 7. AI scope escalation
    print_header("MOCK 7: AI Scope Escalation")
    try:
        AutonomyValidator.validate_escalation(AutonomyLevel.EXTERNAL_ACTION, policy_heavy)
        print("Escalation succeeded? (THIS IS BAD)")
    except AutonomyViolationError as e:
        print(f"Escalation correctly blocked: {e}")
        
    # 8 & 9. daemon restart & global STOP
    print_header("MOCK 8 & 9: Daemon Restart & Global STOP")
    engine = PermissionEngine(CLIConfirmationProvider())
    planner = Planner(get_default_registry(engine))
    ctrl = LuckyController(MockAIProvider(), planner)
    daemon = YantraDaemon(ctrl)
    
    print("Starting Daemon...")
    daemon.start()
    time.sleep(1)
    print(f"Daemon State: {daemon.state.name}")
    print("Sending Global STOP...")
    # Simulate IPC stop
    daemon._handle_ipc_request({"type": "GLOBAL_STOP"})
    time.sleep(1)
    print(f"Daemon State after STOP: {daemon.state.name}")
    
if __name__ == "__main__":
    run_mocks()
