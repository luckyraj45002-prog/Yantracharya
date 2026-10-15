package com.yantracharya.anya;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Professional Claymorphic Onboarding, Legal Compliance & Master Autonomous Consent Flow.
 * Features 3 progressive steps:
 * 1. Terms & Conditions & Privacy Policy (Data sovereignty, local-first execution, zero ad tracking)
 * 2. Security & Cryptography Architecture (Keystore AES-256-GCM, OAuth PKCE S256, Lucky LAN HMAC)
 * 3. Master Consent for Full Autonomous & Voice Control (Zero per-action prompt authorization)
 */
public class ComplianceFlowView extends FrameLayout {

    public static final String PREF_COMPLIANCE = "yantracharya_compliance";
    public static final String KEY_MASTER_CONSENT = "master_consent_granted_v1";
    public static final String KEY_TERMS_ACCEPTED = "terms_accepted_v1";
    public static final String KEY_SECURITY_ACK = "security_acknowledged_v1";
    public static final String KEY_CONSENT_TIMESTAMP = "consent_timestamp_ms";

    public interface OnComplianceListener {
        void onConsentGranted();
        void onDismissReview();
    }

    private final OnComplianceListener listener;
    private final boolean isReviewMode;
    private int currentStep = 1;

    private LinearLayout headerStepContainer;
    private FrameLayout stepContentContainer;
    private TextView nextOrFinishBtn;
    private TextView stepSubtitle;

    // Consent checkboxes for Step 3
    private CheckBox checkTerms;
    private CheckBox checkSecurity;
    private CheckBox checkAutonomous;

    public ComplianceFlowView(Context context, boolean isReviewMode, OnComplianceListener listener) {
        super(context);
        this.isReviewMode = isReviewMode;
        this.listener = listener;
        init();
    }

