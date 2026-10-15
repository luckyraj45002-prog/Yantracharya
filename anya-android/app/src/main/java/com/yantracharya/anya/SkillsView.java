package com.yantracharya.anya;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 8: Skills Management matching design/mockups/app-shell-v1.png
 */
public class SkillsView extends LinearLayout {

    public interface OnSkillsActionListener {
        void onOpenAddSkillModal();
    }

    private final LocalStorage storage;
    private final OnSkillsActionListener listener;
    private LinearLayout listContainer;

    public SkillsView(Context context, LocalStorage storage, OnSkillsActionListener listener) {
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
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));

        TextView title = new TextView(getContext());
        title.setText("Skills");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        header.addView(spacer);

        // Add Skill + button
        TextView addBtn = new TextView(getContext());
        addBtn.setText("＋");
        addBtn.setTextColor(Color.WHITE);
        addBtn.setTextSize(18f);
        addBtn.setTypeface(Typeface.DEFAULT_BOLD);
        addBtn.setGravity(Gravity.CENTER);
        int addSize = Theme.dpToPx(getContext(), 36);
        addBtn.setLayoutParams(new LayoutParams(addSize, addSize));
        addBtn.setBackground(ClayStyle.createClayOrb(getContext(), Theme.ACCENT_ANYA, Theme.ACCENT_LUCKY, 36));
        ClayStyle.applyClaySpringTouch(addBtn);
        addBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onOpenAddSkillModal();
            }
        });
        header.addView(addBtn);

        addView(header);

        // Scrollable skills list
        ScrollView scrollView = new ScrollView(getContext());
        scrollView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scrollView.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 80));

        listContainer = new LinearLayout(getContext());
        listContainer.setOrientation(VERTICAL);

        populateSkills();

        scrollView.addView(listContainer);
        addView(scrollView);
    }

    public void refresh() {
        populateSkills();
    }

    private void populateSkills() {
        listContainer.removeAllViews();
        try {
            final JSONArray arr = new JSONArray(storage.getSkillsJson());
            for (int i = 0; i < arr.length(); i++) {
                final int index = i;
                final JSONObject skill = arr.getJSONObject(i);
                final String name = skill.optString("name");
                final String desc = skill.optString("description");
                final String action = skill.optString("action");

                LinearLayout card = new LinearLayout(getContext());
                card.setOrientation(HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 18));
                ClayStyle.applyClaySpringTouch(card);
                card.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14));
                LayoutParams cardParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                cardParams.bottomMargin = Theme.dpToPx(getContext(), 10);
                card.setLayoutParams(cardParams);

                LinearLayout texts = new LinearLayout(getContext());
                texts.setOrientation(VERTICAL);
                texts.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f));

                TextView titleTv = new TextView(getContext());
                titleTv.setText(name);
                titleTv.setTextColor(Theme.TEXT_PRIMARY);
                titleTv.setTextSize(14f);
                titleTv.setTypeface(Typeface.DEFAULT_BOLD);

                TextView descTv = new TextView(getContext());
                descTv.setText(desc);
                descTv.setTextColor(Theme.TEXT_SECONDARY);
                descTv.setTextSize(12f);
                descTv.setPadding(0, Theme.dpToPx(getContext(), 4), 0, 0);

                texts.addView(titleTv);
                texts.addView(descTv);
                card.addView(texts);

                // [Try] button
                // [Execute Skill] button
                TextView tryBtn = new TextView(getContext());
                tryBtn.setText("Execute");
                tryBtn.setTextColor(Color.WHITE);
                tryBtn.setTextSize(12f);
                tryBtn.setTypeface(Typeface.DEFAULT_BOLD);
                tryBtn.setGravity(Gravity.CENTER);
                int padX = Theme.dpToPx(getContext(), 14);
                int padY = Theme.dpToPx(getContext(), 8);
                tryBtn.setPadding(padX, padY, padX, padY);
                tryBtn.setBackground(ClayStyle.createClayButton(getContext(), Theme.COLOR_BLUE, Color.parseColor("#1D4ED8"), 12));
                ClayStyle.applyClaySpringTouch(tryBtn);
                tryBtn.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        executeSkillLive(name, action);
                    }
                });
                card.addView(tryBtn);

                // [Delete] icon
                TextView delBtn = new TextView(getContext());
                delBtn.setText("🗑");
                delBtn.setTextColor(Theme.TEXT_MUTED);
                delBtn.setTextSize(14f);
                delBtn.setPadding(Theme.dpToPx(getContext(), 10), 0, 0, 0);
                delBtn.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            arr.remove(index);
                            storage.saveSkillsJson(arr.toString());
                            populateSkills();
                            Toast.makeText(getContext(), "Skill removed", Toast.LENGTH_SHORT).show();
                        } catch (Exception ignored) {}
                    }
                });
                card.addView(delBtn);

                listContainer.addView(card);
            }
        } catch (Exception ignored) {}
    }

    private void executeSkillLive(final String skillName, final String action) {
        Toast.makeText(getContext(), "Executing skill \"" + skillName + "\" autonomously...", Toast.LENGTH_SHORT).show();
        LiveAgentEngine.getInstance(getContext()).executeCommand(
                "research " + skillName,
                ChatView.AGENT_ANYA,
                new LiveAgentEngine.ExecutionCallback() {
                    @Override
                    public void onSuccess(String reply) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
                        builder.setTitle("⚡ " + skillName + " (Autonomous Execution)");
                        builder.setMessage("Pipeline: " + (action.isEmpty() ? "Analyze -> Synthesize -> Report" : action)
                                + "\n\nResult:\n" + reply);
                        builder.setPositiveButton("Done", null);
                        builder.show();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(getContext(), "Skill execution error: " + error, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }
}
