# Google OAuth Setup (Supabase + Google Cloud)

> **Status: documentation only.** Google sign-in is **not implemented** in the app (P11c is queued). Completing these steps does not make Google login work by itself; app code is still required.

Console labels change over time. If a menu name differs, look for the equivalent item.

## Callback URL

Supabase's Google provider uses a fixed callback derived from the project URL (committed in `anya-android/app/build.gradle`):

```
https://ixsutkqqygodqrqcvprx.supabase.co/auth/v1/callback
```

Confirm it against the dashboard: **Supabase → Authentication → Providers → Google** shows "Callback URL (for OAuth)". If it differs, the dashboard value wins.

## 1. Google Cloud Console

1. Open <https://console.cloud.google.com/> and select or create a project.
2. Go to **APIs & Services → OAuth consent screen** (may appear as **Google Auth Platform**).
3. Set the app name and support email, choose **External** user type, and add the scopes `openid`, `email`, `profile`.
4. While the app is in **Testing**, add your own Google account under **Test users**.
5. Go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**.
6. Application type: **Web application** (Supabase performs the server-side exchange, so a Web client is correct).
7. Under **Authorized redirect URIs**, add the Supabase callback URL above, exactly.
8. Create it, then copy the **Client ID** and **Client Secret**.

## 2. Supabase Dashboard

1. **Authentication → Providers → Google**: enable it.
2. Paste the **Client ID** and **Client Secret** and save.
3. **Authentication → URL Configuration**: set the **Site URL**, and add the app's redirect/deep-link URL under **Redirect URLs**. The deep-link scheme is decided in P11c and is not defined yet.

## What is confidential

| Value | Confidential? | Rule |
|---|---|---|
| Google **Client Secret** | **Yes** | Enter only in the Supabase dashboard. Never commit, paste in chat, or put in the Android app. |
| Supabase **service_role** key | **Yes** | Never in the app or repo. Not needed for OAuth. |
| `.env` contents | **Yes** | Stay out of git. |
| Google Client ID | No (appears in browser URLs) | Still prefer not to hardcode it until P11c needs it. |
| Supabase URL / anon key | Public by design | Protected by Row Level Security, but keep anon key in config rather than docs. |

## Next step (P11c)

After the dashboard is configured, P11c implements the browser-based OAuth flow and deep-link handling in the app, and must be tested on a real device before it is reported as working.
