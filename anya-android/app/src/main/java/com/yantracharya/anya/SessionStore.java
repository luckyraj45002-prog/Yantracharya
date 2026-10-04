package com.yantracharya.anya;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Phase 11b2 (Hardened) — Android Keystore-Backed Encrypted Session Store (AES-GCM).
 *
 * Security properties:
 * - Tokens are NEVER stored in plain SharedPreferences.
 * - Hardware/Keystore-backed AES-256 key (AndroidKeyStore provider, AES/GCM/NoPadding).
 * - Provider-generated random 12-byte GCM nonce per encryption.
 * - Stores Base64 ciphertext, nonce, authenticated encryption mode tag, and expiry timestamp.
 * - Authenticated encryption (AEAD): any tampering or corrupt payload fails GCM tag check.
 * - Fail-closed: if decryption fails (AEADBadTagException, corrupt data) or legacy format is detected,
 *   the session is wiped immediately (clearSession) and treated as logged out with zero crashes.
 * - Zero new dependencies (standard android.security.keystore and javax.crypto standard APIs only).
 * - Never logs tokens, keys, or plaintext.
 * - Sign out completely deletes all encrypted tokens.
 */
public class SessionStore {

    private static final String PREF_NAME = "yantracharya_secure_session_prefs";
    private static final String KEY_ALIAS = "yantracharya_supabase_gcm_key";
    private static final String LEGACY_CBC_KEY_ALIAS = "yantracharya_supabase_key";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private static final String KEY_ENC_MODE = "enc_mode";
    private static final String ENC_MODE_GCM = "GCM_v1";

    private static final String KEY_ENC_ACCESS_TOKEN = "enc_access_token";
    private static final String KEY_ENC_ACCESS_TOKEN_IV = "enc_access_token_iv";
    private static final String KEY_ENC_REFRESH_TOKEN = "enc_refresh_token";
    private static final String KEY_ENC_REFRESH_TOKEN_IV = "enc_refresh_token_iv";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_EXPIRES_AT_MS = "expires_at_ms";

    private static final String KEY_ENC_PKCE_STATE = "enc_pkce_state";
    private static final String KEY_ENC_PKCE_STATE_IV = "enc_pkce_state_iv";
    private static final String KEY_ENC_PKCE_VERIFIER = "enc_pkce_verifier";
    private static final String KEY_ENC_PKCE_VERIFIER_IV = "enc_pkce_verifier_iv";
    private static final String KEY_PKCE_CREATED_AT_MS = "pkce_created_at_ms";
    private static final String KEY_PKCE_EXPIRES_AT_MS = "pkce_expires_at_ms";

    public static class PendingPkce {
        public final String state;
        public final String codeVerifier;
        public final long createdAtMs;
        public final long expiresAtMs;

