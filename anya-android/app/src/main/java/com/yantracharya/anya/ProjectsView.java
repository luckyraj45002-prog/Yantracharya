package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 7: Scheduled Projects matching design/mockups/app-shell-v1.png
 */
public class ProjectsView extends LinearLayout {

    public interface OnProjectActionCallback {
        void onAddProject();
    }

    private final LocalStorage storage;
    private final OnProjectActionCallback callback;
    private String currentFilter = "All";
    private LinearLayout listContainer;

    public ProjectsView(Context context, LocalStorage storage, OnProjectActionCallback callback) {
        super(context);
        this.storage = storage;
        this.callback = callback;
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
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));

        TextView title = new TextView(getContext());
        title.setText("Scheduled Projects");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        header.addView(spacer);

        // Add Project + button
        TextView addBtn = new TextView(getContext());
        addBtn.setText("＋");
        addBtn.setTextColor(Theme.TEXT_PRIMARY);
        addBtn.setTextSize(18f);
        addBtn.setGravity(Gravity.CENTER);
        int addSize = Theme.dpToPx(getContext(), 32);
        addBtn.setLayoutParams(new LayoutParams(addSize, addSize));
        addBtn.setBackground(Theme.createCardDrawable(Theme.ACCENT_ANYA, Theme.ACCENT_ANYA, addSize / 2f, 0));
        addBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (callback != null) callback.onAddProject();
            }
        });
        header.addView(addBtn);

        addView(header);

        // Filter chips: All, Demo, Local, Connected
        HorizontalScrollView filterScroll = new HorizontalScrollView(getContext());
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 12));

        LinearLayout chipsRow = new LinearLayout(getContext());
        chipsRow.setOrientation(HORIZONTAL);
        String[] filters = {"All", "Demo", "Local", "Connected"};
        for (final String f : filters) {
            final TextView chip = new TextView(getContext());
            chip.setText(f);
            chip.setTextSize(13f);
            chip.setGravity(Gravity.CENTER);
            int chipPadX = Theme.dpToPx(getContext(), 16);
            int chipPadY = Theme.dpToPx(getContext(), 6);
            chip.setPadding(chipPadX, chipPadY, chipPadX, chipPadY);

            LayoutParams chipParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Theme.dpToPx(getContext(), 8);
            chip.setLayoutParams(chipParams);

            boolean active = f.equals(currentFilter);
            chip.setBackground(Theme.createCardDrawable(
                    active ? Theme.COLOR_BLUE : Theme.BG_CARD,
                    active ? Theme.COLOR_BLUE : Theme.BORDER_CARD,
                    Theme.dpToPx(getContext(), 16), 1));
            chip.setTextColor(active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);

            chip.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentFilter = f;
                    removeAllViews();
                    init();
                }
            });

            chipsRow.addView(chip);
        }
        filterScroll.addView(chipsRow);
        addView(filterScroll);

        // Scrollable list
        ScrollView scrollView = new ScrollView(getContext());
        scrollView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scrollView.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 80));

        listContainer = new LinearLayout(getContext());
        listContainer.setOrientation(VERTICAL);

        populateProjects();

        scrollView.addView(listContainer);
        addView(scrollView);
    }

    private void populateProjects() {
        listContainer.removeAllViews();
        try {
            JSONArray arr = new JSONArray(storage.getProjectsJson());
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject proj = arr.getJSONObject(i);
                String label = proj.optString("label", "Demo");
                if (!currentFilter.equals("All") && !label.equalsIgnoreCase(currentFilter)) {
                    continue;
                }

                String title = proj.optString("title");
                String schedule = proj.optString("schedule");
                String agent = proj.optString("agent");
                boolean enabled = proj.optBoolean("enabled", true);

                LinearLayout card = new LinearLayout(getContext());
                card.setOrientation(HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 14), 1));
                card.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14));
                LayoutParams cardParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                cardParams.bottomMargin = Theme.dpToPx(getContext(), 10);
                card.setLayoutParams(cardParams);

                LinearLayout texts = new LinearLayout(getContext());
                texts.setOrientation(VERTICAL);
                texts.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f));

                TextView titleTv = new TextView(getContext());
                titleTv.setText(title);
                titleTv.setTextColor(Theme.TEXT_PRIMARY);
                titleTv.setTextSize(14f);
                titleTv.setTypeface(Typeface.DEFAULT_BOLD);

                TextView schedTv = new TextView(getContext());
                schedTv.setText("⏱ " + schedule);
                schedTv.setTextColor(Theme.TEXT_SECONDARY);
                schedTv.setTextSize(11f);
                schedTv.setPadding(0, Theme.dpToPx(getContext(), 4), 0, Theme.dpToPx(getContext(), 4));

                TextView agentTv = new TextView(getContext());
                agentTv.setText("🤖 " + agent + " • " + label);
                agentTv.setTextColor(Theme.ACCENT_LUCKY);
                agentTv.setTextSize(11f);

                texts.addView(titleTv);
                texts.addView(schedTv);
                texts.addView(agentTv);
                card.addView(texts);

                // Switch toggle
                Switch toggle = new Switch(getContext());
                toggle.setChecked(enabled);
                card.addView(toggle);

                listContainer.addView(card);
            }
        } catch (Exception ignored) {}
    }
}
