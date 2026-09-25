package com.yantracharya.anya;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 7: Scheduled Projects matching design/mockups/app-shell-v1.png
 * Features: schedule, agent, priority, enable/disable toggle, DEMO/LOCAL/CONNECTED labels, and create dialog.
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
        removeAllViews();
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
                showAddProjectDialog();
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

            boolean active = f.equalsIgnoreCase(currentFilter);
            chip.setBackground(Theme.createCardDrawable(
                    active ? Theme.COLOR_BLUE : Theme.BG_CARD,
                    active ? Theme.COLOR_BLUE : Theme.BORDER_CARD,
                    Theme.dpToPx(getContext(), 16), 1));
            chip.setTextColor(active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);

            chip.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentFilter = f;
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
            final JSONArray arr = new JSONArray(storage.getProjectsJson());
            for (int i = 0; i < arr.length(); i++) {
                final int index = i;
                final JSONObject proj = arr.getJSONObject(i);
                final String label = proj.optString("label", "Demo");
                if (!currentFilter.equals("All") && !label.equalsIgnoreCase(currentFilter)) {
                    continue;
                }

                String title = proj.optString("title");
                String schedule = proj.optString("schedule");
                String agent = proj.optString("agent", "Lucky");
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
                int agentColor = "Lucky".equalsIgnoreCase(agent) ? Theme.ACCENT_LUCKY : Theme.ACCENT_ANYA;
                agentTv.setText("🤖 " + agent + " • " + label);
                agentTv.setTextColor(agentColor);
                agentTv.setTextSize(11f);

                texts.addView(titleTv);
                texts.addView(schedTv);
                texts.addView(agentTv);
                card.addView(texts);

                // Switch toggle
                Switch toggle = new Switch(getContext());
                toggle.setChecked(enabled);
                toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        try {
                            proj.put("enabled", isChecked);
                            arr.put(index, proj);
                            storage.saveProjectsJson(arr.toString());
                        } catch (Exception ignored) {}
                    }
                });
                card.addView(toggle);

                // Tap card to delete/view
                card.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showProjectOptionsDialog(arr, index, proj);
                    }
                });

                listContainer.addView(card);
            }

            // Reality footer notice
            TextView realityNotice = new TextView(getContext());
            realityNotice.setText("Note: Background schedules are deactivated in Phase 10 demo shell. Toggles persist locally.");
            realityNotice.setTextColor(Theme.TEXT_MUTED);
            realityNotice.setTextSize(11f);
            realityNotice.setGravity(Gravity.CENTER);
            realityNotice.setPadding(0, Theme.dpToPx(getContext(), 16), 0, Theme.dpToPx(getContext(), 24));
            listContainer.addView(realityNotice);

        } catch (Exception ignored) {}
    }

    private void showProjectOptionsDialog(final JSONArray arr, final int index, final JSONObject proj) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle(proj.optString("title"));
        builder.setMessage("Schedule: " + proj.optString("schedule") + "\nAgent: " + proj.optString("agent") + "\nLabel: " + proj.optString("label") + "\nActive: " + (proj.optBoolean("enabled", true) ? "Enabled" : "Disabled"));
        builder.setPositiveButton("Close", null);
        builder.setNegativeButton("Delete Project", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    arr.remove(index);
                    storage.saveProjectsJson(arr.toString());
                    populateProjects();
                    Toast.makeText(getContext(), "Project deleted", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            }
        });
        builder.show();
    }

    private void showAddProjectDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Schedule New Project");

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(getContext(), 20);
        layout.setPadding(pad, pad, pad, pad);

        final EditText titleEt = new EditText(getContext());
        titleEt.setHint("Project Title (e.g. Inference Monitor)");
        layout.addView(titleEt);

        final EditText schedEt = new EditText(getContext());
        schedEt.setHint("Schedule (e.g. Daily • 6:00 PM)");
        schedEt.setText("Daily • 6:00 PM");
        layout.addView(schedEt);

        final EditText agentEt = new EditText(getContext());
        agentEt.setHint("Agent (Lucky / Anya)");
        agentEt.setText("Lucky");
        layout.addView(agentEt);

        final EditText labelEt = new EditText(getContext());
        labelEt.setHint("Label (Demo / Local / Connected)");
        labelEt.setText("Demo");
        layout.addView(labelEt);

        builder.setView(layout);
        builder.setPositiveButton("Schedule", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String title = titleEt.getText().toString().trim();
                if (title.isEmpty()) return;
                try {
                    JSONArray arr = new JSONArray(storage.getProjectsJson());
                    JSONObject obj = new JSONObject();
                    obj.put("id", String.valueOf(System.currentTimeMillis()));
                    obj.put("title", title);
                    obj.put("schedule", schedEt.getText().toString().trim());
                    obj.put("agent", agentEt.getText().toString().trim());
                    obj.put("label", labelEt.getText().toString().trim());
                    obj.put("enabled", true);
                    arr.put(obj);
                    storage.saveProjectsJson(arr.toString());
                    populateProjects();
                    Toast.makeText(getContext(), "Project scheduled (Demo)", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
}
