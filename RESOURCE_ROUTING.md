# Resource Routing

Resource routing in Yantracharya follows the **Right-Sizing Principle**. We do not blindly associate "most RAM = best execution target." 

## Right-Sizing Algorithm
1. **Estimation**: `ResourceEstimator` analyzes the required tools and capabilities in an `AutonomousTaskPolicy` and maps them to a discrete Execution Class: `MINIMAL`, `MEDIUM`, `HEAVY`.
2. **Filtration**: `ResourceRouter` filters out offline devices, unsupported devices (missing required NPU/GPU), or thermally constrained devices.
3. **Scoring**:
   - `MINIMAL` workloads prefer devices with the *lowest* memory capacity out of the healthy pool. (e.g., running background text scraping on the laptop instead of waking the flagship phone).
   - `HEAVY` workloads prefer devices with maximum capacity and hardware accelerators.
   - Devices suffering from thermal warnings are aggressively down-ranked or excluded entirely depending on workload severity.

This guarantees energy-efficient utilization without degrading device lifespan.
