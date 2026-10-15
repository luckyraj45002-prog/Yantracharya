package com.yantracharya.anya;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Area 3: Main Dashboard / Home upgraded with 3D Claymorphism,
 * Animated Yantra Neural Orb emblem, Hands-Free Voice Assistant Hero, and Live Agent Activity.
 */
public class DashboardView extends LinearLayout {

    public interface DashboardNavigationListener {
        void onOpenLuckyChat();
        void onOpenAnyaChat();
        void onNavigateTab(int tabIndex);
    }

    private final LocalStorage storage;
    private final DashboardNavigationListener navListener;
    private TextView voiceStatusTv;
    private View voiceOrbButton;

    public DashboardView(Context context, LocalStorage storage, DashboardNavigationListener navListener) {
        super(context);
        this.storage = storage;
        this.navListener = navListener;
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scrollView = new ScrollView(getContext());
        scrollView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(VERTICAL);
        int pad = Theme.dpToPx(getContext(), 18);
        content.setPadding(pad, pad, pad, Theme.dpToPx(getContext(), 36));

        // 1. Top Bar with 3D Animated Yantra Orb
        LinearLayout topBar = new LinearLayout(getContext());
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, Theme.dpToPx(getContext(), 4), 0, Theme.dpToPx(getContext(), 14));

        YantraLogoView logoOrb = new YantraLogoView(getContext());
        int orbSize = Theme.dpToPx(getContext(), 36);
        LayoutParams orbParams = new LayoutParams(orbSize, orbSize);
        orbParams.rightMargin = Theme.dpToPx(getContext(), 10);
        logoOrb.setLayoutParams(orbParams);
        topBar.addView(logoOrb);

        TextView brandTitle = new TextView(getContext());
        brandTitle.setText("Yantracharya");
        brandTitle.setTextColor(Theme.TEXT_PRIMARY);
        brandTitle.setTextSize(19f);
        brandTitle.setTypeface(Typeface.DEFAULT_BOLD);
        brandTitle.setLetterSpacing(0.04f);
        topBar.addView(brandTitle);

        View topSpacer = new View(getContext());
        topSpacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        topBar.addView(topSpacer);