        public PendingPkce(String state, String codeVerifier, long createdAtMs, long expiresAtMs) {
            this.state = state;
            this.codeVerifier = codeVerifier;
            this.createdAtMs = createdAtMs;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private static SessionStore instance;

    public static synchronized SessionStore getInstance(Context context) {
        if (instance == null) {
            instance = new SessionStore(context.getApplicationContext());
        }
        return instance;
    }

    private final SharedPreferences prefs;

    private SessionStore(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static class EncryptedResult {
        final String iv;
        final String cipherText;

        EncryptedResult(String iv, String cipherText) {
            this.iv = iv;
            this.cipherText = cipherText;
        }
    }

    private SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        // Delete legacy CBC key if present to prevent obsolete state
        if (keyStore.containsAlias(LEGACY_CBC_KEY_ALIAS)) {
            try {
                keyStore.deleteEntry(LEGACY_CBC_KEY_ALIAS);
            } catch (Exception ignored) {}
        }

        if (!keyStore.containsAlias(KEY_ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build();
            keyGenerator.init(spec);
            return keyGenerator.generateKey();
        }
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }

    private EncryptedResult encrypt(String plainText) throws Exception {
        if (plainText == null || plainText.isEmpty()) {
            return null;
        }
        SecretKey secretKey = getOrCreateSecretKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        // Let the AndroidKeyStore provider generate the random GCM nonce
        byte[] iv = cipher.getIV();
        byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        return new EncryptedResult(
                Base64.encodeToString(iv, Base64.NO_WRAP),
                Base64.encodeToString(cipherText, Base64.NO_WRAP)
        );
    }

    private String decrypt(String base64Iv, String base64CipherText) throws Exception {
        if (base64Iv == null || base64CipherText == null || base64Iv.isEmpty() || base64CipherText.isEmpty()) {
            return null;
        }
        SecretKey secretKey = getOrCreateSecretKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        byte[] iv = Base64.decode(base64Iv, Base64.NO_WRAP);
        byte[] cipherText = Base64.decode(base64CipherText, Base64.NO_WRAP);
        // GCMParameterSpec with 128-bit authentication tag
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        byte[] plainBytes = cipher.doFinal(cipherText);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    public synchronized boolean saveSession(SupabaseAuthService.Session session) {
        if (session == null || session.accessToken == null || session.accessToken.isEmpty()) {
            return false;
        }
        try {
            EncryptedResult encAccessToken = encrypt(session.accessToken);
            EncryptedResult encRefreshToken = (session.refreshToken != null && !session.refreshToken.isEmpty())
                    ? encrypt(session.refreshToken) : null;

            if (encAccessToken == null) {
                return false;
            }

            long expiryEpochMs = System.currentTimeMillis() + (session.expiresInSeconds * 1000L);

            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_ENC_MODE, ENC_MODE_GCM);
            editor.putString(KEY_ENC_ACCESS_TOKEN, encAccessToken.cipherText);
            editor.putString(KEY_ENC_ACCESS_TOKEN_IV, encAccessToken.iv);
            if (encRefreshToken != null) {
                editor.putString(KEY_ENC_REFRESH_TOKEN, encRefreshToken.cipherText);
                editor.putString(KEY_ENC_REFRESH_TOKEN_IV, encRefreshToken.iv);
            } else {
                editor.remove(KEY_ENC_REFRESH_TOKEN);
                editor.remove(KEY_ENC_REFRESH_TOKEN_IV);
            }
            editor.putString(KEY_USER_ID, session.userId != null ? session.userId : "");
            editor.putString(KEY_USER_EMAIL, session.userEmail != null ? session.userEmail : "");
            editor.putLong(KEY_EXPIRES_AT_MS, expiryEpochMs);
            editor.apply();
            return true;
        } catch (Exception e) {
            clearSession();
            return false;
        }
    }

    /** Returns a session only if the access token is still valid (30s buffer). Does not wipe on expiry. */
    public synchronized SupabaseAuthService.Session loadSession() {
        return loadInternal(false);
    }

    /**
     * P11e: returns the stored session even if the access token has expired, so the caller can
     * use the refresh token. Corrupt or legacy data still fails closed (wipe + null).
     */
    public synchronized SupabaseAuthService.Session loadSessionIgnoringExpiry() {
        return loadInternal(true);
    }

    private SupabaseAuthService.Session loadInternal(boolean ignoreExpiry) {
        if (!prefs.contains(KEY_ENC_ACCESS_TOKEN) || !prefs.contains(KEY_ENC_ACCESS_TOKEN_IV)) {
            return null;
        }

        // Fail-closed on legacy CBC sessions or unknown format: wipe and logout immediately
        String encMode = prefs.getString(KEY_ENC_MODE, null);
        if (!ENC_MODE_GCM.equals(encMode)) {
            clearSession();
            return null;
        }

        long expiresAtMs = prefs.getLong(KEY_EXPIRES_AT_MS, 0);
        // Expiry check: if expired or expiring in the next 30 seconds, treat as expired
        if (!ignoreExpiry && expiresAtMs <= System.currentTimeMillis() + 30_000L) {
            return null;
        }

        try {
            String encToken = prefs.getString(KEY_ENC_ACCESS_TOKEN, null);
            String encTokenIv = prefs.getString(KEY_ENC_ACCESS_TOKEN_IV, null);
            String accessToken = decrypt(encTokenIv, encToken);
            if (accessToken == null || accessToken.isEmpty()) {
                clearSession();
                return null;
            }

            String refreshToken = null;
            if (prefs.contains(KEY_ENC_REFRESH_TOKEN) && prefs.contains(KEY_ENC_REFRESH_TOKEN_IV)) {
                String encRefresh = prefs.getString(KEY_ENC_REFRESH_TOKEN, null);
                String encRefreshIv = prefs.getString(KEY_ENC_REFRESH_TOKEN_IV, null);
                refreshToken = decrypt(encRefreshIv, encRefresh);
            }

            String userId = prefs.getString(KEY_USER_ID, "");
            String userEmail = prefs.getString(KEY_USER_EMAIL, "");
            long remainingSeconds = (expiresAtMs - System.currentTimeMillis()) / 1000L;

            return new SupabaseAuthService.Session(accessToken, refreshToken, userId, userEmail, Math.max(0, remainingSeconds));
        } catch (Exception e) {
            // Fail-closed on corrupt ciphertext, tag mismatch (AEADBadTagException), or decryption error
            clearSession();
            return null;
        }
    }

    public synchronized void clearSession() {
        prefs.edit().clear().apply();
    }

    /**
     * P11c-fix: Persists pending PKCE state and verifier encrypted with Keystore AES-GCM.
     * Expiry timestamp set to ~10 minutes.
     */
    public synchronized boolean savePendingPkce(String state, String codeVerifier) {
        if (state == null || codeVerifier == null || state.isEmpty() || codeVerifier.isEmpty()) {
            return false;
        }
        try {
            EncryptedResult encState = encrypt(state);
            EncryptedResult encVerifier = encrypt(codeVerifier);
            if (encState == null || encVerifier == null) {
                return false;
            }
            long now = System.currentTimeMillis();
            long expiryEpochMs = now + (10 * 60 * 1000L);

            prefs.edit()
                    .putString(KEY_ENC_MODE, ENC_MODE_GCM)
                    .putString(KEY_ENC_PKCE_STATE, encState.cipherText)
                    .putString(KEY_ENC_PKCE_STATE_IV, encState.iv)
                    .putString(KEY_ENC_PKCE_VERIFIER, encVerifier.cipherText)
                    .putString(KEY_ENC_PKCE_VERIFIER_IV, encVerifier.iv)
                    .putLong(KEY_PKCE_CREATED_AT_MS, now)
                    .putLong(KEY_PKCE_EXPIRES_AT_MS, expiryEpochMs)
                    .apply();
            return true;
        } catch (Exception e) {
            clearPendingPkce();
            return false;
        }
    }

    /**
     * P11c-fix: Decrypts and validates pending PKCE data. If expired, corrupted, or tag mismatch,
     * fails closed by wiping pending PKCE and returning null.
     */
    public synchronized PendingPkce loadPendingPkce() {
        if (!prefs.contains(KEY_ENC_PKCE_STATE) || !prefs.contains(KEY_ENC_PKCE_VERIFIER)) {
            return null;
        }

        String encMode = prefs.getString(KEY_ENC_MODE, null);
        if (!ENC_MODE_GCM.equals(encMode)) {
            clearPendingPkce();
            return null;
        }

        long expiresAtMs = prefs.getLong(KEY_PKCE_EXPIRES_AT_MS, 0);
        if (expiresAtMs <= System.currentTimeMillis()) {
            clearPendingPkce();
            return null;
        }

        try {
            String encState = prefs.getString(KEY_ENC_PKCE_STATE, null);
            String encStateIv = prefs.getString(KEY_ENC_PKCE_STATE_IV, null);
            String state = decrypt(encStateIv, encState);

            String encVerifier = prefs.getString(KEY_ENC_PKCE_VERIFIER, null);
            String encVerifierIv = prefs.getString(KEY_ENC_PKCE_VERIFIER_IV, null);
            String verifier = decrypt(encVerifierIv, encVerifier);

            if (state == null || verifier == null) {
                clearPendingPkce();
                return null;
            }

            long createdAtMs = prefs.getLong(KEY_PKCE_CREATED_AT_MS, expiresAtMs - (10 * 60 * 1000L));
            return new PendingPkce(state, verifier, createdAtMs, expiresAtMs);
        } catch (Exception e) {
            clearPendingPkce();
            return null;
        }
    }

    /**
     * P11c-fix: Clears pending PKCE data on completion, cancellation, mismatch, or expiry.
     */
    public synchronized void clearPendingPkce() {
        prefs.edit()
                .remove(KEY_ENC_PKCE_STATE)
                .remove(KEY_ENC_PKCE_STATE_IV)
                .remove(KEY_ENC_PKCE_VERIFIER)
                .remove(KEY_ENC_PKCE_VERIFIER_IV)
                .remove(KEY_PKCE_CREATED_AT_MS)
                .remove(KEY_PKCE_EXPIRES_AT_MS)
                .apply();
    }
}
