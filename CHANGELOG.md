# Changelog

Only items verified at the stated level are listed. "CI UNVERIFIED" means the GitHub Actions run could not be inspected from the dev machine (private repo, no CLI available). Android device runtime has **not** been tested for any item.

## P11 — Supabase integration

- **P11a** (`ff527fd`): Dependency-free Python Supabase config loader and auth health check. Live health check returned HTTP 200. Python tests passing.
- **P11b** (`d9872e0`): Android email/password sign-in and sign-up via GoTrue REST (`HttpURLConnection`). Passwords are never stored.
- **P11b2** (`ef95785`, hardened in `9221339`): Session persistence in an Android Keystore AES-256 key using AES/GCM/NoPadding. Corrupt, tampered, or legacy (CBC) data wipes the session and logs out.
- **P11d** (`485bab6`): Profile shows email, SUPABASE vs Demo provider, and session status. Supabase sign-out clears the in-memory session and the encrypted store.
- **P11e** (`7344619`): On launch/resume, an expired or near-expiry token is refreshed once via `grant_type=refresh_token` behind a "Restoring secure session..." screen. Rotated tokens are saved through the GCM store. Any refresh failure clears the session and returns to Login (this includes offline launches with an expired token).
- **P11f**: Confirmed `.github/workflows/android.yml` builds `assembleDebug` and uploads artifact `anya-debug-apk` from `anya-android/app/build/outputs/apk/debug/*.apk`. Added `GOOGLE_OAUTH_SETUP.md` (documentation only).

## Not implemented

- **P11c Google OAuth**: no code exists. The "Continue with Google" button still offers Demo Mode. See `GOOGLE_OAUTH_SETUP.md` for the dashboard setup the user must complete first.

## Test status

- Python suite: 100 passed (last run after P11e).
- Android: compile/build verification depends on GitHub Actions; not inspected.
