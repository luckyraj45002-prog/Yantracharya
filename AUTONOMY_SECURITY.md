# Autonomy Security

Autonomous execution within Yantracharya is governed by absolute, immutable guardrails. The AI is an untrusted planner and has **no policy-making power**.

## Key Concepts
1. **Immutable Policies**: Each scheduled or autonomous dispatch is injected with a rigid `AutonomousTaskPolicy`. The AI cannot change its autonomy level, workspace, authorized tools, capabilities, or network limits. Any AI attempt to escalate these limits results in an immediate exception via `AutonomyValidator`.
2. **Resource Governance**: The `ResourceGovernor` enforces maximum limits for runtime, API calls, and logic steps. 
3. **Night Mode**: Time-based policies that can ONLY restrict capabilities (e.g., shrinking the allowed workspace and enforcing `SCHEDULED_SAFE` limits). It can never expand autonomy.
4. **Global Stop & Uncertain Side-Effects**: `GLOBAL_STOP` halts dispatch and signals active agents to terminate. For side-effecting operations (e.g. calls, messages) that were underway when stopped, Yantracharya logs them as `REVIEW_REQUIRED` to guarantee explicit human validation of the failure state.
