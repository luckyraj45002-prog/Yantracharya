# Yantracharya Autonomous Build-Loop Progress

## Current Verified State
- **Actual HEAD**: `e9106f5 feat(p10b): implement lucky and anya chat with simulated responses, speech recognizer, and voice flow overlay`
- **Baseline Test Count**: 120 total tests (**120 passed, 0 failed** in 41.25s on Python 3.14.7).
- **Lucky Secure Laptop-Side LAN Service (P12a)**:
  - Foreground-startable LAN service implemented in `yantra/comm/server.py` (`LuckyLANServer`), re-exported in `yantra/agents/lucky/server.py`.
  - Reuses existing HMAC-SHA256 authentication (`HMACAuthenticator`), replay/duplicate protection with nonce & timestamp window (`ReplayProtector`), protocol schema validation (`Protocol`), capability authorization (`Dispatcher`), and audit logging (`AuditLogger`).
  - Default bind address: loopback (`127.0.0.1`), configurable port (defaulting to 8765).
  - Explicit LAN mode requirement: strictly prohibits binding to `0.0.0.0` (all interfaces) or public IP addresses. Requires explicit `lan_mode=True` with a validated private RFC 1918 IPv4 address before accepting private Wi-Fi connections.
  - Windows Firewall guidance: Python inbound rule on TCP port 8765 must be restricted to **Private** networks only — NEVER Public.
  - Shared secret security: read only via established config mechanism (`LUCKY_LAN_SECRET` or `YANTRA_LAN_SECRET` from environment or project `.env`), wrapped in `ProtectedCredential`, never printed or logged, and strictly rejects mock/test/weak secrets in live mode.
  - Hardened transport: bounded message size (32 KB ceiling), per-socket timeouts (5.0s), bounded connection backlog, responsive accept polling (0.5s), and safe structured error responses without unhandled crashes.
  - Minimal capabilities: supports only authenticated `HELLO`, `HEARTBEAT` (ping), and safe authenticated `STOP`. Does not add chat, arbitrary commands, device actions, or bypass Planner / Permission Engine.
  - Added 13 focused unit tests in `tests/test_lucky_lan_server.py` (all loopback, no network exposure during tests).
  - Phone connection: **UNVERIFIED** (laptop-side service ready; phone connection and pairing deferred to P12b).
- **Google Sign-In via Supabase Browser OAuth with PKCE (P11c & P11c-fix3)**:
  - Deep-link intent filter in `AndroidManifest.xml` (`yantracharya://auth/callback`) with `launchMode="singleTask"`.
  - Cryptographically secure PKCE verifier (32 bytes random, Base64URL unpadded) and SHA-256 code challenge (`S256`) along with CSRF `state` in `SupabaseAuthService.java`.
  - Hardened PKCE persistence: pending `state`, `code_verifier`, `createdAtMs`, and 10-minute expiry are encrypted into Android Keystore via AES-GCM in `SessionStore.java` (no plaintext SharedPreferences), surviving app process death while the browser is open.
  - Resume-tolerant cancellation: `MainActivity.onResume()` does NOT cancel pending OAuth immediately on app resume, allowing users to briefly switch apps while the browser remains active. Only cancels if the 2-minute `OAUTH_TIMEOUT_MS` has elapsed since `startGoogleOAuth()`, showing "Sign-in expired, try again".
  - Supabase PKCE callback behavior (P11c-fix3): As documented in Supabase Auth GoTrue PKCE, `state` is validated server-side during the Google-to-Supabase callback and is NOT echoed to the `redirect_to` deep link (`yantracharya://auth/callback?code=...`). `handleOAuthCallback()` now proceeds with token exchange when non-empty `code` and valid pending PKCE exist even if `state` is absent. If `state` is present, exact match with pending state is still enforced (defense in depth).
  - Specific error surfacing & dedicated PKCE token exchange: logs redacted incoming URI structure, reads authorization code from query param `code` (and fragment fallback), performs token exchange via dedicated `executePkceTokenExchange()` with `{"auth_code": code, "code_verifier": verifier}` and `apikey` header, and surfaces specific error reasons directly on screen (`Sign-in failed: state mismatch`, `Sign-in failed: missing code in callback`, `exchange 400: invalid_grant`, etc.).
  - Launches system browser via standard `ACTION_VIEW` intent to Supabase `/auth/v1/authorize?provider=google&redirect_to=yantracharya://auth/callback&code_challenge=...&code_challenge_method=S256&state=...` with zero external SDKs.
  - Deep-link callback handling in `MainActivity.java` (both `onCreate` and `onNewIntent`): validates anti-CSRF state, exchanges auth code at `/auth/v1/token?grant_type=pkce`, persists session into Keystore-backed AES-GCM `SessionStore`, updates user email in `LocalStorage`, and routes to `SCREEN_DASHBOARD`.
  - Added 5 unit tests in `TestSupabasePkceCallback` (`tests/test_supabase_client.py`) verifying all 5 callback conditions (total tests: 107).
  - Wired "Continue with Google" button in `LoginView.java`.
  - Small fix in `MainActivity.java`: disabled Retry button and guarded session restore (`isSessionRestoring`) to prevent concurrent restore requests.
  - Maintained email auth, demo mode, and offline-retry behaviors untouched.
  - Google Client Secret never stored in APK, source, or logs (configured strictly on Supabase dashboard).
  - Device runtime: UNVERIFIED (validated via static contract review; CI verifies compilation).
- **Android Session Refresh & Expiry UX (P11e - Hardened for Offline Resilience)**:
  - Preserves AES-GCM encrypted session during transient network failures, timeouts, HTTP 429 rate limits, and HTTP 5xx errors.
  - Displays clear offline retry UI ("Can't verify session — Retry") with manual Retry button and alternate sign-in option; does not claim authentication is verified or allow authenticated network actions until refresh succeeds.
  - Session is wiped and invalidated only on explicit `invalid_grant` / revoked refresh token or corrupt/decryption-failed store data.
  - No background polling or loops: retry occurs strictly on user tap or subsequent app launch.
  - Appended `supabase password.txt` and `debug_gemini.py` to `.gitignore`.
  - Added 2 focused unit tests verifying transient network failure preserves session while `invalid_grant` clears it (102 passed).
  - Device runtime: UNVERIFIED (validated via static contract review; CI verifies compilation).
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
| P11c | Google OAuth browser flow with PKCE and deep link | DONE (CI UNVERIFIED) |
| P11d | Profile and sign-out integration | DONE |
| P11e | Session refresh and expiry UX | DONE (CI UNVERIFIED) |
| P11f | CI artifact check + CHANGELOG + GOOGLE_OAUTH_SETUP.md | DONE (CI UNVERIFIED) |
| P12a | Lucky Secure LAN Service: Loopback-default, port 8765, HMAC auth, replay protection, STOP handler, bounded message/timeouts, safe secret config | DONE (Phone UNVERIFIED) |

## Next Up
- **P12b — Phone Pairing & Discovery**: Implement secure discovery and pairing flow between Anya Android client and Lucky laptop service over private Wi-Fi (phone connection currently UNVERIFIED).



