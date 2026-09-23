# Anya Android Security (Phase 10B Blueprint)

Security is the highest priority for the Anya Android Agent.

## Strict Restrictions
Anya **MUST NEVER**:
- Grant itself Android OS permissions.
- Grant Lucky new permissions.
- Change Yantracharya core policy.
- Expose raw credentials over the network.
- Execute arbitrary remote code (No RCE).
- Accept unauthenticated commands.
- Silently record sensitive information (e.g. background microphone/camera).
- Silently monitor the phone (Notification Access is strictly filtered).

## Cancellation & Side-Effect Safety
If a task is cancelled (`STOP`) or the device disconnects:
- If an uncertain external action (e.g. Call, SMS, Handoff) has been initiated, the task safely transitions to `REVIEW_REQUIRED`.
- **Anya will never automatically retry an uncertain external action.**
