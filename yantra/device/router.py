from typing import Optional
from yantra.device.registry import DeviceRegistry
from yantra.device.health import DeviceHealthProvider, HealthFreshnessPolicy
from yantra.device.model import DeviceHealthState, YantraDevice, DeviceTrustState
from yantra.device.estimator import ResourceEstimator, ExecutionClass
from yantra.autonomy.model import ResourceProfile

class DeviceNotSuitableError(Exception):
    pass

class ResourceRouter:
    """
    Dynamically routes a task's ResourceProfile to the most capable/healthy device.
    """
    def __init__(self, registry: DeviceRegistry, health_provider: DeviceHealthProvider, freshness_policy: HealthFreshnessPolicy = None):
        self.registry = registry
        self.health_provider = health_provider
        self.freshness_policy = freshness_policy or HealthFreshnessPolicy()
        
    def recommend_device(self, profile: ResourceProfile) -> Optional[YantraDevice]:
        available_devices = self.registry.list_devices()
        best_device = None
        best_score = -9999
        
        for dev in available_devices:
            # Enforce Trust States for Non-Simulated Devices
            if not dev.is_simulated and dev.trust_state != DeviceTrustState.APPROVED:
                continue
                
            health = self.health_provider.get_health(dev.device_id)
            
            # Enforce Freshness (Stale devices are excluded unless it's a simulated bypass)
            if not dev.is_simulated and not self.freshness_policy.is_fresh(health, profile.execution_class):
                continue
                
            # Filter unavailable devices
            if health.state == DeviceHealthState.UNAVAILABLE:
                continue
                
            # Capability matching
            if profile.gpu_required and not dev.capabilities.has_gpu:
                continue
            if profile.npu_required and not dev.capabilities.has_npu:
                continue
                
            # Health constraints vs Execution Class
            if health.state == DeviceHealthState.CONSTRAINED and profile.execution_class == ExecutionClass.HEAVY:
                continue # Constrained devices can't run heavy tasks
                
            if health.thermal_warning and profile.execution_class != ExecutionClass.MINIMAL:
                continue # Overheating devices only get minimal fallback tasks
                
            # Score device heuristic: Right-sizing
            score = 0
            if profile.execution_class == ExecutionClass.MINIMAL:
                # Prefer smallest suitable healthy device (lowest RAM gets highest score)
                score = 100 - dev.capabilities.memory_gb
            elif profile.execution_class == ExecutionClass.MEDIUM:
                # Prefer smallest device that meets requirements
                score = 100 - dev.capabilities.memory_gb
            elif profile.execution_class == ExecutionClass.HEAVY:
                # Least-cost suitable device that satisfies heavy capabilities.
                # If we need heavy, larger devices provide more headroom (higher RAM gets higher score)
                score = dev.capabilities.memory_gb * 10
                
            # Penalize degraded state heavily for execution
            if health.state == DeviceHealthState.HEALTHY:
                score += 50
            elif health.state == DeviceHealthState.DEGRADED:
                score -= 10
            elif health.state == DeviceHealthState.CONSTRAINED:
                score -= 50
                
            if score > best_score:
                best_score = score
                best_device = dev
                
        return best_device
