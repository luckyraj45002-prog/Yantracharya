package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Reusable 5-tab Bottom Navigation Bar matching design/mockups/app-shell-v1.png
 */
public class BottomNavBar extends LinearLayout {

    public interface OnTabSelectedListener {
        void onTabSelected(int tabIndex);
    }

    public static final int TAB_HOME = 0;
    public static final int TAB_TODO = 1;
    public static final int TAB_PROJECTS = 2;
    public static final int TAB_SKILLS = 3;
    public static final int TAB_PROFILE = 4;

    private static final String[] TAB_LABELS = {"Home", "To-Do", "Projects", "Skills", "Profile"};
    private static final String[] TAB_ICONS = {"⌂", "☑", "📁", "✦", "👤"};

    private final LinearLayout[] tabContainers = new LinearLayout[5];
    private final TextView[] tabIconViews = new TextView[5];
    private final TextView[] tabLabelViews = new TextView[5];
    private int currentTab = TAB_HOME;
    private OnTabSelectedListener listener;

    public BottomNavBar(Context context) {
        super(context);
        init();
    }

    private void init() {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackgroundColor(Theme.BG_SURFACE);
        
        // Add subtle top border
        GradientDrawable borderDrawable = new GradientDrawable();
        borderDrawable.setColor(Theme.BG_SURFACE);
        borderDrawable.setStroke(Theme.dpToPx(getContext(), 1), Theme.BORDER_CARD);
        setBackground(borderDrawable);

        int padY = Theme.dpToPx(getContext(), 8);
        setPadding(0, padY, 0, padY);

        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout container = new LinearLayout(getContext());
            container.setOrientation(VERTICAL);
            container.setGravity(Gravity.CENTER);
            LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
            container.setLayoutParams(params);
            container.setClickable(true);
            container.setFocusable(true);

            TextView icon = new TextView(getContext());
            icon.setText(TAB_ICONS[i]);
            icon.setTextSize(18f);
            icon.setGravity(Gravity.CENTER);

            TextView label = new TextView(getContext());
            label.setText(TAB_LABELS[i]);
            label.setTextSize(11f);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Theme.dpToPx(getContext(), 2), 0, 0);

            container.addView(icon);
            container.addView(label);

            tabContainers[i] = container;
            tabIconViews[i] = icon;
            tabLabelViews[i] = label;

            container.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    setSelectedTab(index);
                    if (listener != null) {
                        listener.onTabSelected(index);
                    }
                }
            });

            addView(container);
        }

        updateTabStyles();
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setSelectedTab(int tabIndex) {
        if (tabIndex >= 0 && tabIndex < 5) {
            this.currentTab = tabIndex;
            updateTabStyles();
        }
    }

    public int getSelectedTab() {
        return currentTab;
    }

    private void updateTabStyles() {
        for (int i = 0; i < 5; i++) {
            boolean active = (i == currentTab);
            int color = active ? Theme.ACCENT_LUCKY : Theme.TEXT_MUTED;
            tabIconViews[i].setTextColor(color);
            tabLabelViews[i].setTextColor(color);
            tabLabelViews[i].setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }
}
