package com.yantracharya.anya;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * In-App OTA APK Auto-Updater via Rolling GitHub Releases.
 * Checks for new commits, downloads the latest debug APK with HTTP 302 redirect support,
 * and launches the Android PackageInstaller to update in-place while preserving KeyStore credentials.
 */
public class AppUpdateService {

    private static final String DEFAULT_REPO = "luckyraj45002-prog/Yantracharya";
    private static final String RELEASE_TAG = "latest-debug";
    private static final String APK_ASSET_NAME = "anya-debug.apk";

    private static volatile AppUpdateService instance;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean isChecking = false;
    private boolean isDownloading = false;

    private AppUpdateService() {}

    public static AppUpdateService getInstance() {
        if (instance == null) {
            synchronized (AppUpdateService.class) {
                if (instance == null) {
                    instance = new AppUpdateService();
                }
            }
        }
        return instance;
    }

    /**
     * Check for updates from GitHub Releases.
     *
     * @param activity       The calling Activity context.
     * @param userInitiated  True if triggered manually by button; false for silent startup check.
     */
    public void checkForUpdate(final Activity activity, final boolean userInitiated) {
        if (activity == null || isActivityUnavailable(activity)) return;

        if (isChecking || isDownloading) {
            if (userInitiated) {
                Toast.makeText(activity, isDownloading ? "Download in progress..." : "Checking for updates...", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        isChecking = true;
        if (userInitiated) {
            Toast.makeText(activity, "Checking for updates on GitHub...", Toast.LENGTH_SHORT).show();
        }

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String repo = BuildConfig.GITHUB_REPO != null && !BuildConfig.GITHUB_REPO.isEmpty()
                            ? BuildConfig.GITHUB_REPO : DEFAULT_REPO;
                    String apiUrl = "https://api.github.com/repos/" + repo + "/releases/tags/" + RELEASE_TAG;

                    URL url = new URL(apiUrl);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(15000);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "Anya-Android-Updater");

                    int status = conn.getResponseCode();
                    if (status != HttpURLConnection.HTTP_OK) {
                        conn.disconnect();
                        throw new IOException("HTTP " + status + " fetching release");
                    }

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    conn.disconnect();

                    JSONObject releaseJson = new JSONObject(sb.toString());
                    final String releaseName = releaseJson.optString("name", "");
                    final String releaseBody = releaseJson.optString("body", "");
                    final String remoteSha = extractCommitSha(releaseBody, releaseName);

                    final String downloadUrl = "https://github.com/" + repo + "/releases/download/"
                            + RELEASE_TAG + "/" + APK_ASSET_NAME;

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            isChecking = false;
                            if (isActivityUnavailable(activity)) return;

                            String currentSha = BuildConfig.GIT_COMMIT_SHA;
                            boolean isNewer = isNewerCommit(currentSha, remoteSha);

                            if (isNewer || (userInitiated && remoteSha != null)) {
                                showUpdateAvailableDialog(activity, currentSha, remoteSha, downloadUrl);
                            } else if (userInitiated) {
                                String versionMsg = currentSha != null && !currentSha.isEmpty() && !"unknown".equals(currentSha)
                                        ? "Anya is up to date (" + currentSha + ")"
                                        : "Anya is on the latest build";
                                Toast.makeText(activity, versionMsg, Toast.LENGTH_SHORT).show();
                            }
                        }
                    });

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            isChecking = false;
                            if (isActivityUnavailable(activity)) return;
                            if (userInitiated) {
                                Toast.makeText(activity, "Update check failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            }
        });
    }

    private boolean isNewerCommit(String currentSha, String remoteSha) {
        if (remoteSha == null || remoteSha.isEmpty()) return false;
        if (currentSha == null || currentSha.isEmpty() || "unknown".equalsIgnoreCase(currentSha)) {
            return true;
        }
        return !currentSha.equalsIgnoreCase(remoteSha);
    }

    private String extractCommitSha(String body, String name) {
        if (body != null) {
            Pattern p = Pattern.compile("commit:([a-fA-F0-9]{7,40})");
            Matcher m = p.matcher(body);
            if (m.find()) {
                return m.group(1).substring(0, 7);
            }
        }
        if (name != null) {
            Pattern p = Pattern.compile("\\(([a-fA-F0-9]{7,40})\\)");
            Matcher m = p.matcher(name);
            if (m.find()) {
                return m.group(1).substring(0, 7);
            }
        }
        if (body != null) {
            Pattern p = Pattern.compile("\\b([a-f0-9]{7})\\b");
            Matcher m = p.matcher(body);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }

    private void showUpdateAvailableDialog(final Activity activity, final String currentSha, final String remoteSha, final String downloadUrl) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Update Available");

        String displayCurrent = (currentSha != null && !currentSha.isEmpty()) ? currentSha : "local";
        String displayRemote = (remoteSha != null && !remoteSha.isEmpty()) ? remoteSha : "latest";

        String message = "A newer build is available on GitHub.\n\n"
                + "• Current commit: " + displayCurrent + "\n"
                + "• Latest commit:  " + displayRemote + "\n\n"
                + "Would you like to download and install this update now? Your active sessions and data will be preserved.";

        builder.setMessage(message);
        builder.setPositiveButton("Update Now", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                promptAndDownload(activity, downloadUrl);
            }
        });
        builder.setNegativeButton("Later", null);
        builder.show();
    }

    private void promptAndDownload(final Activity activity, final String downloadUrl) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(activity, "Please allow Anya to install updates from unknown sources", Toast.LENGTH_LONG).show();
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                    intent.setData(Uri.parse("package:" + activity.getPackageName()));
                    activity.startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(activity, "Unable to open install settings: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
                return;
            }
        }

        startDownload(activity, downloadUrl);
    }

    private void startDownload(final Activity activity, final String downloadUrl) {
        if (isDownloading) return;
        isDownloading = true;

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Downloading Update");
        builder.setCancelable(false);

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(activity, 20);
        layout.setPadding(pad, pad, pad, pad);

        final TextView statusText = new TextView(activity);
        statusText.setText("Connecting to GitHub release...");
        statusText.setTextColor(Theme.TEXT_SECONDARY);
        statusText.setTextSize(13f);
        layout.addView(statusText);

        final ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        progressBar.setIndeterminate(true);
        layout.addView(progressBar);

        builder.setView(layout);

        final boolean[] isCancelled = new boolean[]{false};
        builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                isCancelled[0] = true;
                isDownloading = false;
            }
        });

        final AlertDialog progressDialog = builder.create();
        progressDialog.show();

        executor.execute(new Runnable() {
            @Override
            public void run() {
                File targetApk = null;
                File tempApk = null;
                try {
                    File cacheDir = activity.getExternalCacheDir();
                    if (cacheDir == null) {
                        cacheDir = activity.getCacheDir();
                    }
                    File updatesDir = new File(cacheDir, "updates");
                    if (!updatesDir.exists()) {
                        updatesDir.mkdirs();
                    }

                    targetApk = new File(updatesDir, APK_ASSET_NAME);
                    tempApk = new File(updatesDir, APK_ASSET_NAME + ".tmp");
                    if (tempApk.exists()) tempApk.delete();

                    HttpURLConnection conn = openConnectionWithRedirects(downloadUrl);
                    final long contentLength = conn.getContentLength();

                    InputStream in = conn.getInputStream();
                    FileOutputStream out = new FileOutputStream(tempApk);
                    byte[] buffer = new byte[8192];
                    long downloaded = 0;
                    int read;

                    while ((read = in.read(buffer)) != -1) {
                        if (isCancelled[0]) {
                            in.close();
                            out.close();
                            conn.disconnect();
                            if (tempApk.exists()) tempApk.delete();
                            return;
                        }
                        out.write(buffer, 0, read);
                        downloaded += read;

                        if (contentLength > 0) {
                            final int percent = (int) ((downloaded * 100) / contentLength);
                            final long dlBytes = downloaded;
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (!isActivityUnavailable(activity) && progressDialog.isShowing()) {
                                        progressBar.setIndeterminate(false);
                                        progressBar.setMax(100);
                                        progressBar.setProgress(percent);
                                        statusText.setText("Downloading: " + percent + "% (" + (dlBytes / 1024 / 1024) + "MB)");
                                    }
                                }
                            });
                        }
                    }

                    out.flush();
                    out.close();
                    in.close();
                    conn.disconnect();

                    if (targetApk.exists()) targetApk.delete();
                    if (!tempApk.renameTo(targetApk)) {
                        throw new IOException("Failed to rename temporary APK file");
                    }

                    final File finalApk = targetApk;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            isDownloading = false;
                            if (progressDialog.isShowing()) progressDialog.dismiss();
                            if (!isActivityUnavailable(activity)) {
                                triggerInstall(activity, finalApk);
                            }
                        }
                    });

                } catch (final Exception e) {
                    if (tempApk != null && tempApk.exists()) tempApk.delete();
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            isDownloading = false;
                            if (progressDialog.isShowing()) progressDialog.dismiss();
                            if (!isActivityUnavailable(activity)) {
                                Toast.makeText(activity, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            }
        });
    }

    private HttpURLConnection openConnectionWithRedirects(String initialUrl) throws IOException {
        String currentUrl = initialUrl;
        int redirects = 0;
        while (redirects < 10) {
            URL url = new URL(currentUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setRequestProperty("User-Agent", "Anya-Android-Updater");
            conn.setInstanceFollowRedirects(false);

            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307
                    || status == 308) {
                String newUrl = conn.getHeaderField("Location");
                conn.disconnect();
                if (newUrl == null) {
                    throw new IOException("Redirect missing Location header");
                }
                currentUrl = newUrl;
                redirects++;
                continue;
            }
            if (status != HttpURLConnection.HTTP_OK) {
                conn.disconnect();
                throw new IOException("HTTP error: " + status);
            }
            return conn;
        }
        throw new IOException("Too many redirects: " + redirects);
    }

    private void triggerInstall(Activity activity, File apkFile) {
        try {
            Uri apkUri = ApkFileProvider.getUriForFile(activity, apkFile);
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            installIntent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(installIntent);
        } catch (Exception e) {
            Toast.makeText(activity, "Failed to launch installer: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean isActivityUnavailable(Activity activity) {
        return activity == null
                || activity.isFinishing()
                || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed());
    }
}
