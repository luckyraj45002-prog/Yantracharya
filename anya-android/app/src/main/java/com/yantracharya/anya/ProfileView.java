package com.yantracharya.anya;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Area 10, 12, 13: Profile / Settings & Connection Status matching design/mockups/app-shell-v1.png
 */
public class ProfileView extends LinearLayout {

    public interface OnProfileActionListener {
        void onSignOut();
        void onOpenComplianceReview(int initialStep);
    }

    private final LocalStorage storage;
    private final OnProfileActionListener listener;

    public ProfileView(Context context, LocalStorage storage, OnProfileActionListener listener) {
        super(context);
        this.storage = storage;
        this.listener = listener;
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int pad = Theme.dpToPx(getContext(), 18);
        setPadding(pad, pad, pad, 0);

        // Header
        TextView title = new TextView(getContext());
        title.setText("Profile");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));
        addView(title);

        ScrollView scrollView = new ScrollView(getContext());
        scrollView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scrollView.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 80));

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(VERTICAL);

        // 1. User Info Card
        LinearLayout userCard = new LinearLayout(getContext());
        userCard.setOrientation(HORIZONTAL);
        userCard.setGravity(Gravity.CENTER_VERTICAL);
        userCard.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 16), 1));
        userCard.setPadding(Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 16));

        boolean isSupabase = "SUPABASE".equalsIgnoreCase(storage.getAuthProvider());
        String email = storage.getUserEmail();
        String name = storage.getUserName();
        if (isSupabase && (name == null || name.isEmpty() || "Lucky Raj".equals(name))) {
            if (email != null && email.contains("@")) {
                name = email.substring(0, email.indexOf('@'));
            }
        }
        String initials = "LR";
        if (name != null && !name.isEmpty()) {
            initials = name.length() >= 2 ? name.substring(0, 2).toUpperCase() : name.toUpperCase();
        }

        TextView avatar = new TextView(getContext());
        avatar.setText(initials);
        avatar.setTextColor(Theme.TEXT_PRIMARY);
        avatar.setTextSize(16f);
        avatar.setTypeface(Typeface.DEFAULT_BOLD);
        avatar.setGravity(Gravity.CENTER);
        int avSize = Theme.dpToPx(getContext(), 46);
        avatar.setLayoutParams(new LayoutParams(avSize, avSize));
        avatar.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.ACCENT_LUCKY, avSize / 2f, 2));
        userCard.addView(avatar);

        LinearLayout userTexts = new LinearLayout(getContext());
        userTexts.setOrientation(VERTICAL);
        userTexts.setPadding(Theme.dpToPx(getContext(), 14), 0, 0, 0);

        TextView nameTv = new TextView(getContext());
        nameTv.setText(name != null && !name.isEmpty() ? name : "User");
        nameTv.setTextColor(Theme.TEXT_PRIMARY);
        nameTv.setTextSize(16f);
        nameTv.setTypeface(Typeface.DEFAULT_BOLD);

        TextView emailTv = new TextView(getContext());
        emailTv.setText(email != null && !email.isEmpty() ? email : "No email linked");
        emailTv.setTextColor(Theme.TEXT_SECONDARY);
        emailTv.setTextSize(12f);

        userTexts.addView(nameTv);
        userTexts.addView(emailTv);
        userCard.addView(userTexts);
        content.addView(userCard);

        // 2. Auth Session Status (Area 13 mockup)
        LinearLayout sessionGroup = new LinearLayout(getContext());
        sessionGroup.setOrientation(VERTICAL);
        sessionGroup.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 14), 1));
        sessionGroup.setPadding(Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8));
        LayoutParams sessParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        sessParams.topMargin = Theme.dpToPx(getContext(), 16);
        sessionGroup.setLayoutParams(sessParams);

        sessionGroup.addView(createSettingRow("G   Google Account", "Unlinked (P11c Queued)", false));
        sessionGroup.addView(createSettingDivider());

        String providerBadge = isSupabase ? "● SUPABASE (Live session)" : "● Demo Mode";
        sessionGroup.addView(createSettingRow("⚡  Auth Provider", providerBadge, true));
        sessionGroup.addView(createSettingDivider());

        String sessionStatusText;
        boolean isStatusActive;
        if (isSupabase) {
            SupabaseAuthService.Session session = SessionStore.getInstance(getContext()).loadSession();
            if (session != null) {
                sessionStatusText = "Signed in (" + formatRemainingTime(session.expiresInSeconds) + ")";
                isStatusActive = true;
            } else {
                sessionStatusText = "Not signed in";
                isStatusActive = false;
            }
        } else {
            sessionStatusText = "Signed in (Local demo)";
            isStatusActive = true;
        }
        sessionGroup.addView(createSettingRow("🔒  Session Status", sessionStatusText, isStatusActive));
        content.addView(sessionGroup);

        // 3. Device / Connection Status (Phase 12a/12b LAN Bridge)
        final LuckyLanService lan = LuckyLanService.getInstance(getContext());
        final boolean isLanConnected = lan.isConnected();

        TextView connHeader = new TextView(getContext());
        connHeader.setText(isLanConnected ? "Device Status (● Connected - LAN HMAC Verified)" : "Device Status (Tap to Pair over Wi-Fi LAN)");
        connHeader.setTextColor(isLanConnected ? Theme.STATUS_GREEN : Theme.TEXT_SECONDARY);
        connHeader.setTextSize(13f);
        connHeader.setTypeface(Typeface.DEFAULT_BOLD);
        connHeader.setPadding(0, Theme.dpToPx(getContext(), 20), 0, Theme.dpToPx(getContext(), 8));
        content.addView(connHeader);

        LinearLayout deviceGroup = new LinearLayout(getContext());
        deviceGroup.setOrientation(VERTICAL);
        deviceGroup.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 18));
        deviceGroup.setPadding(Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8));
        ClayStyle.applyClaySpringTouch(deviceGroup);
        deviceGroup.setClickable(true);
        deviceGroup.setFocusable(true);

        String luckyStatus = isLanConnected
                ? "● Connected (" + lan.getHost() + ":" + lan.getPort() + " · " + lan.getLastPingLatencyMs() + "ms)"
                : "○ Tap to Pair over Wi-Fi LAN";
        int luckyColor = isLanConnected ? Theme.STATUS_GREEN : Theme.STATUS_AMBER;
        deviceGroup.addView(createDeviceRow("💻  Lucky (Desktop)", luckyStatus, luckyColor));
        deviceGroup.addView(createSettingDivider());

        String anyaStatus = "● Active (" + lan.getLocalWifiIp() + ")";
        deviceGroup.addView(createDeviceRow("📱  Anya (Phone)", anyaStatus, Theme.STATUS_GREEN));

        deviceGroup.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                showLuckyLanPairingDialog();
            }
        });
        content.addView(deviceGroup);

        // 4. Settings menu items
        LinearLayout settingsGroup = new LinearLayout(getContext());
        settingsGroup.setOrientation(VERTICAL);
        settingsGroup.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 14), 1));
        settingsGroup.setPadding(Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 8));
        LayoutParams setParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        setParams.topMargin = Theme.dpToPx(getContext(), 16);
        settingsGroup.setLayoutParams(setParams);
        settingsGroup.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 18));

        settingsGroup.addView(createComplianceRow("📜  Terms & Privacy Policy", "Data Sovereign", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onOpenComplianceReview(1);
            }
        }));
        settingsGroup.addView(createSettingDivider());
        settingsGroup.addView(createComplianceRow("🛡️  Security Architecture", "AES-256-GCM", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onOpenComplianceReview(2);
            }
        }));
        settingsGroup.addView(createSettingDivider());
        boolean hasConsent = getContext().getSharedPreferences(ComplianceFlowView.PREF_COMPLIANCE, Context.MODE_PRIVATE)
                .getBoolean(ComplianceFlowView.KEY_MASTER_CONSENT, false);
        settingsGroup.addView(createComplianceRow("⚡  Autonomous Master Consent", hasConsent ? "● ACTIVE" : "Required", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onOpenComplianceReview(3);
            }
        }));
        settingsGroup.addView(createSettingDivider());

        settingsGroup.addView(createUpdateRow());
        settingsGroup.addView(createSettingDivider());
        settingsGroup.addView(createActionRow("⚙  Account Settings"));
        settingsGroup.addView(createSettingDivider());
        settingsGroup.addView(createActionRow("🛠  App Settings"));
        settingsGroup.addView(createSettingDivider());
        settingsGroup.addView(createActionRow("❓  Help & Support"));
        content.addView(settingsGroup);

        // 5. Sign Out Button
        LinearLayout signOutBtn = new LinearLayout(getContext());
        signOutBtn.setOrientation(HORIZONTAL);
        signOutBtn.setGravity(Gravity.CENTER);
        int padY = Theme.dpToPx(getContext(), 14);
        signOutBtn.setPadding(0, padY, 0, padY);
        LayoutParams signParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        signParams.topMargin = Theme.dpToPx(getContext(), 20);
        signOutBtn.setLayoutParams(signParams);
        signOutBtn.setBackground(ClayStyle.createClayButton(getContext(), Color.parseColor("#381119"), Color.parseColor("#1F0A0E"), 16));
        ClayStyle.applyClaySpringTouch(signOutBtn);
        signOutBtn.setClickable(true);
        signOutBtn.setFocusable(true);

        TextView signText = new TextView(getContext());
        signText.setText(isSupabase ? "🚪   Sign Out (Supabase)" : "🚪   Sign Out (Demo Mode)");
        signText.setTextColor(Theme.STATUS_RED);
        signText.setTextSize(14f);
        signText.setTypeface(Typeface.DEFAULT_BOLD);
        signOutBtn.addView(signText);

        signOutBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmSignOut();
            }
        });
        content.addView(signOutBtn);

        scrollView.addView(content);
        addView(scrollView);
    }

    private void confirmSignOut() {
        boolean isSupabase = "SUPABASE".equalsIgnoreCase(storage.getAuthProvider());
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        if (isSupabase) {
            builder.setTitle("Sign Out of Supabase");
            builder.setMessage("This will securely clear your session and return you to the login screen.");
            builder.setPositiveButton("Sign Out", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    SupabaseAuthService.getInstance().signOut();
                    storage.setLoggedIn(false);
                    if (listener != null) listener.onSignOut();
                }
            });
        } else {
            builder.setTitle("Sign Out of Demo Mode");
            builder.setMessage("This will return you to the login screen.");
            builder.setPositiveButton("Sign Out", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    storage.setLoggedIn(false);
                    if (listener != null) listener.onSignOut();
                }
            });
        }
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private String formatRemainingTime(long seconds) {
        if (seconds <= 0) return "expired";
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        if (hours > 0) {
            return hours + "h " + minutes + "m left";
        } else if (minutes > 0) {
            return minutes + "m left";
        } else {
            return seconds + "s left";
        }
    }

    private View createSettingRow(String title, String badgeText, boolean isGreen) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 12));

        TextView titleTv = new TextView(getContext());
        titleTv.setText(title);
        titleTv.setTextColor(Theme.TEXT_PRIMARY);
        titleTv.setTextSize(13f);
        row.addView(titleTv);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        row.addView(spacer);

        TextView badge = new TextView(getContext());
        badge.setText(badgeText);
        badge.setTextColor(isGreen ? Theme.STATUS_GREEN : Theme.TEXT_MUTED);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(badge);

        return row;
    }

    private View createDeviceRow(String deviceName, String status, int statusColor) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 12));

        TextView devTv = new TextView(getContext());
        devTv.setText(deviceName);
        devTv.setTextColor(Theme.TEXT_PRIMARY);
        devTv.setTextSize(13f);
        row.addView(devTv);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        row.addView(spacer);

        TextView statTv = new TextView(getContext());
        statTv.setText(status);
        statTv.setTextColor(statusColor);
        statTv.setTextSize(11f);
        row.addView(statTv);

        return row;
    }

    private View createActionRow(String title) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 14), 0, Theme.dpToPx(getContext(), 14));
        row.setClickable(true);
        row.setFocusable(true);

        TextView titleTv = new TextView(getContext());
        titleTv.setText(title);
        titleTv.setTextColor(Theme.TEXT_PRIMARY);
        titleTv.setTextSize(13f);
        row.addView(titleTv);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        row.addView(spacer);

        TextView arrow = new TextView(getContext());
        arrow.setText("›");
        arrow.setTextColor(Theme.TEXT_MUTED);
        arrow.setTextSize(18f);
        row.addView(arrow);

        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(getContext(), "Demo setting (Phase 10 local shell)", Toast.LENGTH_SHORT).show();
            }
        });

        return row;
    }

    private View createSettingDivider() {
        View line = new View(getContext());
        line.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, Theme.dpToPx(getContext(), 1)));
        line.setBackgroundColor(Theme.BORDER_SUBTLE);
        return line;
    }

    private View createUpdateRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 14), 0, Theme.dpToPx(getContext(), 14));
        row.setClickable(true);
        row.setFocusable(true);

        TextView titleTv = new TextView(getContext());
        titleTv.setText("🔄  Check for Updates");
        titleTv.setTextColor(Theme.TEXT_PRIMARY);
        titleTv.setTextSize(13f);
        row.addView(titleTv);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        row.addView(spacer);

        TextView badge = new TextView(getContext());
        badge.setText(BuildConfig.GIT_COMMIT_SHA);
        badge.setTextColor(Theme.ACCENT_LUCKY);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(badge);

        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Context ctx = getContext();
                android.app.Activity activity = null;
                while (ctx instanceof android.content.ContextWrapper) {
                    if (ctx instanceof android.app.Activity) {
                        activity = (android.app.Activity) ctx;
                        break;
                    }
                    ctx = ((android.content.ContextWrapper) ctx).getBaseContext();
                }
                if (activity != null) {
                    AppUpdateService.getInstance().checkForUpdate(activity, true);
                }
            }
        });

        return row;
    }

    private View createComplianceRow(String title, String badgeText, OnClickListener onClickListener) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 14), 0, Theme.dpToPx(getContext(), 14));
        row.setClickable(true);
        row.setFocusable(true);
        ClayStyle.applyClaySpringTouch(row);

        TextView titleTv = new TextView(getContext());
        titleTv.setText(title);
        titleTv.setTextColor(Theme.TEXT_PRIMARY);
        titleTv.setTextSize(13f);
        row.addView(titleTv);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        row.addView(spacer);

        TextView badge = new TextView(getContext());
        badge.setText(badgeText);
        badge.setTextColor(Theme.ACCENT_LUCKY);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(0, 0, Theme.dpToPx(getContext(), 6), 0);
        row.addView(badge);

        TextView arrow = new TextView(getContext());
        arrow.setText("›");
        arrow.setTextColor(Theme.TEXT_MUTED);
        arrow.setTextSize(18f);
        row.addView(arrow);

        row.setOnClickListener(onClickListener);
        return row;
    }

    public void refresh() {
        removeAllViews();
        init();
    }

    private void showLuckyLanPairingDialog() {
        final LuckyLanService lan = LuckyLanService.getInstance(getContext());
        final AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);

        ScrollView scroll = new ScrollView(getContext());
        scroll.setBackgroundColor(Theme.BG_DARK);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(VERTICAL);
        int pad = Theme.dpToPx(getContext(), 20);
        layout.setPadding(pad, pad, pad, pad);
        scroll.addView(layout);

        // Header
        TextView title = new TextView(getContext());
        title.setText("💻  Lucky LAN Bridge");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        layout.addView(title);

        TextView subtitle = new TextView(getContext());
        subtitle.setText("Secure Phase 12a/12b HMAC-SHA256 Wi-Fi Bridge");
        subtitle.setTextColor(Theme.TEXT_SECONDARY);
        subtitle.setTextSize(12f);
        subtitle.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 14));
        layout.addView(subtitle);

        // Status Card
        LinearLayout statusCard = new LinearLayout(getContext());
        statusCard.setOrientation(VERTICAL);
        statusCard.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Color.BLACK, 14));
        statusCard.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10));

        final TextView statusTitle = new TextView(getContext());
        statusTitle.setText(lan.isConnected() ? "● CONNECTED (HMAC VERIFIED)" : "○ DISCONNECTED");
        statusTitle.setTextColor(lan.isConnected() ? Theme.STATUS_GREEN : Theme.TEXT_MUTED);
        statusTitle.setTextSize(12f);
        statusTitle.setTypeface(Typeface.DEFAULT_BOLD);
        statusCard.addView(statusTitle);

        final TextView statusDetail = new TextView(getContext());
        statusDetail.setText(lan.isConnected()
                ? "Host: " + lan.getHost() + ":" + lan.getPort() + " (Ping: " + lan.getLastPingLatencyMs() + "ms)"
                : "Anya phone Wi-Fi: " + lan.getLocalWifiIp());
        statusDetail.setTextColor(Theme.TEXT_SECONDARY);
        statusDetail.setTextSize(11f);
        statusDetail.setPadding(0, Theme.dpToPx(getContext(), 4), 0, 0);
        statusCard.addView(statusDetail);
        layout.addView(statusCard);

        // Auto-Discovery Button
        final TextView scanBtn = new TextView(getContext());
        scanBtn.setText("🔍  Auto-Discover Laptop on Wi-Fi");
        scanBtn.setTextColor(Color.WHITE);
        scanBtn.setTextSize(13f);
        scanBtn.setTypeface(Typeface.DEFAULT_BOLD);
        scanBtn.setGravity(Gravity.CENTER);
        scanBtn.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 12));
        scanBtn.setBackground(ClayStyle.createClayButton(getContext(), Color.parseColor("#0C2338"), Theme.ACCENT_LUCKY, 12));
        ClayStyle.applyClaySpringTouch(scanBtn);
        LayoutParams scanParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        scanParams.topMargin = Theme.dpToPx(getContext(), 16);
        scanBtn.setLayoutParams(scanParams);
        layout.addView(scanBtn);

        final TextView scanProgress = new TextView(getContext());
        scanProgress.setText("");
        scanProgress.setTextColor(Theme.ACCENT_LUCKY);
        scanProgress.setTextSize(11f);
        scanProgress.setGravity(Gravity.CENTER_HORIZONTAL);
        scanProgress.setPadding(0, Theme.dpToPx(getContext(), 6), 0, 0);
        layout.addView(scanProgress);

        // Host IP Input
        TextView ipLabel = new TextView(getContext());
        ipLabel.setText("Laptop IPv4 Address:");
        ipLabel.setTextColor(Theme.TEXT_SECONDARY);
        ipLabel.setTextSize(12f);
        ipLabel.setPadding(0, Theme.dpToPx(getContext(), 14), 0, Theme.dpToPx(getContext(), 4));
        layout.addView(ipLabel);

        final EditText ipInput = new EditText(getContext());
        String currentHost = lan.getHost();
        ipInput.setText(currentHost != null && !currentHost.isEmpty() ? currentHost : "192.168.1.100");
        ipInput.setTextColor(Theme.TEXT_PRIMARY);
        ipInput.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_SURFACE, Theme.BORDER_CARD, Color.BLACK, 10));
        ipInput.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10));
        layout.addView(ipInput);

        // Port Input
        TextView portLabel = new TextView(getContext());
        portLabel.setText("Port (Default 8765):");
        portLabel.setTextColor(Theme.TEXT_SECONDARY);
        portLabel.setTextSize(12f);
        portLabel.setPadding(0, Theme.dpToPx(getContext(), 10), 0, Theme.dpToPx(getContext(), 4));
        layout.addView(portLabel);

        final EditText portInput = new EditText(getContext());
        portInput.setText(String.valueOf(lan.getPort()));
        portInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        portInput.setTextColor(Theme.TEXT_PRIMARY);
        portInput.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_SURFACE, Theme.BORDER_CARD, Color.BLACK, 10));
        portInput.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10));
        layout.addView(portInput);

        // Secret Input
        TextView secretLabel = new TextView(getContext());
        secretLabel.setText("Shared HMAC Secret (from .env):");
        secretLabel.setTextColor(Theme.TEXT_SECONDARY);
        secretLabel.setTextSize(12f);
        secretLabel.setPadding(0, Theme.dpToPx(getContext(), 10), 0, Theme.dpToPx(getContext(), 4));
        layout.addView(secretLabel);

        final EditText secretInput = new EditText(getContext());
        secretInput.setText(lan.getHmacSecret());
        secretInput.setHint("Paste LUCKY_LAN_HMAC_SECRET");
        secretInput.setHintTextColor(Theme.TEXT_MUTED);
        secretInput.setTextColor(Theme.TEXT_PRIMARY);
        secretInput.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_SURFACE, Theme.BORDER_CARD, Color.BLACK, 10));
        secretInput.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10));
        layout.addView(secretInput);

        // Auto-Discovery Click Listener
        scanBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                scanProgress.setText("Probing local Wi-Fi subnet (/24)...");
                scanBtn.setEnabled(false);
                lan.autoDiscover(new LuckyLanService.AutoDiscoveryCallback() {
                    @Override
                    public void onProgress(int scanned, int total) {
                        scanProgress.setText("Scanning " + scanned + "/" + total + "...");
                    }

                    @Override
                    public void onDeviceFound(final String host, final int port, String serviceName) {
                        ipInput.setText(host);
                        portInput.setText(String.valueOf(port));
                        scanProgress.setText("✓ Found " + serviceName + " at " + host + ":" + port + "!");
                        Toast.makeText(getContext(), "Found Lucky laptop at " + host + ":" + port, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onDiscoveryComplete(boolean found, String host) {
                        scanBtn.setEnabled(true);
                        if (!found) {
                            scanProgress.setText("Scan complete. No laptop responded on port 8765.");
                        }
                    }

                    @Override
                    public void onError(String error) {
                        scanBtn.setEnabled(true);
                        scanProgress.setText("Scan notice: " + error);
                    }
                });
            }
        });

        // Test Handshake Button
        final TextView testBtn = new TextView(getContext());
        testBtn.setText("⚡  Test HMAC Handshake & Save");
        testBtn.setTextColor(Color.WHITE);
        testBtn.setTextSize(13f);
        testBtn.setTypeface(Typeface.DEFAULT_BOLD);
        testBtn.setGravity(Gravity.CENTER);
        testBtn.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 12));
        testBtn.setBackground(ClayStyle.createClayButton(getContext(), Color.parseColor("#0F2820"), Theme.STATUS_GREEN, 12));
        ClayStyle.applyClaySpringTouch(testBtn);
        LayoutParams testParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        testParams.topMargin = Theme.dpToPx(getContext(), 16);
        testBtn.setLayoutParams(testParams);
        layout.addView(testBtn);

        builder.setView(scroll);
        builder.setNegativeButton("Close", null);
        if (lan.isConnected()) {
            builder.setNeutralButton("Disconnect", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    lan.disconnect();
                    Toast.makeText(getContext(), "Lucky LAN Disconnected", Toast.LENGTH_SHORT).show();
                    refresh();
                }
            });
        }

        final AlertDialog dialog = builder.create();

        testBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                final String host = ipInput.getText().toString().trim();
                String portStr = portInput.getText().toString().trim();
                final int port = portStr.isEmpty() ? LuckyLanService.DEFAULT_PORT : Integer.parseInt(portStr);
                final String secret = secretInput.getText().toString().trim();

                if (host.isEmpty()) {
                    Toast.makeText(getContext(), "Please specify laptop IP address", Toast.LENGTH_SHORT).show();
                    return;
                }

                testBtn.setText("Verifying HMAC...");
                testBtn.setEnabled(false);

                lan.testHandshake(host, port, secret, new LuckyLanService.HandshakeCallback() {
                    @Override
                    public void onSuccess(final long latencyMs, final String laptopHostname) {
                        testBtn.setText("✓ Connected (" + latencyMs + "ms)");
                        Toast.makeText(getContext(), "✓ Connected to " + laptopHostname + " (" + latencyMs + "ms)", Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                        refresh();
                    }

                    @Override
                    public void onError(final String error) {
                        testBtn.setEnabled(true);
                        testBtn.setText("⚡  Test HMAC Handshake & Save");
                        Toast.makeText(getContext(), error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        dialog.show();
    }
}
