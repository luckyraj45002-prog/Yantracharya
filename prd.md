# Product Requirements Document (PRD): Yantracharya Android App Shell

## 1. Vision & Ecosystem Overview
Yantracharya is a unified AI workspace ecosystem comprising two purpose-built clients:
- **Lucky**: Desktop/laptop orchestrator specializing in deep analysis, code execution, multi-step agentic planning, and heavy compute.
- **Anya**: Mobile companion client (Android phone/tablet) focused on on-the-go quick actions, voice interaction, task tracking, skill invocation, and remote awareness.

This milestone focuses solely on the **Anya Android App Shell (Phases P10a – P10c)**. Lucky appears within this client as a mobile-optimized remote agent view; the native desktop client remains future work. Switching between Lucky and Anya changes agent focus but does **not** switch user accounts.

---

## 2. Product Boundaries & Reality Principle
- **Honest System Status**: The app shell operates in **DEMO MODE**. It must never imply or pretend to have an active device connection, cloud sync, or live agent backend unless cryptographically and physically verified.
- **Simulated Execution**: All agent responses, task updates, skill runs, and schedules are local and simulated. The app must not execute arbitrary device commands, initiate real phone calls, send real messages, or launch unvetted system tasks.
- **Clear Reality Labels**: Every simulated output or unverified connection must display clear badges: `[DEMO / SIMULATED]` or `[NOT CONNECTED]`.

---

## 3. Scope & Phased Implementation

### Phase P10a: Shell Architecture & Navigation
- **Screen 1: Splash Screen**: Dark space theme, Yantracharya glowing delta logo, tagline ("Your AI Workspace", "Lucky • Anya"), loading animation, smooth transition to Login or Dashboard.
- **Screen 2: Login Placeholder**: Supabase / Google Auth entry point. Displays "Continue with Google" (with explicit explanation that cloud auth is queued for P11), "Continue with Email", and "Continue in Demo Mode".
- **Screen 3: Main Dashboard / Home**:
  - Top bar with app branding, demo session indicator, user profile avatar.
  - Greeting header: "Hello, Lucky Raj" (`luckyraj@example.com`), Demo Mode badge.
  - Side-by-side agent cards for **Lucky** (Desktop/Orchestrator) and **Anya** (Mobile/Smart Companion).
  - Quick Action grid: New Task, New Project, Add Skill, Open Chat.
  - Recent Activity feed with contextual icons and timestamps.
  - Persistent 5-tab Bottom Navigation: Home, To-Do, Projects, Skills, Profile.

### Phase P10b: Chat & Voice Flow
- **Screen 4: Lucky Chat (Demo)**: Blue-accented desktop agent interface, warning banner (`Demo mode — not connected to a device`), deterministic simulated multi-turn AI responses with `[DEMO / SIMULATED]` labels, interactive typing indicator, text input, send button, mic button.
- **Screen 5: Anya Chat (Demo)**: Purple-accented mobile agent interface, warning banner (`Demo mode — not connected to a physical phone`), simulated conversation, voice and text inputs.
- **Screen 11: Voice Input Flow**: Tap-to-speak interactive state with `SpeechRecognizer` and `TextToSpeech` integration. Graceful permission request for `RECORD_AUDIO` at runtime, pulsing audio indicator, speech-to-text transcript bubble, and input insertion.

### Phase P10c: Local Feature Screens & Demo Management
- **Screen 6: To-Do Management**: Task list with priority indicators (High/Medium/Low), due dates, status checkboxes, filter tabs (All, Todo, In Progress, Completed), search bar, and floating action button to create tasks.
- **Screen 7: Scheduled Projects**: List of scheduled recurring routines with time, frequency, target agent badge, enable/disable toggle switches, and honest labels (`DEMO`, `LOCAL`, `CONNECTED`).
- **Screen 8: Skills Management**: Catalog of registered capabilities (Web Research, Code Analysis, Document Summarizer, Image Analysis) with "Try" simulation button and delete action.
- **Screen 9: Add Skill (Modal)**: Modal dialog to define new skills (Name, Description, Optional Action sequence) and save to local state.
- **Screen 10: Profile & Settings**: User session details, Supabase session status indicator, settings menus, and demo Sign Out capability.
- **Screens 12 & 13: Connection & Session Status**: Top-bar session summary and device connectivity indicators clearly marked `DEMO / NOT CONNECTED`.

### Phase P11 (Queued):
- Real Supabase authentication, OAuth tokens, and live backend pairing.

---

## 4. Technical & Build Constraints
- **Target OS**: Android 7.0+ (API level 24 minSdk, 34 compileSdk/targetSdk).
- **Architecture**: Single Activity or modular view-switch container in `anya-android/` without heavy external frameworks.
- **Storage**: SharedPreferences and lightweight in-memory/JSON local persistence.
- **Build Environment**: Local machine has no JDK/Android SDK. All compilation and verification occurs exclusively in GitHub Actions CI (`.github/workflows/android.yml`).