        // Clay In-App OTA Update Button
        TextView updateBtn = new TextView(getContext());
        updateBtn.setText("⚡ Update");
        updateBtn.setTextColor(Theme.ACCENT_LUCKY);
        updateBtn.setTextSize(11f);
        updateBtn.setTypeface(Typeface.DEFAULT_BOLD);
        int updatePadX = Theme.dpToPx(getContext(), 12);
        int updatePadY = Theme.dpToPx(getContext(), 7);
        updateBtn.setPadding(updatePadX, updatePadY, updatePadX, updatePadY);
        updateBtn.setBackground(ClayStyle.createClayButton(getContext(), Theme.BG_CARD_ELEVATED, Color.parseColor("#121927"), 16));
        ClayStyle.applyClaySpringTouch(updateBtn);
        LayoutParams updateParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        updateParams.rightMargin = Theme.dpToPx(getContext(), 10);
        updateBtn.setLayoutParams(updateParams);
        updateBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Activity activity = getActivity();
                if (activity != null) {
                    AppUpdateService.getInstance().checkForUpdate(activity, true);
                }
            }
        });
        topBar.addView(updateBtn);

        // User Avatar Button
        TextView avatarView = new TextView(getContext());
        avatarView.setText("LR");
        avatarView.setTextColor(Theme.TEXT_PRIMARY);
        avatarView.setTextSize(12f);
        avatarView.setTypeface(Typeface.DEFAULT_BOLD);
        avatarView.setGravity(Gravity.CENTER);
        int avatarSize = Theme.dpToPx(getContext(), 36);
        avatarView.setLayoutParams(new LayoutParams(avatarSize, avatarSize));
        avatarView.setBackground(ClayStyle.createClayOrb(getContext(), Theme.BG_CARD_ELEVATED, Theme.ACCENT_LUCKY, 36));
        ClayStyle.applyClaySpringTouch(avatarView);
        avatarView.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_PROFILE);
            }
        });
        topBar.addView(avatarView);
        content.addView(topBar);

        // 2. Greeting Header with Live Autonomous Badge
        LinearLayout greetingSection = new LinearLayout(getContext());
        greetingSection.setOrientation(HORIZONTAL);
        greetingSection.setGravity(Gravity.CENTER_VERTICAL);
        greetingSection.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));

        LinearLayout userTexts = new LinearLayout(getContext());
        userTexts.setOrientation(VERTICAL);
        userTexts.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f));

        TextView greetingName = new TextView(getContext());
        greetingName.setText("Hello, " + storage.getUserName());
        greetingName.setTextColor(Theme.TEXT_PRIMARY);
        greetingName.setTextSize(21f);
        greetingName.setTypeface(Typeface.DEFAULT_BOLD);

        TextView greetingEmail = new TextView(getContext());
        greetingEmail.setText(storage.getUserEmail() + " • Workspace Live");
        greetingEmail.setTextColor(Theme.TEXT_SECONDARY);
        greetingEmail.setTextSize(12f);

        userTexts.addView(greetingName);
        userTexts.addView(greetingEmail);
        greetingSection.addView(userTexts);

        // Autonomous Status Badge (Pre-Authorized)
        LinearLayout authBadge = new LinearLayout(getContext());
        authBadge.setOrientation(VERTICAL);
        authBadge.setGravity(Gravity.CENTER_HORIZONTAL);
        int badgePadX = Theme.dpToPx(getContext(), 10);
        int badgePadY = Theme.dpToPx(getContext(), 6);
        authBadge.setPadding(badgePadX, badgePadY, badgePadX, badgePadY);
        authBadge.setBackground(ClayStyle.createClayCard(getContext(), Color.parseColor("#0F2820"), Theme.STATUS_GREEN, Color.BLACK, 14));

        TextView badgeTitle = new TextView(getContext());
        badgeTitle.setText("● PRE-AUTHORIZED");
        badgeTitle.setTextColor(Theme.STATUS_GREEN);
        badgeTitle.setTextSize(10f);
        badgeTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView badgeSub = new TextView(getContext());
        badgeSub.setText("Autonomous Mode");
        badgeSub.setTextColor(Theme.TEXT_MUTED);
        badgeSub.setTextSize(9f);

        authBadge.addView(badgeTitle);
        authBadge.addView(badgeSub);
        greetingSection.addView(authBadge);
        content.addView(greetingSection);

        // 3. 3D Claymorphic Voice Assistant Hero Card
        content.addView(createVoiceAssistantHeroCard());

        // 4. Side-by-Side 3D Claymorphic Agent Cards
        LinearLayout agentsRow = new LinearLayout(getContext());
        agentsRow.setOrientation(HORIZONTAL);
        agentsRow.setBaselineAligned(false);
        agentsRow.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 20));

        // Lucky Agent Card (Deep Cyan 3D Clay)
        LuckyLanService lan = LuckyLanService.getInstance(getContext());
        boolean isLanLive = lan.isConnected();
        String luckyBadge = isLanLive ? "● LAN ONLINE" : "○ LAN OFFLINE";

        View luckyCard = createClayAgentCard(
                "Lucky",
                "Desktop / Hardware /\nInference Orchestrator",
                Color.parseColor("#0C2338"),
                Theme.ACCENT_LUCKY,
                "💻",
                luckyBadge,
                new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (navListener != null) navListener.onOpenLuckyChat();
                    }
                });
        LayoutParams luckyParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        luckyParams.rightMargin = Theme.dpToPx(getContext(), 8);
        luckyCard.setLayoutParams(luckyParams);
        agentsRow.addView(luckyCard);

        // Anya Agent Card (Rich Violet 3D Clay)
        View anyaCard = createClayAgentCard(
                "Anya",
                "Mobile / Local-First /\nVoice Executive",
                Color.parseColor("#261138"),
                Theme.ACCENT_ANYA,
                "🤖",
                "● ACTIVE",
                new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (navListener != null) navListener.onOpenAnyaChat();
                    }
                });
        LayoutParams anyaParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        anyaParams.leftMargin = Theme.dpToPx(getContext(), 8);
        anyaCard.setLayoutParams(anyaParams);
        agentsRow.addView(anyaCard);

        content.addView(agentsRow);

        // 5. Quick Actions with 3D Clay Buttons & Spring Bounce
        TextView quickHeader = createSectionHeader("Quick Actions");
        content.addView(quickHeader);

        LinearLayout qaRow1 = new LinearLayout(getContext());
        qaRow1.setOrientation(HORIZONTAL);
        qaRow1.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 10));

        View btnTask = createClayQuickActionButton("☑  New Task", Theme.STATUS_GREEN, new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_TODO);
            }
        });
        View btnProj = createClayQuickActionButton("📁  New Project", Theme.ACCENT_LUCKY, new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_PROJECTS);
            }
        });
        qaRow1.addView(btnTask);
        qaRow1.addView(btnProj);
        content.addView(qaRow1);

        LinearLayout qaRow2 = new LinearLayout(getContext());
        qaRow2.setOrientation(HORIZONTAL);
        qaRow2.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 24));

        View btnSkill = createClayQuickActionButton("⚡  Add Skill", Theme.STATUS_AMBER, new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_SKILLS);
            }
        });
        View btnChat = createClayQuickActionButton("💬  Open Chat", Theme.ACCENT_ANYA, new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onOpenAnyaChat();
            }
        });
        qaRow2.addView(btnSkill);
        qaRow2.addView(btnChat);
        content.addView(qaRow2);

        // 6. Recent Activity (Live from LiveAgentEngine)
        TextView recentHeader = createSectionHeader("Live Workspace Activity");
        content.addView(recentHeader);

        content.addView(createLiveRecentActivityCard());

        scrollView.addView(content);
        addView(scrollView);

        ClayStyle.applyEntranceAnimation(content, 0);
    }

    private View createVoiceAssistantHeroCard() {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(VERTICAL);
        card.setBackground(ClayStyle.createClayCard(getContext(), Color.parseColor("#1A1433"), Theme.ACCENT_ANYA, Color.BLACK, 24));
        int pad = Theme.dpToPx(getContext(), 18);
        card.setPadding(pad, pad, pad, pad);
        LayoutParams cardParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = Theme.dpToPx(getContext(), 20);
        card.setLayoutParams(cardParams);

        LinearLayout headerRow = new LinearLayout(getContext());
        headerRow.setOrientation(HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textCol = new LinearLayout(getContext());
        textCol.setOrientation(VERTICAL);
        textCol.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f));

        TextView heroTitle = new TextView(getContext());
        heroTitle.setText("🎙️ Autonomous Voice Assistant");
        heroTitle.setTextColor(Color.WHITE);
        heroTitle.setTextSize(16f);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(heroTitle);

        voiceStatusTv = new TextView(getContext());
        voiceStatusTv.setText("🎙️ Tap to Speak — Full Autonomous Voice Control");
        voiceStatusTv.setTextColor(Theme.ACCENT_LUCKY);
        voiceStatusTv.setTextSize(12f);
        voiceStatusTv.setPadding(0, Theme.dpToPx(getContext(), 4), 0, 0);
        textCol.addView(voiceStatusTv);

        headerRow.addView(textCol);

        // Glowing 3D Clay Voice Hero Orb Button
        voiceOrbButton = new TextView(getContext());
        ((TextView) voiceOrbButton).setText("🎤");
        ((TextView) voiceOrbButton).setTextSize(20f);
        ((TextView) voiceOrbButton).setGravity(Gravity.CENTER);
        int orbSize = Theme.dpToPx(getContext(), 52);
        LayoutParams orbP = new LayoutParams(orbSize, orbSize);
        voiceOrbButton.setLayoutParams(orbP);
        voiceOrbButton.setBackground(ClayStyle.createClayOrb(getContext(), Color.parseColor("#7928CA"), Color.parseColor("#00D2FF"), 52));
        ClayStyle.applyClaySpringTouch(voiceOrbButton);

        voiceOrbButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerDashboardVoiceAssistant();
            }
        });

        headerRow.addView(voiceOrbButton);
        card.addView(headerRow);

        return card;
    }

    private void triggerDashboardVoiceAssistant() {
        Activity act = getActivity();
        if (act == null) return;

        VoiceAssistantController.getInstance(getContext()).startListening(
                act, voiceOrbButton, ChatView.AGENT_ANYA,
                new VoiceAssistantController.VoiceAssistantCallback() {
                    @Override
                    public void onListeningStarted() {
                        voiceStatusTv.setText("🔴 Listening... Speak command now");
                        voiceStatusTv.setTextColor(Theme.STATUS_RED);
                    }

                    @Override
                    public void onSpeechRmsChanged(float rmsdB) {}

                    @Override
                    public void onSpeechRecognized(String spokenText) {
                        voiceStatusTv.setText("Processing: \"" + spokenText + "\"");
                        voiceStatusTv.setTextColor(Theme.ACCENT_LUCKY);
                    }

                    @Override
                    public void onAgentReply(String replyText) {
                        String shortReply = replyText.length() > 60 ? replyText.substring(0, 60) + "..." : replyText;
                        voiceStatusTv.setText("✓ " + shortReply);
                        voiceStatusTv.setTextColor(Theme.STATUS_GREEN);
                        Toast.makeText(getContext(), replyText, Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        voiceStatusTv.setText("🎙️ Tap to Speak — Full Autonomous Voice Control");
                        voiceStatusTv.setTextColor(Theme.ACCENT_LUCKY);
                        Toast.makeText(getContext(), errorMessage, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onListeningFinished() {}
                }
        );
    }

    private View createClayAgentCard(String name, String desc, int bgColor, int accentColor, String iconText, String statusText, OnClickListener onClickListener) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(VERTICAL);
        int pad = Theme.dpToPx(getContext(), 16);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(ClayStyle.createClayCard(getContext(), bgColor, accentColor, Color.BLACK, 22));
        ClayStyle.applyClaySpringTouch(card);

        LinearLayout topRow = new LinearLayout(getContext());
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView icon = new TextView(getContext());
        icon.setText(iconText);
        icon.setTextSize(26f);
        topRow.addView(icon);

        View sp = new View(getContext());
        sp.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        topRow.addView(sp);

        TextView stat = new TextView(getContext());
        stat.setText(statusText);
        stat.setTextColor(Theme.STATUS_GREEN);
        stat.setTextSize(10f);
        stat.setTypeface(Typeface.DEFAULT_BOLD);
        topRow.addView(stat);
        card.addView(topRow);

        TextView title = new TextView(getContext());
        title.setText(name);
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 4));
        card.addView(title);

        TextView sub = new TextView(getContext());
        sub.setText(desc);
        sub.setTextColor(Theme.TEXT_SECONDARY);
        sub.setTextSize(11f);
        sub.setLines(2);
        card.addView(sub);

        TextView arrow = new TextView(getContext());
        arrow.setText("Launch Agent →");
        arrow.setTextColor(accentColor);
        arrow.setTextSize(12f);
        arrow.setTypeface(Typeface.DEFAULT_BOLD);
        arrow.setPadding(0, Theme.dpToPx(getContext(), 10), 0, 0);
        card.addView(arrow);

        card.setOnClickListener(onClickListener);
        return card;
    }

    private View createClayQuickActionButton(String text, int accentColor, OnClickListener onClickListener) {
        TextView btn = new TextView(getContext());
        btn.setText(text);
        btn.setTextColor(Theme.TEXT_PRIMARY);
        btn.setTextSize(13f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        int padX = Theme.dpToPx(getContext(), 16);
        int padY = Theme.dpToPx(getContext(), 14);
        btn.setPadding(padX, padY, padX, padY);
        btn.setBackground(ClayStyle.createClayButton(getContext(), Theme.BG_CARD_ELEVATED, Theme.BG_CARD, 20));
        ClayStyle.applyClaySpringTouch(btn);

        LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        params.rightMargin = Theme.dpToPx(getContext(), 8);
        btn.setLayoutParams(params);
        btn.setOnClickListener(onClickListener);
        return btn;
    }

    private View createLiveRecentActivityCard() {
        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(VERTICAL);
        container.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 20));
        int pad = Theme.dpToPx(getContext(), 14);
        container.setPadding(pad, pad, pad, pad);

        List<LiveAgentEngine.RecentAction> actions = LiveAgentEngine.getInstance(getContext()).getRecentActions();
        if (actions.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText("No recent actions. Speak or type instructions to execute.");
            empty.setTextColor(Theme.TEXT_MUTED);
            empty.setTextSize(12f);
            container.addView(empty);
        } else {
            for (int i = 0; i < actions.size(); i++) {
                LiveAgentEngine.RecentAction a = actions.get(i);
                container.addView(createActivityItem(a.icon, a.title, a.timeText, a.color));
                if (i < actions.size() - 1) {
                    container.addView(createDivider());
                }
            }
        }
        return container;
    }

    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(Theme.TEXT_PRIMARY);
        tv.setTextSize(16f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 10));
        return tv;
    }

    private View createActivityItem(String iconText, String titleText, String timeText, int iconColor) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 8));

        TextView icon = new TextView(getContext());
        icon.setText(iconText);
        icon.setTextSize(16f);
        icon.setTextColor(iconColor);
        int iconSize = Theme.dpToPx(getContext(), 34);
        icon.setLayoutParams(new LayoutParams(iconSize, iconSize));
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Color.BLACK, 10));
        row.addView(icon);

        LinearLayout texts = new LinearLayout(getContext());
        texts.setOrientation(VERTICAL);
        texts.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f));
        texts.setPadding(Theme.dpToPx(getContext(), 12), 0, 0, 0);

        TextView title = new TextView(getContext());
        title.setText(titleText);
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(13f);

        TextView time = new TextView(getContext());
        time.setText(timeText);
        time.setTextColor(Theme.TEXT_MUTED);
        time.setTextSize(11f);

        texts.addView(title);
        texts.addView(time);
        row.addView(texts);

        return row;
    }

    private View createDivider() {
        View line = new View(getContext());
        line.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, Theme.dpToPx(getContext(), 1)));
        line.setBackgroundColor(Theme.BORDER_SUBTLE);
        return line;
    }

    private Activity getActivity() {
        Context ctx = getContext();
        while (ctx instanceof ContextWrapper) {
            if (ctx instanceof Activity) return (Activity) ctx;
            ctx = ((ContextWrapper) ctx).getBaseContext();
        }
        return null;
    }
}
