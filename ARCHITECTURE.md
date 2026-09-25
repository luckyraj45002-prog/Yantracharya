# Architecture & Security Blueprint: Yantracharya

## 1. System Overview & Dual-Client Topology
Yantracharya operates as a dual-client single-ecosystem platfo
rm:
- **Lucky**: High-compute desktop/laptop agent orchestrating planning, code generation, local filesystem operations, and tool execution.
- **Anya**: Mobile companion client (Android) providing ambient awareness, remote status monitoring, voice interactions, and task management.

The native desktop client is decoupled from the mobile app. The Android app (`anya-android/`) serves as Anya's primary interface and provides a mobile-optimized remote interaction workspace for Lucky. Switching active agents in the Android shell shifts operational context without altering user session state.

```
                      +-----------------------------+
                      |     Yantracharya Cloud      |
                      |   (Supabase Auth - P11)     |
                      +--------------+--------------+
                                     |
              +----------------------+----------------------+
              |                                             |
+-------------v---------------+               +-------------v---------------+
|        Lucky Desktop        |               |      Anya Mobile Client     |
| (Python Engine / Planner /  | <--- HMAC --->| (Android Shell P10a-P10c:   |
|   MemoryLayer / Tools)      |               |  Dashboard, Voice, Tasks)   |
+-----------------------------+               +-----------------------------+
```

---

## 2. Core Python MemoryLayer Documentation
The system incorporates an existing SQLite-backed episodic and semantic memory framework located in `yantra/memory/`:
- **Storage Backend**: SQLite database file (`yantra_memory.db` or configured path) managed via `get_connection()` connection pooling.
- **Schema**:
  - `episodes`: Stores structured task episodes including task name, action log (tools and capabilities invoked), outcome status (`SUCCESS`, `FAILED`, `PENDING`), summary description, and timestamp.
  - `device_health_snapshots`: Caches hardware telemetry (CPU, available RAM, battery percentage, thermal warnings).
- **Interface**:
  - `MemoryLayer.record_episode(task_name, action_dict, status)`
  - `MemoryLayer.recall_episodes(query_name)`: Returns prior execution traces to contextualize the multi-step planner.
- **Role in P10**: The Android client shell operates as a local presentation layer; in future phases (P12+), episodic summaries will synchronize across clients.

---

## 3. Android App Shell Architecture (`anya-android/`)

### 3.1 Architectural Components
The Android app is implemented with lightweight, dependency-free native Android SDK primitives:
- **UI Architecture**: Single-activity state-driven architecture or modular view containers managed by `MainActivity`. This guarantees high performance, zero build complexity, and compatibility across Android 7.0+ (API 24 to 34).
- **Navigation Controller**: Centralized screen coordinator handling transitions across:
  1. Splash Screen
  2. Login / Auth Screen (Demo Mode & P11 placeholder)
  3. Main Dashboard (Agent selection, Quick Actions, Recent Activity)
  4. Lucky Chat (Demo desktop agent)
  5. Anya Chat (Demo mobile companion)
  6. To-Do Management
  7. Scheduled Projects
  8. Skills Management & Add Skill Modal
  9. Profile & Settings
  10. Voice Input Flow (Interactive SpeechRecognizer overlay)
- **Local Store**: `AnyaLocalStorage` utilizing Android `SharedPreferences` and JSON serialization to manage demo tasks, custom skills, user settings, and project toggles locally.
- **Speech Subsystem**:
  - `SpeechRecognizer`: Tap-to-speak listening triggered strictly by user touch.
  - `TextToSpeech`: Optional deterministic speech synthesis for agent responses.
  - Permission Gating: `Manifest.permission.RECORD_AUDIO` requested at runtime only upon mic tap.

---

## 4. Security Rules & Behavioral Invariants

### 4.1 Secret & Token Protection
- **No Secrets in Source**: Never stage, commit, log, or embed `.env` files, Supabase JWTs, service role keys, API tokens, or user passwords.
- **Strict Git Staging**: Never run `git add .` or `git add -A`. All staging must target explicit paths (e.g., `git add anya-android/app/...`).
- **No Pseudo-Auth Storage**: In Phase 10, no fake Google OAuth tokens or forged cryptographic signatures may be persisted in SharedPreferences.

### 4.2 Hardware & Process Boundaries
- **Strict Workspace Containment**: All Android code modifications are strictly constrained to `anya-android/`. Python core components (`yantra/`, `tests/`, `daemon/`) must remain untouched during mobile shell tasks.
- **Zero Local Toolchain Overhead**: Local execution must never install Android SDK, JDK, or Gradle daemons on the host machine. All Android builds execute exclusively in GitHub Actions CI.

### 4.3 Reality & Execution Safeguards
- **Honest Reality Labeling**: The app must never display fake "connected" hardware states or active socket sessions without genuine network verification.
- **Simulated Execution**: Tapping "Try" on skills or running projects must never trigger unvetted system commands, shell execution, or remote device control. Output must be visibly tagged `[DEMO / SIMULATED]`.
- **Microphone Safety**:
  - Continuous listening or background recording is strictly forbidden.
  - Runtime permission prompt must explain mic usage.
  - Denial or unavailability of STT engines must degrade gracefully with a clear in-app notification without crashing.
