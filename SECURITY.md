# Security Standards

## Strict Guidelines
- **No Bypassing:** Never bypass OS security or platform restrictions.
- **Data Privacy:** Never access credentials, private data, or personal accounts without explicit permission.

## Audit and Logging
- **Audit Log:** The system MUST maintain a comprehensive audit log of all important actions, tool executions, and state changes to ensure traceability.

## Threat Mitigation
- Since Yantracharya involves controlled automation, all external network requests or file system modifications must be explicitly scoped and authorized.
- **Controlled Terminal**: A strict allowlist is enforced for terminal commands (e.g., `echo`, `dir`). Unapproved binaries and dangerous commands are immediately blocked.
- `shell=True` is prohibited.
- `subprocess` calls must use isolated, tokenized argument lists.
- A controlled denylist and allowlist are mutually verified.
- **Voice != Authorization**: Voice input is strictly an intent parser. Any actions created by voice MUST still pass the standard `PermissionEngine` and require user `Confirmation` where necessary.
- **Mobile Dual-Gating (Phase 5)**: The Anya endpoint requires **two** layers of approval to execute capabilities: an Android Permission match (e.g., `CALL_PHONE`) and a Yantracharya confirmation match (`EXTERNAL_ACCESS`). Lacking either instantly terminates the request. Anya cannot execute arbitrary remote code.


## Phase 10 Updates
**PHASE 10A COMPLETE (Android-independent foundation)**
The Python-side boundaries, capability mapping, CLI, and dual-gate permission logic for the Anya Agent have been established.

**PHASE 10B BLOCKED (Real Android implementation)**
Due to constraints (missing JDK, Android SDK, Gradle, ADB), physical Android implementation (Kotlin/Java, APK) is blocked. Blueprints are available in ANYA_ANDROID_*.md.