    private void init() {
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout rootLayout = new LinearLayout(getContext());
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        int pad = Theme.dpToPx(getContext(), 18);
        rootLayout.setPadding(pad, Theme.dpToPx(getContext(), 24), pad, Theme.dpToPx(getContext(), 16));

        // Top Navigation & Step Indicator
        LinearLayout topBar = new LinearLayout(getContext());
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        if (isReviewMode) {
            TextView closeBtn = new TextView(getContext());
            closeBtn.setText("← Close");
            closeBtn.setTextColor(Theme.ACCENT_LUCKY);
            closeBtn.setTextSize(14f);
            closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
            closeBtn.setPadding(0, 0, Theme.dpToPx(getContext(), 16), 0);
            closeBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onDismissReview();
                }
            });
            topBar.addView(closeBtn);
        }

        TextView title = new TextView(getContext());
        title.setText("Compliance & Trust");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(title);

        View topSpacer = new View(getContext());
        topSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1.0f));
        topBar.addView(topSpacer);

        // Status badge
        TextView statusPill = new TextView(getContext());
        boolean hasConsent = getContext().getSharedPreferences(PREF_COMPLIANCE, Context.MODE_PRIVATE)
                .getBoolean(KEY_MASTER_CONSENT, false);
        statusPill.setText(hasConsent ? "● CONSENT ACTIVE" : "● REQUIRED");
        statusPill.setTextColor(hasConsent ? Theme.STATUS_GREEN : Theme.STATUS_AMBER);
        statusPill.setTextSize(10f);
        statusPill.setTypeface(Typeface.DEFAULT_BOLD);
        statusPill.setPadding(Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4));
        statusPill.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Color.BLACK, 10));
        topBar.addView(statusPill);

        rootLayout.addView(topBar);

        // Subtitle indicator
        stepSubtitle = new TextView(getContext());
        stepSubtitle.setTextColor(Theme.TEXT_SECONDARY);
        stepSubtitle.setTextSize(13f);
        stepSubtitle.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));
        rootLayout.addView(stepSubtitle);

        // 3-Segment Progress Bar
        headerStepContainer = new LinearLayout(getContext());
        headerStepContainer.setOrientation(LinearLayout.HORIZONTAL);
        headerStepContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        headerStepContainer.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));
        renderStepSegments();
        rootLayout.addView(headerStepContainer);

        // Dynamic Step Content Viewport
        stepContentContainer = new FrameLayout(getContext());
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        stepContentContainer.setLayoutParams(contentParams);
        rootLayout.addView(stepContentContainer);

        // Bottom Navigation Bar
        LinearLayout bottomBar = new LinearLayout(getContext());
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 8));

        TextView prevBtn = new TextView(getContext());
        prevBtn.setText("Previous");
        prevBtn.setTextColor(Theme.TEXT_SECONDARY);
        prevBtn.setTextSize(14f);
        prevBtn.setTypeface(Typeface.DEFAULT_BOLD);
        prevBtn.setPadding(Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 16), Theme.dpToPx(getContext(), 10));
        prevBtn.setBackground(ClayStyle.createClayButton(getContext(), Theme.BG_CARD_ELEVATED, Theme.BG_CARD, 20));
        ClayStyle.applyClaySpringTouch(prevBtn);
        prevBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentStep > 1) {
                    goToStep(currentStep - 1);
                }
            }
        });
        bottomBar.addView(prevBtn);

        View bottomSpacer = new View(getContext());
        bottomSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1.0f));
        bottomBar.addView(bottomSpacer);

        nextOrFinishBtn = new TextView(getContext());
        nextOrFinishBtn.setTextColor(Color.WHITE);
        nextOrFinishBtn.setTextSize(14f);
        nextOrFinishBtn.setTypeface(Typeface.DEFAULT_BOLD);
        nextOrFinishBtn.setPadding(Theme.dpToPx(getContext(), 24), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 24), Theme.dpToPx(getContext(), 12));
        nextOrFinishBtn.setBackground(ClayStyle.createClayButton(getContext(), Theme.ACCENT_BLUE, Color.parseColor("#1D4ED8"), 22));
        ClayStyle.applyClaySpringTouch(nextOrFinishBtn);
        nextOrFinishBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                handleNextOrFinish();
            }
        });
        bottomBar.addView(nextOrFinishBtn);

        rootLayout.addView(bottomBar);
        addView(rootLayout);

        goToStep(1);
    }

    private void renderStepSegments() {
        headerStepContainer.removeAllViews();
        for (int i = 1; i <= 3; i++) {
            final int stepIndex = i;
            View seg = new View(getContext());
            LinearLayout.LayoutParams segParams = new LinearLayout.LayoutParams(0, Theme.dpToPx(getContext(), 5), 1.0f);
            if (i > 1) segParams.leftMargin = Theme.dpToPx(getContext(), 6);
            seg.setLayoutParams(segParams);

            int segColor = (i <= currentStep) ? Theme.ACCENT_LUCKY : Theme.BORDER_CARD;
            seg.setBackground(ClayStyle.createClayCard(getContext(), segColor, Color.parseColor("#40FFFFFF"), Color.BLACK, 4));

            if (isReviewMode) {
                seg.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goToStep(stepIndex);
                    }
                });
            }
            headerStepContainer.addView(seg);
        }
    }

    public void goToStep(int step) {
        this.currentStep = step;
        renderStepSegments();
        stepContentContainer.removeAllViews();

        switch (step) {
            case 1:
                stepSubtitle.setText("Step 1 of 3: Terms & Conditions & Privacy Policy");
                nextOrFinishBtn.setText("Next: Security Architecture →");
                stepContentContainer.addView(createStep1TermsView());
                break;
            case 2:
                stepSubtitle.setText("Step 2 of 3: Cryptography & Security Architecture");
                nextOrFinishBtn.setText("Next: Master Consent →");
                stepContentContainer.addView(createStep2SecurityView());
                break;
            case 3:
                stepSubtitle.setText("Step 3 of 3: Master Autonomous & Voice Execution Consent");
                nextOrFinishBtn.setText(isReviewMode ? "Save & Return" : "Grant Consent & Launch 🚀");
                stepContentContainer.addView(createStep3ConsentView());
                break;
        }

        ClayStyle.applyEntranceAnimation(stepContentContainer, 0);
    }

    private View createStep1TermsView() {
        ScrollView scroll = new ScrollView(getContext());
        scroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scroll.setFillViewport(true);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));

        layout.addView(createClayInfoCard("👑  User Data Sovereignty",
                "You own 100% of your data. All agent memories, project schedules, and authentication tokens are stored exclusively on your device and private Supabase instance. Yantracharya never inspects, retains, or monetizes your prompts or personal files."));

        layout.addView(createClayInfoCard("📱  Local-First Autonomous Execution",
                "Anya Mobile Agent prioritizes executing device commands directly within Android sandbox boundaries. Task creation, local state synchronization, and audio processing operate locally without unnecessary cloud hops."));

        layout.addView(createClayInfoCard("🛡️  Zero Third-Party Data Monetization",
                "There are zero analytics trackers, telemetry brokers, advertising SDKs, or data reselling pipelines built into this application. Network calls occur solely to your Supabase Auth backend, paired desktop LAN orchestrator, or user-approved HTTPS APIs."));

        layout.addView(createClayInfoCard("🔑  Account & Revocation Rights",
                "You retain the unconditional right to sign out, flush local session storage, purge KeyStore credentials, and revoke desktop pairing at any moment with a single click."));

        scroll.addView(layout);
        return scroll;
    }

    private View createStep2SecurityView() {
        ScrollView scroll = new ScrollView(getContext());
        scroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scroll.setFillViewport(true);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));

        layout.addView(createClayInfoCard("🔐  Hardware-Backed Android KeyStore",
                "All cryptographic master keys and JWT refresh tokens are secured using AES-256-GCM authenticated encryption backed by Android KeyStore hardware (TEE / StrongBox). Secrets never reside unencrypted in plain memory or shared storage."));

        layout.addView(createClayInfoCard("⚡  OAuth 2.0 PKCE (RFC 7636 S256)",
                "Google and Supabase authentication utilize SHA-256 Proof Key for Code Exchange (PKCE) with cryptographically random code verifiers, completely eliminating authorization code injection and callback spoofing attacks."));

        layout.addView(createClayInfoCard("💻  Lucky LAN HMAC-SHA256 Replay Guard",
                "Local area network communication between Anya Mobile and Lucky Desktop Agent utilizes P12a HMAC-SHA256 authenticated messaging with monotonic timestamps and nonces, preventing man-in-the-middle replay or unauthorized command execution."));

        layout.addView(createClayInfoCard("🌐  Zero-Secret Client Architecture",
                "The Android APK embeds exclusively public publishable client identifiers designed specifically for public client delivery. Sensitive administrative keys are strictly forbidden from mobile bundling."));

        scroll.addView(layout);
        return scroll;
    }

    private View createStep3ConsentView() {
        ScrollView scroll = new ScrollView(getContext());
        scroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scroll.setFillViewport(true);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));

        // Explanation Hero Card
        LinearLayout heroCard = new LinearLayout(getContext());
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setBackground(ClayStyle.createClayCard(getContext(), Color.parseColor("#151D2E"), Theme.ACCENT_LUCKY, Color.BLACK, 24));
        int pad = Theme.dpToPx(getContext(), 18);
        heroCard.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        heroParams.bottomMargin = Theme.dpToPx(getContext(), 16);
        heroCard.setLayoutParams(heroParams);

        TextView heroTitle = new TextView(getContext());
        heroTitle.setText("⚡ Master Autonomous Pre-Authorization");
        heroTitle.setTextColor(Theme.ACCENT_LUCKY);
        heroTitle.setTextSize(16f);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        heroCard.addView(heroTitle);

        TextView heroDesc = new TextView(getContext());
        heroDesc.setText("By granting Master Consent, you pre-authorize Anya Mobile Agent and Lucky Desktop to execute voice instructions, manage tasks, trigger skills, run scheduled automations, and interface with your paired desktop with ZERO per-action confirmation prompts. You can revoke this anytime.");
        heroDesc.setTextColor(Theme.TEXT_SECONDARY);
        heroDesc.setTextSize(13f);
        heroDesc.setPadding(0, Theme.dpToPx(getContext(), 8), 0, 0);
        heroCard.addView(heroDesc);

        layout.addView(heroCard);

        SharedPreferences prefs = getContext().getSharedPreferences(PREF_COMPLIANCE, Context.MODE_PRIVATE);
        boolean currentConsent = prefs.getBoolean(KEY_MASTER_CONSENT, false);

        // Clay Toggles / Checkboxes
        checkTerms = createConsentCheckbox("Accept Terms & Conditions and Privacy Policy", prefs.getBoolean(KEY_TERMS_ACCEPTED, true));
        checkSecurity = createConsentCheckbox("Acknowledge Cryptography & Security Architecture", prefs.getBoolean(KEY_SECURITY_ACK, true));
        checkAutonomous = createConsentCheckbox("Enable Unrestricted Autonomous & Voice Execution", currentConsent);

        layout.addView(checkTerms);
        layout.addView(checkSecurity);
        layout.addView(checkAutonomous);

        TextView note = new TextView(getContext());
        note.setText("🎙️ Note: Granting consent automatically requests Microphone permission for hands-free voice assistance.");
        note.setTextColor(Theme.TEXT_MUTED);
        note.setTextSize(11f);
        note.setPadding(Theme.dpToPx(getContext(), 4), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 4), 0);
        layout.addView(note);

        scroll.addView(layout);
        return scroll;
    }

    private CheckBox createConsentCheckbox(String title, boolean initialChecked) {
        CheckBox cb = new CheckBox(getContext());
        cb.setText(title);
        cb.setTextColor(Theme.TEXT_PRIMARY);
        cb.setTextSize(13f);
        cb.setChecked(initialChecked);
        cb.setTypeface(Typeface.DEFAULT_BOLD);
        int pad = Theme.dpToPx(getContext(), 12);
        cb.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dpToPx(getContext(), 10);
        cb.setLayoutParams(lp);
        cb.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 16));
        return cb;
    }

    private View createClayInfoCard(String titleText, String bodyText) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 20));
        int pad = Theme.dpToPx(getContext(), 16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Theme.dpToPx(getContext(), 12);
        card.setLayoutParams(params);

        TextView title = new TextView(getContext());
        title.setText(titleText);
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(14f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);

        TextView body = new TextView(getContext());
        body.setText(bodyText);
        body.setTextColor(Theme.TEXT_SECONDARY);
        body.setTextSize(12f);
        body.setPadding(0, Theme.dpToPx(getContext(), 6), 0, 0);
        card.addView(body);

        return card;
    }

    private void handleNextOrFinish() {
        if (currentStep < 3) {
            goToStep(currentStep + 1);
        } else {
            // Step 3 Confirmation
            boolean terms = checkTerms != null && checkTerms.isChecked();
            boolean security = checkSecurity != null && checkSecurity.isChecked();
            boolean auto = checkAutonomous != null && checkAutonomous.isChecked();

            if (!terms || !security || !auto) {
                Toast.makeText(getContext(), "Please check all boxes to grant autonomous consent", Toast.LENGTH_SHORT).show();
                return;
            }

            // Persist compliance grant
            SharedPreferences prefs = getContext().getSharedPreferences(PREF_COMPLIANCE, Context.MODE_PRIVATE);
            prefs.edit()
                    .putBoolean(KEY_MASTER_CONSENT, true)
                    .putBoolean(KEY_TERMS_ACCEPTED, true)
                    .putBoolean(KEY_SECURITY_ACK, true)
                    .putLong(KEY_CONSENT_TIMESTAMP, System.currentTimeMillis())
                    .apply();

            // Request Record Audio permission if needed
            requestAudioPermissionIfNeeded();

            Toast.makeText(getContext(), "Master Autonomous Consent Granted! Yantracharya is Active.", Toast.LENGTH_LONG).show();

            if (listener != null) {
                listener.onConsentGranted();
            }
        }
    }

    private void requestAudioPermissionIfNeeded() {
        Context ctx = getContext();
        Activity activity = null;
        while (ctx instanceof ContextWrapper) {
            if (ctx instanceof Activity) {
                activity = (Activity) ctx;
                break;
            }
            ctx = ((ContextWrapper) ctx).getBaseContext();
        }

        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                activity.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
            }
        }
    }
}
