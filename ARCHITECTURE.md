# Architecture Overview

## System Design Principle
The architecture must be practical, lightweight, and suitable for development and deployment on an older laptop.

## Multi-Agent Structure
Yantracharya is a unified system orchestrating two controlled agents:
- **Lucky:** The primary desktop/laptop agent, handling heavy lifting, coding, and file management.
- **Anya:** The mobile/phone agent, focused on on-the-go assistance and remote interactions.

## Phase 5: Mobile Abstractions
The Anya mobile boundary sits behind a **CapabilityRouter** which intercepts incoming phase-4 `ACTION_REQUEST` JSON.
This Router cross-references physical device state (`AndroidDeviceState`) with Yantracharya's `PermissionEngine` before invoking a simulated `CapabilityAdapter`. Currently, because the Android toolchain is absent, these capabilities are tested in purely Pythonic stubs.

## Current State
1. **Identity Layer**: `AgentIdentity` and `AgentContext`.
2. **Permission Layer**: `PermissionEngine` controlling `ToolRegistry`.
3. **Execution Layer**: `LuckyController` parsing models and dispatching functions via `Planner`.
4. **Communication Layer**: `AnyaEndpoint` bridging PC/Android via HMAC.
5. **Daemon Runtime Layer**: `YantraDaemon` processing a `MemoryTaskQueue` over authenticated IPC.
6. **Voice Abstraction Layer**: `VoiceController` routing STT intents safely into Tasks without bypassing Permissions.
Phase 1 (Core Engine), Phase 2 (Planner Foundation), Phase 3 (Lucky Orchestration), Phase 4 (Communication Base), and Phase 5 (Mobile Architectural Adapters) are fully implemented.

## Component Strategy
- **Incremental Development:** The system will be built in phases, starting with foundational structure (Phase 0).
- **Communication:** Agents should have a secure, lightweight mechanism for state-sharing or message-passing without heavy middleware.
- **Modularity:** Keep core logic separated from platform-specific integrations (desktop vs. mobile).


## Phase 10 Updates
**PHASE 10A COMPLETE (Android-independent foundation)**
The Python-side boundaries, capability mapping, CLI, and dual-gate permission logic for the Anya Agent have been established.

**PHASE 10B BLOCKED (Real Android implementation)**
Due to constraints (missing JDK, Android SDK, Gradle, ADB), physical Android implementation (Kotlin/Java, APK) is blocked. Blueprints are available in ANYA_ANDROID_*.md.
