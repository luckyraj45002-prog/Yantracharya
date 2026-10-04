# Yantracharya Autonomous Build-Loop Progress

## Current Verified State
- **Actual HEAD**: `e9106f5 feat(p10b): implement lucky and anya chat with simulated responses, speech recognizer, and voice flow overlay`
- **Baseline Test Count**: 100 total tests (**100 passed, 0 failed** in 43.99s on Python 3.14.7).
- **CI Artifact Check & Docs (P11f)**:
  - `.github/workflows/android.yml` inspected, no change needed: runs `gradle assembleDebug` in `anya-android` and uploads `anya-debug-apk` from `anya-android/app/build/outputs/apk/debug/*.apk`.
  - Added `CHANGELOG.md` and `GOOGLE_OAUTH_SETUP.md` (docs only; callback `https://ixsutkqqygodqrqcvprx.supabase.co/auth/v1/callback`, derived from the committed Supabase URL, to be confirmed in the dashboard).
  - P11c Google OAuth code is NOT implemented; Google login does not work.
- **Android Session Refresh & Expiry UX (P11e)**:
  - Launch/resume now call `SupabaseAuthService.restoreOrRefresh()` behind a neutral "Restoring secure session..." screen, so the UI never shows signed-in state before validation.
  - Valid token (>60s left) restores; near-expiry/expired token with a refresh token triggers one async `POST /auth/v1/token?grant_type=refresh_token` (refresh token in HTTPS JSON body, existing public key in headers, nothing logged).
  - Rotated tokens + expiry saved in a single commit through the AES-GCM `SessionStore`.
  - Refresh failure, invalid/missing refresh token, or corrupt store clears the encrypted session and routes to Login. Note: this includes transient network errors (per spec), so an offline launch with an expired token logs the user out.
  - `SessionStore.loadSession()` no longer wipes on plain expiry (so the refresh token survives); corrupt/legacy data still fails closed.
  - No polling or background service; resume check is one-shot.
  - Python tests after P11e: 100 passed (39.69s). Commit `7344619`, pushed to origin/main. CI: UNVERIFIED (repo is private; `gh` not installed; unauthenticated API returned 404). Device runtime and refresh against live Supabase: UNVERIFIED.
- **P11d status**: Verified already implemented and pushed in `485bab6` (Profile shows email, SUPABASE/DEMO provider, session status; Supabase sign-out clears in-memory + SessionStore). No new P11d commit needed; commit message differs from the later spec text.
- **Android Profile & Secure Sign-Out (P11d)**:
  - Wired `ProfileView.java` to display real authenticated state: user email from `LocalStorage`, honest auth provider badge (`● SUPABASE (Live session)` vs `● Demo Mode`), and session status with dynamic expiry remaining from `SessionStore` (`Signed in (Xh Ym left)` vs `Not signed in`).
  - Secure sign-out flow: clicking "Sign Out (Supabase)" invokes `SupabaseAuthService.signOut()` (wiping in-memory tokens and clearing Keystore-backed `SessionStore`), sets `storage.setLoggedIn(false)`, and safely redirects to `LoginView`.
  - Demo sign-out behavior, dialogs, and labels remain completely untouched.
  - Added lightweight non-blocking session expiry validation in `MainActivity.onResume()`: foregrounding the app with an expired Supabase session gracefully toasts and resets to `LoginView` without polling or loops.
  - Device runtime: UNVERIFIED (validated via static contract review; CI verifies compilation).
- **Android Keystore Session Persistence (P11b2 - Hardened with AES-GCM)**:
  - Upgraded session encryption in `SessionStore.java` to `AES/GCM/NoPadding` with hardware-backed `AndroidKeyStore` AES-256 key (`yantracharya_supabase_gcm_key`).
  - Provider-generated random 12-byte GCM nonce per encryption + 128-bit authentication tag verification (`GCMParameterSpec`).
  - Strict fail-closed policy: any authentication failure (tag mismatch, payload tampering, or corrupt data) triggers an immediate `clearSession()` wipe and returns logged-out state with zero crashes.
  - Legacy migration: previous CBC sessions (`enc_mode != GCM_v1`) are untrusted and cleanly purged on detection, requiring fresh login.
  - Plain SharedPreferences storage completely avoided: only encrypted ciphertext, nonce, mode tag, and expiry timestamp are persisted.
  - Tokens and keys are never logged or stored in plaintext. Sign-out executes full session wipe.
  - Session auto-restore on launch routes valid sessions to dashboard with `SUPABASE` live badge, or expired/purged sessions to `LoginView`.
  - Demo-mode behavior and labels remain intact and unchanged.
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
| P11b2 | Android session persistence (Keystore-encrypted AES-GCM) | DONE |
| P11c | Google OAuth config (user dashboard config needed) | QUEUED |
| P11d | Profile and sign-out integration | DONE |
| P11e | Session refresh and expiry UX | DONE (CI UNVERIFIED) |
| P11f | CI artifact check + CHANGELOG + GOOGLE_OAUTH_SETUP.md | DONE (CI UNVERIFIED) |

## Next Up
- **Phase P11c**: Google OAuth (requires user dashboard configuration in Supabase).


