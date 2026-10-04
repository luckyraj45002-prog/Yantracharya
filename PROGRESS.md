# Yantracharya Autonomous Build-Loop Progress

## Current Verified State
- **Actual HEAD**: `e9106f5 feat(p10b): implement lucky and anya chat with simulated responses, speech recognizer, and voice flow overlay`
- **Baseline Test Count**: 100 total tests (**100 passed, 0 failed** in 43.99s on Python 3.14.7).
- **Android Keystore Session Persistence (P11b2)**:
  - Added zero-dependency `SessionStore.java` utilizing `AndroidKeyStore` AES-256 (`AES/CBC/PKCS7Padding`) encryption with unique IV generation.
  - Strict secret protection: tokens (`access_token`, `refresh_token`) are NEVER stored in plain SharedPreferences; only encrypted ciphertext, IVs, and expiry timestamp are persisted.
  - Zero token/key logging; corrupt or expired tokens fail gracefully and wipe storage without crashing.
  - Session auto-restore wired on app start (`MainActivity.java` splash sequence): valid unexpired sessions restore directly to dashboard with `SUPABASE` live session badge; expired/corrupt sessions cleanly route to `LoginView`.
  - Complete Keystore session wipe executed on `signOut()`.
  - Demo-mode labels and local behavior remain intact and unchanged.
  - Device runtime: UNVERIFIED (validated via static contract review; CI verifies compilation).
- **Android Supabase Auth (P11b Part 1)**:
  - Added dependency-free `SupabaseAuthService.java` using `HttpURLConnection` against GoTrue endpoints (`/auth/v1/token?grant_type=password` and `/auth/v1/signup`).
  - Passwords strictly held in memory during the HTTPS call; zero disk persistence for passwords or tokens.
  - Wired `LoginView.java` with live Email/Password dialog for both sign in and sign up with typed errors (invalid credentials, email confirmation needed, rate limits).
  - Maintained fallback Demo mode (`storage.setAuthProvider("DEMO")`) vs live Supabase mode (`storage.setAuthProvider("SUPABASE")`).
  - Runtime behavior: UNVERIFIED (CI verifies build).
- **Supabase Foundation (P11a)**:
  - Added dependency-free `yantra/engine/supabase_client.py` providing safe environment/.env config loading and auth health checking (`/auth/v1/health`).
  - Resilient URL normalization strips path fragments like `/rest/v1` to reliably query Supabase Auth.
  - Guaranteed secret protection: anon key is never printed, logged, or exposed in config/diagnostics.
  - Verified live connectivity via `scripts/supabase_smoke.py --live` with HTTP 200 (`GoTrue v2.197.0`).
  - Added 7 mocked unit tests in `tests/test_supabase_client.py` (all passing).
- **Gemini Live Fallback & Provider Fix**:
  - Live Gemini API calls verified working with `gemini-3.8-flash` model endpoint (HTTP 200).
  - Robust response parsing: added `generationConfig: {"responseMimeType": "application/json"}`, unwrap of markdown code blocks and surrounding text, skipping thought parts, safety block diagnostics, and default `request_id` handling.
  - Bounded diagnostics implemented (HTTP status, response structure, finishReason, parts count) with guaranteed secret redaction (API keys never logged).
  - Added `--debug` / `-v` flag to `scripts/gemini_smoke.py`.
  - Added 4 test cases to `tests/test_remote_ai_gemini.py` covering markdown wrapping, empty candidates, empty parts, and omitted request_id.
- **Test Isolation & Determinism**:
  - `tests/test_memory.py`: Isolated using a temporary database sandbox and reliable teardown to eliminate SQLite test-run accumulation.
  - `tests/test_scheduler.py`: Made fully deterministic via fixed reference clock injection (eliminating nondeterministic `datetime.now()` dependencies and arbitrary conditional skips), while explicitly validating midnight-rollover boundary behavior and using a temp DB.
- **What Works**:
  - Core Python engine, Permission Engine, Phase 4 HMAC protocol, Gemini provider code, Supabase foundation client.
  - Complete Anya Android App Shell representing all 13 mockup areas:
    1. Splash Screen (`SplashView`)
    2. Google Login with Supabase placeholder & Demo Mode bypass (`LoginView`)
    3. Main Dashboard with Lucky & Anya cards, quick actions, recent activity, live SUPABASE / Demo badge (`DashboardView`)
    4. Lucky Chat with simulated replies, typing indicator, mic/send dock (`ChatView`)
    5. Anya Chat with simulated replies, typing indicator, mic/send dock (`ChatView`)
    6. To-Do Management with search, filter chips, priority dots, due dates, complete/edit/delete, and add task dialog (`TodoView`)
    7. Scheduled Projects with schedules, agent badges, DEMO/LOCAL/CONNECTED labels, interactive switch toggles, and schedule dialog (`ProjectsView`)
    8. Skills Management with list, Try simulation dialog, delete (`SkillsView`)
    9. Add Skill Modal (`AddSkillModal`)
    10. Profile & Settings with session state, device statuses, and demo Sign Out (`ProfileView`)
    11. Voice Input Flow overlay with pulsing mic animation, SpeechRecognizer integration, and transcript injection (`VoiceFlowOverlay`)
    12. Connection / Device Status indicators (`[NOT CONNECTED]`)
    13. Persistent Login Session top bar and navigation
  - 5-tab Bottom Navigation (`BottomNavBar`)
  - Local persistence engine (`LocalStorage`)
  - Keystore-backed encrypted session persistence (`SessionStore`)
  - CI workflow (`.github/workflows/android.yml`)

## Phase Table
| Phase | Description | Status |
|---|---|---|
| P1 | Gemini live fix | DONE |
| P2 | Anya dashboard UI | DONE |
| P3 | Lucky multi-step loop | DONE |
| P4 | Memory layer | DONE |
| P5 | Lucky↔Anya handshake (debug) | DONE |
| P6 | Update all docs | DONE |
| P10a | Android App Shell: Splash, Login Placeholder, Agent Selection, Dashboard, Navigation | DONE |
| P10b | Android Chat & Voice: Lucky & Anya Chat, Simulated AI Responses, SpeechRecognizer & TTS Flow | DONE |
| P10c | Android Local Features: To-Do, Scheduled Projects, Skills & Modal, Profile, Reality Statuses | DONE |
| P11a | Supabase Foundation: Config loading, health check, smoke script, unit tests | DONE |
| P11b | Android Supabase auth wiring (Part 1: Service + Login UI) | DONE |
| P11b2 | Android session persistence (Keystore-encrypted) | DONE |
| P11c | Google OAuth config (user dashboard config needed) | QUEUED |
| P11d | Profile and sign-out integration | QUEUED |

## Next Up
- **Phase P11c**: Google OAuth (requires user dashboard configuration in Supabase).
- **Phase P11d**: Profile and sign-out integration.


