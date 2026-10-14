package com.yantracharya.anya;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.widget.Toast;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Phase 11b & P11b2 — Supabase Email/Password Auth Service with Keystore Persistence.
 *
 * Uses standard library HttpURLConnection against GoTrue REST endpoints:
 *   - Sign Up: POST /auth/v1/signup
 *   - Sign In: POST /auth/v1/token?grant_type=password
 *
 * Security properties:
 *   - Zero new dependencies.
 *   - Passwords are never stored on disk or logged; only held briefly in memory during the request.
 *   - P11b2: Sessions are securely encrypted into Android Keystore via SessionStore.
 *   - Sign-out completely deletes the stored session.
 *   - Callbacks run safely on the Android main UI thread.
 */
public class SupabaseAuthService {

    public enum AuthErrorType {
        INVALID_CREDENTIALS,
        EMAIL_NOT_CONFIRMED,
        EMAIL_CONFIRMATION_REQUIRED,
        RATE_LIMITED,
        NETWORK_ERROR,
        UNKNOWN_ERROR
    }

    public static class AuthError {
        public final AuthErrorType type;
        public final String message;
        public final int httpStatus;

        public AuthError(AuthErrorType type, String message, int httpStatus) {
            this.type = type;
            this.message = message;
            this.httpStatus = httpStatus;
        }
    }

    public static class Session {
        public final String accessToken;
        public final String refreshToken;
        public final String userId;
        public final String userEmail;
        public final long expiresInSeconds;

