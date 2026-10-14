package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Area 3: Main Dashboard / Home matching design/mockups/app-shell-v1.png
 */
public class DashboardView extends LinearLayout {

    public interface DashboardNavigationListener {
        void onOpenLuckyChat();
        void onOpenAnyaChat();
        void onNavigateTab(int tabIndex);
    }

    private final LocalStorage storage;
    private final DashboardNavigationListener navListener;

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
        content.setPadding(pad, pad, pad, Theme.dpToPx(getContext(), 32));

        // 1. Top Bar
        LinearLayout topBar = new LinearLayout(getContext());
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));

        TextView brandTitle = new TextView(getContext());
        brandTitle.setText("✦ Yantracharya");
        brandTitle.setTextColor(Theme.TEXT_PRIMARY);
        brandTitle.setTextSize(18f);
        brandTitle.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(brandTitle);

        View topSpacer = new View(getContext());
        topSpacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        topBar.addView(topSpacer);

        // Visible In-App OTA Update Button
        TextView updateBtn = new TextView(getContext());
        updateBtn.setText("⚡ Update");
        updateBtn.setTextColor(Theme.TEXT_SECONDARY);
        updateBtn.setTextSize(11f);
        updateBtn.setTypeface(Typeface.DEFAULT_BOLD);
        int updatePadX = Theme.dpToPx(getContext(), 10);
        int updatePadY = Theme.dpToPx(getContext(), 6);
        updateBtn.setPadding(updatePadX, updatePadY, updatePadX, updatePadY);
        updateBtn.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 14), 1));
        LayoutParams updateParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        updateParams.rightMargin = Theme.dpToPx(getContext(), 10);
        updateBtn.setLayoutParams(updateParams);
        updateBtn.setOnClickListener(new OnClickListener() {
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
        topBar.addView(updateBtn);

        // User Avatar Button
        TextView avatarView = new TextView(getContext());
        avatarView.setText("LR");
        avatarView.setTextColor(Theme.TEXT_PRIMARY);
        avatarView.setTextSize(12f);
        avatarView.setTypeface(Typeface.DEFAULT_BOLD);
        avatarView.setGravity(Gravity.CENTER);
        int avatarSize = Theme.dpToPx(getContext(), 34);
        avatarView.setLayoutParams(new LayoutParams(avatarSize, avatarSize));
        avatarView.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.ACCENT_LUCKY, avatarSize / 2f, 2));
        avatarView.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_PROFILE);
            }
        });
        topBar.addView(avatarView);
        content.addView(topBar);

        // 2. Greeting Header with Demo Badge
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
        greetingName.setTextSize(20f);
        greetingName.setTypeface(Typeface.DEFAULT_BOLD);

        TextView greetingEmail = new TextView(getContext());
        greetingEmail.setText(storage.getUserEmail());
        greetingEmail.setTextColor(Theme.TEXT_SECONDARY);
        greetingEmail.setTextSize(12f);

        userTexts.addView(greetingName);
        userTexts.addView(greetingEmail);
        greetingSection.addView(userTexts);

        // Auth Provider Badge (SUPABASE vs Demo Mode)
        boolean isSupabase = "SUPABASE".equalsIgnoreCase(storage.getAuthProvider());
        LinearLayout authBadge = new LinearLayout(getContext());
        authBadge.setOrientation(VERTICAL);
        authBadge.setGravity(Gravity.CENTER_HORIZONTAL);
        int badgePadX = Theme.dpToPx(getContext(), 10);
        int badgePadY = Theme.dpToPx(getContext(), 6);
        authBadge.setPadding(badgePadX, badgePadY, badgePadX, badgePadY);
        authBadge.setBackground(Theme.createCardDrawable(Color.parseColor("#0C241B"), Theme.STATUS_GREEN, Theme.dpToPx(getContext(), 14), 1));

        TextView badgeTitle = new TextView(getContext());
        badgeTitle.setText(isSupabase ? "● SUPABASE" : "● Demo Mode");
        badgeTitle.setTextColor(Theme.STATUS_GREEN);
        badgeTitle.setTextSize(11f);
        badgeTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView badgeSub = new TextView(getContext());
        badgeSub.setText(isSupabase ? "Live Session" : "Not connected to real");
        badgeSub.setTextColor(Theme.TEXT_MUTED);
        badgeSub.setTextSize(9f);

        authBadge.addView(badgeTitle);
        authBadge.addView(badgeSub);
        greetingSection.addView(authBadge);
        content.addView(greetingSection);

        // 3. Side-by-Side Agent Cards
        LinearLayout agentsRow = new LinearLayout(getContext());
        agentsRow.setOrientation(HORIZONTAL);
        agentsRow.setBaselineAligned(false);
        agentsRow.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 20));

        // Lucky Agent Card
        View luckyCard = createAgentCard(
                "Lucky",
                "Desktop / Hardware / Inference\nCentral Orchestrator",
                Theme.ACCENT_LUCKY,
                "💻",
                new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (navListener != null) navListener.onOpenLuckyChat();
                    }
                });
        LayoutParams luckyParams = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1.0f);
        luckyParams.rightMargin = Theme.dpToPx(getContext(), 8);
        luckyCard.setLayoutParams(luckyParams);
        agentsRow.addView(luckyCard);

        // Anya Agent Card
        View anyaCard = createAgentCard(
                "Anya",
                "Mobile / Phone /\nSmart Home",
                Theme.ACCENT_ANYA,
                "🤖",
                new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (navListener != null) navListener.onOpenAnyaChat();
                    }
                });
        LayoutParams anyaParams = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1.0f);
        anyaParams.leftMargin = Theme.dpToPx(getContext(), 8);
        anyaCard.setLayoutParams(anyaParams);
        agentsRow.addView(anyaCard);

        content.addView(agentsRow);

        // 4. Quick Actions
        TextView quickHeader = createSectionHeader("Quick Actions");
        content.addView(quickHeader);

        LinearLayout qaRow1 = new LinearLayout(getContext());
        qaRow1.setOrientation(HORIZONTAL);
        qaRow1.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 8));

        View btnTask = createQuickActionButton("☑  New Task", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_TODO);
            }
        });
        View btnProj = createQuickActionButton("📁  New Project", new OnClickListener() {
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

        View btnSkill = createQuickActionButton("⚡  Add Skill", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onNavigateTab(BottomNavBar.TAB_SKILLS);
            }
        });
        View btnChat = createQuickActionButton("💬  Open Chat", new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (navListener != null) navListener.onOpenAnyaChat();
            }
        });
        qaRow2.addView(btnSkill);
        qaRow2.addView(btnChat);
        content.addView(qaRow2);

        // 5. Recent Activity
        TextView recentHeader = createSectionHeader("Recent Activity");
        content.addView(recentHeader);

        LinearLayout recentList = new LinearLayout(getContext());
        recentList.setOrientation(VERTICAL);
        recentList.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 14), 1));
        recentList.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10));

        recentList.addView(createActivityItem("🌐", "Research AI papers (Scheduled Project)", "Today, 10:00 AM", Theme.ACCENT_LUCKY));
        recentList.addView(createDivider());
        recentList.addView(createActivityItem("☑", "Build app prototype (To-Do)", "Today, 9:30 AM", Theme.ACCENT_BLUE));
        recentList.addView(createDivider());
        recentList.addView(createActivityItem("⚡", "Added skill: Web Research", "Yesterday, 7:45 PM", Theme.STATUS_AMBER));

        content.addView(recentList);

        scrollView.addView(content);
        addView(scrollView);
    }

    private View createAgentCard(String name, String desc, int accentColor, String iconText, OnClickListener onClickListener) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(VERTICAL);
        int pad = Theme.dpToPx(getContext(), 16);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(Theme.createCardDrawable(Theme.BG_CARD, accentColor, Theme.dpToPx(getContext(), 16), 2));
        card.setClickable(true);
        card.setFocusable(true);

        TextView icon = new TextView(getContext());
        icon.setText(iconText);
        icon.setTextSize(26f);
        card.addView(icon);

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
        card.addView(sub);

        card.setOnClickListener(onClickListener);
        return card;
    }

    private View createQuickActionButton(String text, OnClickListener onClickListener) {
        LinearLayout btn = new LinearLayout(getContext());
        btn.setOrientation(HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        int padY = Theme.dpToPx(getContext(), 12);
        btn.setPadding(Theme.dpToPx(getContext(), 8), padY, Theme.dpToPx(getContext(), 8), padY);
        LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        params.rightMargin = Theme.dpToPx(getContext(), 4);
        params.leftMargin = Theme.dpToPx(getContext(), 4);
        btn.setLayoutParams(params);
        btn.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 12), 1));
        btn.setClickable(true);
        btn.setFocusable(true);

        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(Theme.TEXT_PRIMARY);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        btn.addView(tv);

        btn.setOnClickListener(onClickListener);
        return btn;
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
        int iconSize = Theme.dpToPx(getContext(), 32);
        icon.setLayoutParams(new LayoutParams(iconSize, iconSize));
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, iconSize / 2f, 1));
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
}
