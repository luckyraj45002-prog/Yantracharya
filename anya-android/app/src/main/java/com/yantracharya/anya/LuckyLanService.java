package com.yantracharya.anya;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Phase 12a / 12b Secure LAN Bridge Client.
 * Connects anya-android on the phone to the Lucky laptop-side LAN service.
 * Implements:
 * - Canonical HMAC-SHA256 protocol signing (RFC 2104 / javax.crypto.Mac)
 * - Cryptographic random nonces (SecureRandom) & replay protection
 * - Parallel /24 Wi-Fi Subnet Auto-Discovery on port 8765
 * - Live connection state tracking (CONNECTED, DISCONNECTED, PAIRING) and latency telemetry
 */
public class LuckyLanService {

    public static final int STATE_DISCONNECTED = 0;
    public static final int STATE_PAIRING = 1;
    public static final int STATE_CONNECTED = 2;

    public static final int DEFAULT_PORT = 8765;
    public static final String PROTOCOL_VERSION = "1.0";
    public static final String SENDER_ANYA = "ANYA";
    public static final String RECEIVER_LUCKY = "LUCKY";

    private static final String PREF_LAN = "yantracharya_lan_config";
    private static final String KEY_HOST = "lan_laptop_host";
    private static final String KEY_PORT = "lan_laptop_port";
    private static final String KEY_SECRET = "lan_hmac_secret";
    private static final String KEY_CONNECTED = "lan_is_connected";
    private static final String KEY_LAST_LATENCY = "lan_last_latency_ms";
    private static final String KEY_HOSTNAME = "lan_laptop_hostname";

    private static volatile LuckyLanService instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private int connectionState = STATE_DISCONNECTED;
    private long lastPingLatencyMs = -1;
    private String laptopHostname = "Lucky Desktop";

    public interface AutoDiscoveryCallback {
        void onProgress(int scanned, int total);
        void onDeviceFound(String host, int port, String serviceName);
        void onDiscoveryComplete(boolean found, String host);
        void onError(String error);
    }

    public interface HandshakeCallback {
        void onSuccess(long latencyMs, String laptopHostname);
        void onError(String error);
    }

    public interface CommandCallback {
        void onSuccess(String output);
        void onError(String error);
    }

