# Yantracharya Autonomy & Device Health Architecture (Phase 8)

## 1. Virtual Device Model & Simulated Health
Phase 8 introduces device health intelligence to evaluate whether an execution target is capable and healthy enough to run a requested task.
**Important Note:** The current phase uses a `VirtualDeviceHealthProvider` to supply deterministic values for testing and simulation. This phase explicitly **does NOT validate real Android hardware performance.**

Devices are registered as either `SIMULATED` or `REAL`. During test/simulation mode, the router evaluates `SIMULATED_LAPTOP`, `SIMULATED_PHONE`, and `SIMULATED_TABLET`.

## 2. Resource Routing (Right-Sizing)
Tasks are analyzed by the `ResourceEstimator` to determine their computational footprint (`MINIMAL`, `MEDIUM`, `HEAVY`).
The `ResourceRouter` matches this requirement against available devices based on a **Right-Sizing** heuristic:
- More resources ≠ better device. For a `MINIMAL` task, the smallest suitable healthy device (like a laptop or tablet) is preferred over spinning up a heavy `phone` execution target.
- Device capability (e.g., GPU/NPU presence).
- Live health state (e.g., Thermal warnings block medium/heavy tasks).
If the selected device becomes constrained, the workload is dynamically rerouted to the next best capable device.

## 3. Autonomy Policies & Night Mode
Autonomy in Yantracharya is tightly bounded. The AI cannot operate outside of an explicitly declared `AutonomousTaskPolicy`.
Levels include:
- LEVEL 0: MANUAL
- LEVEL 1: SCHEDULED_SAFE
- LEVEL 2: SCHEDULED_CONTROLLED
- LEVEL 3: AUTONOMOUS_MULTISTEP
- LEVEL 4: EXTERNAL_ACTION

**Night Mode** is a time-based restrictor. It overrides base policies during configured hours by restricting workspaces and forcing down the Autonomy Level. It *never* grants additional permissions; the most restrictive rule always wins.

## 4. Resource Governor
The `ResourceGovernor` hard-enforces execution limits. Tasks will be halted immediately if they exceed predefined maximums for:
- Runtime (seconds)
- Step counts
- Tool calls
- Retries

## 5. Recovery & Security
On daemon restart, the system safely interrogates SQLite (`autonomous_runs`, `schedules`) to evaluate the last known state. It will only resume execution when the state is completely verifiable.

A new `GLOBAL_STOP` mechanism (via IPC) acts as an emergency kill-switch that bypasses standard routing, forces Night Mode offline tasks to yield, and ensures the daemon signals active tasks to stop cleanly. 
**Uncertain Side Effects:** If an executing task is cancelled while performing actions that interact externally (calls, messages, etc.), the daemon explicitly marks the task as `REVIEW_REQUIRED` rather than `CANCELLED`. We never assume that external execution perfectly aborted.

## 6. Future Real Providers
Future phases will implement true hardware telemetry through abstractions like `RealLaptopHealthProvider` or `RealAndroidHealthProvider`, cleanly replacing the virtual simulation without altering the scheduling or routing logic.