        public Session(String accessToken, String refreshToken, String userId, String userEmail, long expiresInSeconds) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.userId = userId;
            this.userEmail = userEmail;
            this.expiresInSeconds = expiresInSeconds;
        }
    }

    public interface AuthCallback {
        void onSuccess(Session session, String message);
        void onError(AuthError error);
    }

    private static SupabaseAuthService instance;

    public static synchronized SupabaseAuthService getInstance() {
        if (instance == null) {
            instance = new SupabaseAuthService();
        }
        return instance;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Context appContext = null;
    private Session currentSession = null;
    private boolean isSupabaseAuthenticated = false;

    private SupabaseAuthService() {}

    public synchronized void init(Context context) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
    }

    public synchronized Session getCurrentSession() {
        return currentSession;
    }

    public synchronized boolean isSupabaseAuthenticated() {
        return isSupabaseAuthenticated && currentSession != null;
    }

    public synchronized boolean restoreSession(Context context) {
        if (context != null) {
            init(context);
        }
        if (appContext == null) {
            return false;
        }
        try {
            Session session = SessionStore.getInstance(appContext).loadSession();
            if (session != null && session.accessToken != null && !session.accessToken.isEmpty()) {
                this.currentSession = session;
                this.isSupabaseAuthenticated = true;
                return true;
            }
        } catch (Exception ignored) {}
        signOut();
        return false;
    }

    public interface RestoreCallback {
        void onRestored();
        void onOfflineRetry(String reason);
        void onFailed();
    }

    private enum RefreshStatus {
        SUCCESS,
        TRANSIENT_FAILURE,
        INVALID_GRANT
    }

    /**
     * P11e: one-shot launch/resume restore. Valid token -> restore. Expired/near-expiry token with a
     * refresh token -> POST /auth/v1/token?grant_type=refresh_token on a worker thread.
     * Transient failures (network errors, timeouts, HTTP 5xx, 429) preserve the AES-GCM session in SessionStore
     * and trigger onOfflineRetry. Only explicit invalid_grant or corrupt data clears the session.
     */
    public void restoreOrRefresh(Context context, final RestoreCallback callback) {
        init(context);
        final Context ctx;
        synchronized (this) {
            ctx = appContext;
        }
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    Session stored = (ctx != null)
                            ? SessionStore.getInstance(ctx).loadSessionIgnoringExpiry() : null;
                    if (stored != null && stored.accessToken != null && !stored.accessToken.isEmpty()) {
                        if (stored.expiresInSeconds > 60) {
                            synchronized (SupabaseAuthService.this) {
                                currentSession = stored;
                                isSupabaseAuthenticated = true;
                            }
                            postRestored(callback);
                            return;
                        } else if (stored.refreshToken != null && !stored.refreshToken.isEmpty()) {
                            RefreshStatus status = refreshTokens(ctx, stored);
                            if (status == RefreshStatus.SUCCESS) {
                                postRestored(callback);
                                return;
                            } else if (status == RefreshStatus.TRANSIENT_FAILURE) {
                                synchronized (SupabaseAuthService.this) {
                                    currentSession = stored;
                                    isSupabaseAuthenticated = false;
                                }
                                postOfflineRetry(callback, "Can't verify session — Retry");
                                return;
                            }
                        }
                    }
                } catch (Exception ignored) {}

                // Invalidate session only for explicit invalid_grant or corrupt/missing data
                signOut();
                postFailed(callback);
            }
        });
    }

    private RefreshStatus refreshTokens(Context ctx, Session stored) {
        HttpURLConnection conn = null;
        try {
            JSONObject body = new JSONObject();
            body.put("refresh_token", stored.refreshToken);

            conn = (HttpURLConnection) new URL(getBaseUrl() + "/auth/v1/token?grant_type=refresh_token").openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            String clientKey = getPublishableKey();
            if (clientKey.isEmpty()) {
                return RefreshStatus.TRANSIENT_FAILURE;
            }
            conn.setRequestProperty("apikey", clientKey);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            byte[] input = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(input, 0, input.length);
            }

            int status = conn.getResponseCode();
            if (status >= 200 && status < 300) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                }
                JSONObject json = new JSONObject(sb.toString());
                String newAccess = json.optString("access_token", "");
                if (newAccess.isEmpty()) {
                    return RefreshStatus.INVALID_GRANT;
                }
                String newRefresh = json.optString("refresh_token", "");
                if (newRefresh.isEmpty()) {
                    newRefresh = stored.refreshToken;
                }
                long expires = json.optLong("expires_in", 3600);
                JSONObject user = json.optJSONObject("user");
                String userId = (user != null) ? user.optString("id", stored.userId) : stored.userId;
                String userEmail = (user != null) ? user.optString("email", stored.userEmail) : stored.userEmail;

                Session refreshed = new Session(newAccess, newRefresh, userId, userEmail, expires);
                if (!SessionStore.getInstance(ctx).saveSession(refreshed)) {
                    return RefreshStatus.INVALID_GRANT;
                }
                synchronized (this) {
                    currentSession = refreshed;
                    isSupabaseAuthenticated = true;
                }
                return RefreshStatus.SUCCESS;
            } else if (status == 429 || status >= 500) {
                return RefreshStatus.TRANSIENT_FAILURE;
            } else {
                return RefreshStatus.INVALID_GRANT;
            }
        } catch (java.io.IOException e) {
            return RefreshStatus.TRANSIENT_FAILURE;
        } catch (Exception e) {
            return RefreshStatus.TRANSIENT_FAILURE;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void postRestored(final RestoreCallback callback) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onRestored();
                }
            });
        }
    }

    private void postOfflineRetry(final RestoreCallback callback, final String reason) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onOfflineRetry(reason);
                }
            });
        }
    }

    private void postFailed(final RestoreCallback callback) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onFailed();
                }
            });
        }
    }

    public synchronized void signOut() {
        currentSession = null;
        isSupabaseAuthenticated = false;
        clearPendingPkce();
        if (appContext != null) {
            try {
                SessionStore.getInstance(appContext).clearSession();
            } catch (Exception ignored) {}
        }
    }

    /**
     * P11c: Initiates Google OAuth via Supabase browser flow with PKCE (RFC 7636).
     * Zero external SDKs: launches system browser using standard ACTION_VIEW.
     */
    public void startGoogleOAuth(Activity activity) {
        if (activity == null) return;
        if (!hasPublishableKey()) {
            Toast.makeText(activity, "Supabase client API key is not configured.", Toast.LENGTH_LONG).show();
            return;
        }
        init(activity);
        try {
            SecureRandom random = new SecureRandom();
            byte[] verifierBytes = new byte[32];
            random.nextBytes(verifierBytes);
            String verifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(verifier.getBytes(StandardCharsets.US_ASCII));
            String challenge = Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);

            byte[] stateBytes = new byte[16];
            random.nextBytes(stateBytes);
            String state = Base64.encodeToString(stateBytes, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);

            Context ctx = (appContext != null) ? appContext : activity.getApplicationContext();
            boolean saved = SessionStore.getInstance(ctx).savePendingPkce(state, verifier);
            if (!saved) {
                Toast.makeText(activity, "Failed to initialize secure OAuth state.", Toast.LENGTH_SHORT).show();
                return;
            }

            String redirectUri = "yantracharya://auth/callback";
            String authUrl = getBaseUrl() + "/auth/v1/authorize?provider=google"
                    + "&redirect_to=" + Uri.encode(redirectUri)
                    + "&code_challenge=" + Uri.encode(challenge)
                    + "&code_challenge_method=S256"
                    + "&state=" + Uri.encode(state);

            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(authUrl));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, "Unable to start Google Sign-In: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * P11c: Handles the deep link redirect from Supabase OAuth (yantracharya://auth/callback).
     * Validates state (anti-CSRF), retrieves code_verifier, exchanges auth code via POST /auth/v1/token?grant_type=pkce.
     */
    public void handleOAuthCallback(Uri uri, final AuthCallback callback) {
        if (uri == null) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS, "Sign-in failed: no callback data received", 0));
            return;
        }

        // Safe redacted URI structure logging for diagnostics
        String queryKeys = "none";
        try {
            java.util.Set<String> names = uri.getQueryParameterNames();
            if (names != null) queryKeys = names.toString();
        } catch (Exception ignored) {}
        boolean hasFragment = (uri.getFragment() != null && !uri.getFragment().isEmpty());
        Log.i("SupabaseAuthService", "Incoming OAuth callback URI: scheme=" + uri.getScheme()
                + ", host=" + uri.getHost()
                + ", path=" + uri.getPath()
                + ", queryKeys=" + queryKeys
                + ", hasFragment=" + hasFragment);

        String error = getParam(uri, "error");
        String errorDesc = getParam(uri, "error_description");
        Context ctx = appContext;
        SessionStore store = (ctx != null) ? SessionStore.getInstance(ctx) : null;

        if (error != null && !error.isEmpty()) {
            if (store != null) store.clearPendingPkce();
            String reason = (errorDesc != null && !errorDesc.isEmpty()) ? errorDesc : error;
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS,
                    "Sign-in failed: " + reason, 0));
            return;
        }

        String code = getParam(uri, "code");
        if (code == null || code.trim().isEmpty()) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS,
                    "Sign-in failed: missing code in callback", 0));
            return;
        }

        SessionStore.PendingPkce pending = (store != null) ? store.loadPendingPkce() : null;
        if (pending == null) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS,
                    "Sign-in failed: missing or expired pending state", 0));
            return;
        }

        // Supabase GoTrue PKCE validates state server-side and does not echo it to the redirect_to URL.
        // If state is present, require exact match (defense in depth); if absent, proceed with token exchange.
        String returnedState = getParam(uri, "state");
        if (returnedState != null && !returnedState.trim().isEmpty()) {
            if (!pending.state.equals(returnedState.trim())) {
                postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS,
                        "Sign-in failed: state mismatch", 0));
                return;
            }
        }

        String verifier = pending.codeVerifier;
        if (verifier == null || verifier.trim().isEmpty()) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS,
                    "Sign-in failed: missing code_verifier", 0));
            return;
        }

        if (store != null) store.clearPendingPkce();

        executePkceTokenExchange(code, verifier, callback);
    }

    private void executePkceTokenExchange(final String code, final String verifier, final AuthCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    String baseUrl = getBaseUrl();
                    URL url = new URL(baseUrl + "/auth/v1/token?grant_type=pkce");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Accept", "application/json");

                    String clientKey = getPublishableKey();
                    if (clientKey.isEmpty()) {
                        postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR,
                                "Supabase client API key is not configured.", 0));
                        return;
                    }
                    conn.setRequestProperty("apikey", clientKey);

                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setDoOutput(true);

                    JSONObject body = new JSONObject();
                    body.put("auth_code", code.trim());
                    body.put("code_verifier", verifier.trim());

                    byte[] input = body.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(input, 0, input.length);
                    }

                    int statusCode = conn.getResponseCode();
                    InputStream is = (statusCode >= 200 && statusCode < 300)
                            ? conn.getInputStream()
                            : conn.getErrorStream();

                    StringBuilder responseSb = new StringBuilder();
                    if (is != null) {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                responseSb.append(line);
                            }
                        }
                    }
                    String respStr = responseSb.toString();

                    if (statusCode >= 200 && statusCode < 300) {
                        JSONObject respJson = new JSONObject(respStr);
                        String token = respJson.optString("access_token", "");
                        String refresh = respJson.optString("refresh_token", "");
                        long expires = respJson.optLong("expires_in", 3600);

                        JSONObject userObj = respJson.optJSONObject("user");
                        String userId = (userObj != null) ? userObj.optString("id", "") : respJson.optString("id", "");
                        String userEmail = (userObj != null) ? userObj.optString("email", "") : respJson.optString("email", "");

                        Session session = new Session(token, refresh, userId, userEmail, expires);
                        synchronized (SupabaseAuthService.this) {
                            currentSession = session;
                            isSupabaseAuthenticated = true;
                            if (appContext != null && !token.isEmpty()) {
                                try {
                                    SessionStore.getInstance(appContext).saveSession(session);
                                } catch (Exception ignored) {}
                            }
                        }
                        postSuccess(callback, session, "Signed in with Google successfully!");
                    } else {
                        String specificReason = parseExchangeError(statusCode, respStr);
                        postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS, specificReason, statusCode));
                    }
                } catch (Exception e) {
                    postError(callback, new AuthError(
                            AuthErrorType.NETWORK_ERROR,
                            "exchange network error: " + e.getClass().getSimpleName(),
                            0
                    ));
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        });
    }

    private String parseExchangeError(int statusCode, String responseBody) {
        String detail = "";
        try {
            if (responseBody != null && !responseBody.trim().isEmpty()) {
                JSONObject json = new JSONObject(responseBody);
                String err = json.optString("error", "");
                String desc = json.optString("error_description", "");
                String msg = json.optString("msg", json.optString("message", ""));

                if (!err.isEmpty() && !desc.isEmpty()) {
                    detail = err + " (" + desc + ")";
                } else if (!err.isEmpty()) {
                    detail = err;
                } else if (!desc.isEmpty()) {
                    detail = desc;
                } else if (!msg.isEmpty()) {
                    detail = msg;
                }
            }
        } catch (Exception ignored) {}

        if (detail.isEmpty()) {
            detail = "HTTP " + statusCode;
        }
        return "exchange " + statusCode + ": " + detail;
    }

    public boolean hasPendingOAuth() {
        if (appContext == null) return false;
        try {
            return SessionStore.getInstance(appContext).loadPendingPkce() != null;
        } catch (Exception e) {
            return false;
        }
    }

    public void cancelOAuth() {
        clearPendingPkce();
    }

    private String getParam(Uri uri, String key) {
        String val = uri.getQueryParameter(key);
        if (val != null && !val.isEmpty()) return val;
        String fragment = uri.getFragment();
        if (fragment != null && !fragment.isEmpty()) {
            for (String part : fragment.split("&")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && key.equals(kv[0])) {
                    return Uri.decode(kv[1]);
                }
            }
        }
        return null;
    }

    public void clearPendingPkce() {
        if (appContext != null) {
            try {
                SessionStore.getInstance(appContext).clearPendingPkce();
            } catch (Exception ignored) {}
        }
    }

    public String getBaseUrl() {
        String url = BuildConfig.SUPABASE_URL;
        if (url == null || url.trim().isEmpty()) {
            url = "https://ixsutkqqygodqrqcvprx.supabase.co";
        }
        url = url.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith("/rest/v1")) {
            url = url.substring(0, url.length() - "/rest/v1".length());
        }
        return url;
    }

    public String getPublishableKey() {
        String key = BuildConfig.SUPABASE_PUBLISHABLE_KEY;
        if (key == null || key.trim().isEmpty()) {
            key = BuildConfig.SUPABASE_ANON_KEY;
        }
        return key != null ? key.trim() : "";
    }

    public boolean hasPublishableKey() {
        return !getPublishableKey().isEmpty();
    }

    public String getAnonKey() {
        return getPublishableKey();
    }

    public void signIn(String email, String password, AuthCallback callback) {
        if (!hasPublishableKey()) {
            postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR, "Supabase API key is not configured. Please set SUPABASE_PUBLISHABLE_KEY in local.properties.", 0));
            return;
        }
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS, "Please enter both email and password.", 0));
            return;
        }

        try {
            JSONObject body = new JSONObject();
            body.put("email", email.trim());
            body.put("password", password);
            executePost("/auth/v1/token?grant_type=password", body, callback, false);
        } catch (Exception e) {
            postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR, "Failed to build request: " + e.getMessage(), 0));
        }
    }

    public void signUp(String email, String password, AuthCallback callback) {
        if (!hasPublishableKey()) {
            postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR, "Supabase API key is not configured. Please set SUPABASE_PUBLISHABLE_KEY in local.properties.", 0));
            return;
        }
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            postError(callback, new AuthError(AuthErrorType.INVALID_CREDENTIALS, "Please enter both email and password.", 0));
            return;
        }

        try {
            JSONObject body = new JSONObject();
            body.put("email", email.trim());
            body.put("password", password);
            executePost("/auth/v1/signup", body, callback, true);
        } catch (Exception e) {
            postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR, "Failed to build request: " + e.getMessage(), 0));
        }
    }

    private void executePost(String endpointPath, JSONObject bodyJson, final AuthCallback callback, final boolean isSignUp) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    String baseUrl = getBaseUrl();
                    URL url = new URL(baseUrl + endpointPath);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Accept", "application/json");

                    String clientKey = getPublishableKey();
                    if (clientKey.isEmpty()) {
                        postError(callback, new AuthError(AuthErrorType.UNKNOWN_ERROR,
                                "Supabase client API key is not configured.", 0));
                        return;
                    }
                    conn.setRequestProperty("apikey", clientKey);

                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setDoOutput(true);

                    byte[] input = bodyJson.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(input, 0, input.length);
                    }

                    int statusCode = conn.getResponseCode();
                    InputStream is = (statusCode >= 200 && statusCode < 300)
                            ? conn.getInputStream()
                            : conn.getErrorStream();

                    StringBuilder responseSb = new StringBuilder();
                    if (is != null) {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                responseSb.append(line);
                            }
                        }
                    }
                    String respStr = responseSb.toString();

                    if (statusCode >= 200 && statusCode < 300) {
                        JSONObject respJson = new JSONObject(respStr);
                        String token = respJson.optString("access_token", "");
                        String refresh = respJson.optString("refresh_token", "");
                        long expires = respJson.optLong("expires_in", 3600);

                        JSONObject userObj = respJson.optJSONObject("user");
                        String userId = (userObj != null) ? userObj.optString("id", "") : respJson.optString("id", "");
                        String userEmail = (userObj != null) ? userObj.optString("email", "") : respJson.optString("email", "");

                        if (token.isEmpty() && isSignUp) {
                            postError(callback, new AuthError(
                                    AuthErrorType.EMAIL_CONFIRMATION_REQUIRED,
                                    "Sign up successful! Please check your email inbox to confirm your account before signing in.",
                                    statusCode
                            ));
                            return;
                        }

                        Session session = new Session(token, refresh, userId, userEmail, expires);
                        synchronized (SupabaseAuthService.this) {
                            currentSession = session;
                            isSupabaseAuthenticated = true;
                            if (appContext != null && !token.isEmpty()) {
                                try {
                                    SessionStore.getInstance(appContext).saveSession(session);
                                } catch (Exception ignored) {}
                            }
                        }
                        postSuccess(callback, session, isSignUp ? "Account created successfully!" : "Signed in successfully!");
                    } else {
                        AuthError error = parseErrorResponse(statusCode, respStr);
                        postError(callback, error);
                    }
                } catch (Exception e) {
                    postError(callback, new AuthError(
                            AuthErrorType.NETWORK_ERROR,
                            "Network connection failed: " + e.getClass().getSimpleName(),
                            0
                    ));
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        });
    }

    private AuthError parseErrorResponse(int statusCode, String responseBody) {
        String msg = "Authentication failed (HTTP " + statusCode + ")";
        AuthErrorType type = AuthErrorType.UNKNOWN_ERROR;

        try {
            JSONObject errJson = new JSONObject(responseBody);
            String desc = errJson.optString("error_description", "");
            String err = errJson.optString("error", "");
            String message = errJson.optString("msg", errJson.optString("message", ""));

            String combined = (desc + " " + err + " " + message).toLowerCase();
            if (combined.contains("invalid login credentials") || combined.contains("invalid grant")) {
                type = AuthErrorType.INVALID_CREDENTIALS;
                msg = "Invalid email or password.";
            } else if (combined.contains("api key") || combined.contains("unauthorized_missing_api_key") || (statusCode == 401 && combined.contains("unauthorized"))) {
                type = AuthErrorType.INVALID_CREDENTIALS;
                msg = "Authentication request rejected: missing or invalid API key.";
            } else if (combined.contains("email not confirmed")) {
                type = AuthErrorType.EMAIL_NOT_CONFIRMED;
                msg = "Please verify your email address before signing in.";
            } else if (statusCode == 429) {
                type = AuthErrorType.RATE_LIMITED;
                msg = "Too many requests. Please wait a moment and try again.";
            } else if (!message.isEmpty()) {
                msg = message;
            } else if (!desc.isEmpty()) {
                msg = desc;
            }
        } catch (Exception ignored) {}

        return new AuthError(type, msg, statusCode);
    }

    private void postSuccess(final AuthCallback callback, final Session session, final String message) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onSuccess(session, message);
                }
            });
        }
    }

    private void postError(final AuthCallback callback, final AuthError error) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onError(error);
                }
            });
        }
    }
}
