from yantra.autonomy.model import AutonomousTask, ResourceProfile, ExecutionClass

class ResourceEstimator:
    """
    Estimates the static computational footprint of a given task based on its tools/capabilities.
    """
    @staticmethod
    def estimate(task: AutonomousTask) -> ResourceProfile:
        policy = task.policy
        
        # Heuristics based on allowed capabilities
        needs_gpu = "image_generation" in policy.allowed_capabilities or "video_rendering" in policy.allowed_capabilities
        needs_npu = "local_inference" in policy.allowed_capabilities or "heavy_stt" in policy.allowed_capabilities
        
        # Determine execution class
        e_class = ExecutionClass.MINIMAL
        mem_level = "LOW"
        cpu_level = "LOW"
        
        if needs_gpu or needs_npu:
            e_class = ExecutionClass.HEAVY
            mem_level = "HIGH"
            cpu_level = "HIGH"
        elif "heavy_compute" in policy.allowed_capabilities or len(policy.allowed_tools) > 10:
            e_class = ExecutionClass.MEDIUM
            mem_level = "MEDIUM"
            cpu_level = "MEDIUM"
            
        return ResourceProfile(
            cpu_level=cpu_level,
            memory_level=mem_level,
            gpu_required=needs_gpu,
            npu_required=needs_npu,
            network_required=policy.network.name != "OFFLINE",
            storage_required=False,
            estimated_runtime_sec=policy.limits.max_runtime_sec,
            execution_class=e_class
        )