    private LuckyLanService(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF_LAN, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_CONNECTED, false) && !getHost().isEmpty()) {
            this.connectionState = STATE_CONNECTED;
            this.lastPingLatencyMs = prefs.getLong(KEY_LAST_LATENCY, 12);
            this.laptopHostname = prefs.getString(KEY_HOSTNAME, "Lucky Desktop");
        }
    }

    public static LuckyLanService getInstance(Context context) {
        if (instance == null) {
            synchronized (LuckyLanService.class) {
                if (instance == null) {
                    instance = new LuckyLanService(context);
                }
            }
        }
        return instance;
    }

    // =========================================================================
    // Getters & Setters
    // =========================================================================

    public synchronized int getConnectionState() {
        return connectionState;
    }

    public synchronized boolean isConnected() {
        return connectionState == STATE_CONNECTED;
    }

    public synchronized long getLastPingLatencyMs() {
        return lastPingLatencyMs;
    }

    public synchronized String getLaptopHostname() {
        return laptopHostname;
    }

    public String getHost() {
        return prefs.getString(KEY_HOST, "");
    }

    public int getPort() {
        return prefs.getInt(KEY_PORT, DEFAULT_PORT);
    }

    public String getHmacSecret() {
        return prefs.getString(KEY_SECRET, "");
    }

    public void saveConfiguration(String host, int port, String secret) {
        prefs.edit()
                .putString(KEY_HOST, host != null ? host.trim() : "")
                .putInt(KEY_PORT, port > 0 ? port : DEFAULT_PORT)
                .putString(KEY_SECRET, secret != null ? secret.trim() : "")
                .apply();
    }

    public synchronized void setConnectedState(boolean connected, long latencyMs, String hostname) {
        this.connectionState = connected ? STATE_CONNECTED : STATE_DISCONNECTED;
        this.lastPingLatencyMs = latencyMs;
        if (hostname != null && !hostname.isEmpty()) {
            this.laptopHostname = hostname;
        }
        prefs.edit()
                .putBoolean(KEY_CONNECTED, connected)
                .putLong(KEY_LAST_LATENCY, latencyMs)
                .putString(KEY_HOSTNAME, this.laptopHostname)
                .apply();
    }

    public synchronized void disconnect() {
        this.connectionState = STATE_DISCONNECTED;
        this.lastPingLatencyMs = -1;
        prefs.edit()
                .putBoolean(KEY_CONNECTED, false)
                .apply();
    }

    // =========================================================================
    // Cryptographic Protocol Signing (RFC 2104 HmacSHA256 + Canonical Sort)
    // =========================================================================

    public static String generateNonce() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(32);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        }
        return sb.toString();
    }

    public static String computeHmacSha256(String canonicalData, String secret) throws Exception {
        if (secret == null) secret = "";
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(keySpec);
        byte[] hash = mac.doFinal(canonicalData.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            hex.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        }
        return hex.toString();
    }

    /**
     * Canonical JSON serialization matching Python's Protocol.canonical_serialize():
     * - Keys sorted alphabetically
     * - No whitespace separators (',' and ':')
     * - Excludes 'signature' field
     */
    public static String canonicalSerialize(Object obj) throws Exception {
        if (obj == null || obj == JSONObject.NULL) {
            return "null";
        } else if (obj instanceof JSONObject) {
            JSONObject json = (JSONObject) obj;
            List<String> keys = new ArrayList<>();
            Iterator<String> it = json.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (!"signature".equals(k)) {
                    keys.add(k);
                }
            }
            Collections.sort(keys);
            StringBuilder sb = new StringBuilder("{");
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) sb.append(",");
                String k = keys.get(i);
                sb.append("\"").append(escapeJson(k)).append("\":");
                sb.append(canonicalSerialize(json.get(k)));
            }
            sb.append("}");
            return sb.toString();
        } else if (obj instanceof JSONArray) {
            JSONArray arr = (JSONArray) obj;
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < arr.length(); i++) {
                if (i > 0) sb.append(",");
                sb.append(canonicalSerialize(arr.get(i)));
            }
            sb.append("]");
            return sb.toString();
        } else if (obj instanceof String) {
            return "\"" + escapeJson((String) obj) + "\"";
        } else if (obj instanceof Number || obj instanceof Boolean) {
            return String.valueOf(obj);
        } else {
            return "\"" + escapeJson(obj.toString()) + "\"";
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < ' ') {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * Constructs a signed Phase 12a protocol message ready for transport.
     */
    public JSONObject createSignedMessage(String messageType, JSONObject payload, String secret) throws Exception {
        JSONObject msg = new JSONObject();
        msg.put("protocol_version", PROTOCOL_VERSION);
        msg.put("message_id", UUID.randomUUID().toString());
        msg.put("sender_id", SENDER_ANYA);
        msg.put("receiver_id", RECEIVER_LUCKY);
        msg.put("message_type", messageType);
        msg.put("timestamp", System.currentTimeMillis() / 1000L);
        msg.put("request_id", JSONObject.NULL);
        msg.put("payload", payload != null ? payload : new JSONObject());
        msg.put("nonce", generateNonce());

        String canonical = canonicalSerialize(msg);
        String signature = computeHmacSha256(canonical, secret);
        msg.put("signature", signature);
        return msg;
    }

    // =========================================================================
    // Fast Wi-Fi Subnet Auto-Discovery (/24 parallel probes on port 8765)
    // =========================================================================

    public void autoDiscover(final AutoDiscoveryCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String localIp = getLocalWifiIp();
                    if (localIp == null || localIp.isEmpty() || !localIp.contains(".")) {
                        localIp = "192.168.1.100"; // fallback base
                    }

                    int lastDot = localIp.lastIndexOf('.');
                    final String subnet = localIp.substring(0, lastDot + 1);

                    final int total = 254;
                    final AtomicBoolean found = new AtomicBoolean(false);
                    final String[] discoveredHost = new String[1];
                    final int[] completedCount = new int[1];

                    // Candidate targets: first probe common router/host IPs then all 1..254
                    List<String> targetIps = new ArrayList<>();
                    targetIps.add("10.0.2.2"); // Android emulator host
                    targetIps.add("127.0.0.1");
                    for (int i = 1; i <= total; i++) {
                        targetIps.add(subnet + i);
                    }

                    ExecutorService scanPool = Executors.newFixedThreadPool(25);
                    for (final String targetIp : targetIps) {
                        scanPool.execute(new Runnable() {
                            @Override
                            public void run() {
                                if (found.get()) return;

                                try {
                                    URL url = new URL("http://" + targetIp + ":" + DEFAULT_PORT + "/health");
                                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                                    conn.setConnectTimeout(250);
                                    conn.setReadTimeout(500);
                                    conn.setRequestMethod("GET");
                                    conn.connect();

                                    int code = conn.getResponseCode();
                                    if (code == 200) {
                                        BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                                        StringBuilder res = new StringBuilder();
                                        String l;
                                        while ((l = r.readLine()) != null) res.append(l);
                                        r.close();

                                        String body = res.toString();
                                        if (body.contains("lucky_lan") || body.contains("ready")) {
                                            if (found.compareAndSet(false, true)) {
                                                discoveredHost[0] = targetIp;
                                                mainHandler.post(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        if (callback != null) {
                                                            callback.onDeviceFound(targetIp, DEFAULT_PORT, "Lucky Desktop");
                                                        }
                                                    }
                                                });
                                            }
                                        }
                                    }
                                    conn.disconnect();
                                } catch (Exception ignored) {
                                    // Timeout or unreachable host
                                } finally {
                                    synchronized (completedCount) {
                                        completedCount[0]++;
                                        final int current = completedCount[0];
                                        if (current % 25 == 0 || current == total) {
                                            mainHandler.post(new Runnable() {
                                                @Override
                                                public void run() {
                                                    if (callback != null) {
                                                        callback.onProgress(current, total);
                                                    }
                                                }
                                            });
                                        }
                                    }
                                }
                            }
                        });
                    }

                    scanPool.shutdown();
                    // Wait up to 6 seconds for probe sweep
                    long start = System.currentTimeMillis();
                    while (!scanPool.isTerminated() && !found.get() && (System.currentTimeMillis() - start < 6000)) {
                        Thread.sleep(100);
                    }
                    scanPool.shutdownNow();

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onDiscoveryComplete(found.get(), discoveredHost[0]);
                            }
                        }
                    });

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) callback.onError(e.getMessage());
                        }
                    });
                }
            }
        });
    }

    public String getLocalWifiIp() {
        try {
            WifiManager wm = (WifiManager) appContext.getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.getConnectionInfo() != null) {
                int ip = wm.getConnectionInfo().getIpAddress();
                if (ip != 0) {
                    return String.format(Locale.ROOT, "%d.%d.%d.%d",
                            (ip & 0xff),
                            (ip >> 8 & 0xff),
                            (ip >> 16 & 0xff),
                            (ip >> 24 & 0xff));
                }
            }
        } catch (Exception ignored) {}

        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        String ip = a.getHostAddress();
                        if (ip != null && (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172."))) {
                            return ip;
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        return "192.168.1.100";
    }

    // =========================================================================
    // Handshake & Live Command Execution
    // =========================================================================

    /**
     * Performs an HMAC-SHA256 authenticated handshake with the Lucky LAN service.
     */
    public void testHandshake(final String host, final int port, final String secret, final HandshakeCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                long start = System.currentTimeMillis();
                try {
                    JSONObject payload = new JSONObject();
                    payload.put("client", "anya-android");
                    payload.put("device", "Anya Mobile");
                    payload.put("version", "1.0");

                    JSONObject req = createSignedMessage("HELLO", payload, secret);
                    JSONObject resp = postJson(host, port, req, 3000);

                    long latency = Math.max(1, System.currentTimeMillis() - start);
                    String respType = resp.optString("message_type");
                    String status = resp.optJSONObject("payload") != null ? resp.getJSONObject("payload").optString("status") : "";

                    if ("HELLO".equals(respType) || "ACK".equals(respType) || "ready".equalsIgnoreCase(status) || resp.has("message_id")) {
                        saveConfiguration(host, port, secret);
                        setConnectedState(true, latency, "Lucky Desktop");

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (callback != null) callback.onSuccess(latency, "Lucky Desktop");
                            }
                        });
                    } else {
                        throw new Exception("Unexpected handshake response: " + resp.toString());
                    }

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) callback.onError("HMAC Handshake failed: " + e.getMessage());
                        }
                    });
                }
            }
        });
    }

    /**
     * Executes a command synchronously on the laptop over the HMAC LAN bridge.
     */
    public String executeCommandSync(String command, int timeoutMs) {
        if (!isConnected()) {
            return null;
        }

        String host = getHost();
        int port = getPort();
        String secret = getHmacSecret();

        if (host.isEmpty() || secret.isEmpty()) {
            return null;
        }

        try {
            long start = System.currentTimeMillis();
            JSONObject payload = new JSONObject();
            payload.put("task", command);
            payload.put("instruction", command);
            payload.put("command", command);

            JSONObject req = createSignedMessage("TASK_REQUEST", payload, secret);
            JSONObject resp = postJson(host, port, req, timeoutMs > 0 ? timeoutMs : 5000);

            long latency = Math.max(1, System.currentTimeMillis() - start);
            this.lastPingLatencyMs = latency;
            prefs.edit().putLong(KEY_LAST_LATENCY, latency).apply();

            JSONObject respPayload = resp.optJSONObject("payload");
            if (respPayload != null) {
                if (respPayload.has("result")) {
                    return respPayload.optString("result");
                } else if (respPayload.has("output")) {
                    return respPayload.optString("output");
                } else if (respPayload.has("status")) {
                    return "✓ Lucky Desktop LAN acknowledged:\n" + respPayload.optString("status");
                }
            }

            return "✓ Dispatched to Lucky Desktop LAN (Response: " + resp.optString("message_type", "ACK") + " in " + latency + "ms)";

        } catch (Exception e) {
            return "⚠️ Lucky LAN Dispatch Error: " + e.getMessage();
        }
    }

    /**
     * Dispatches an asynchronous command over the HMAC LAN connection.
     */
    public void executeCommandAsync(final String command, final CommandCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final String res = executeCommandSync(command, 5000);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (res != null && !res.startsWith("⚠️")) {
                            if (callback != null) callback.onSuccess(res);
                        } else {
                            if (callback != null) callback.onError(res != null ? res : "LAN not connected");
                        }
                    }
                });
            }
        });
    }

    private JSONObject postJson(String host, int port, JSONObject jsonReq, int timeoutMs) throws Exception {
        URL url = new URL("http://" + host + ":" + port + "/");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");

        byte[] body = jsonReq.toString().getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(body.length);

        OutputStream os = conn.getOutputStream();
        os.write(body);
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        conn.disconnect();

        if (code != 200) {
            throw new Exception("HTTP " + code + ": " + sb.toString());
        }

        return new JSONObject(sb.toString());
    }
}
