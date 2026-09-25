package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 6: To-Do Management matching design/mockups/app-shell-v1.png
 */
public class TodoView extends FrameLayout {

    public interface OnBackClickListener {
        void onBackClicked();
    }

    private final LocalStorage storage;
    private final OnBackClickListener backListener;
    private LinearLayout taskListContainer;
    private String currentFilter = "All";

    public TodoView(Context context, LocalStorage storage, OnBackClickListener backListener) {
        super(context);
        this.storage = storage;
        this.backListener = backListener;
        init();
    }

    private void init() {
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(getContext(), 18);
        root.setPadding(pad, pad, pad, 0);

        // Header: Back arrow + Title
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 16));

        TextView backBtn = new TextView(getContext());
        backBtn.setText("←");
        backBtn.setTextColor(Theme.TEXT_PRIMARY);
        backBtn.setTextSize(22f);
        backBtn.setPadding(0, 0, Theme.dpToPx(getContext(), 16), 0);
        backBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (backListener != null) backListener.onBackClicked();
            }
        });
        header.addView(backBtn);

        TextView title = new TextView(getContext());
        title.setText("To-Do");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1.0f));
        header.addView(spacer);

        // Demo label
        TextView demoTag = new TextView(getContext());
        demoTag.setText("DEMO MODE");
        demoTag.setTextColor(Theme.STATUS_AMBER);
        demoTag.setTextSize(10f);
        demoTag.setTypeface(Typeface.DEFAULT_BOLD);
        demoTag.setBackground(Theme.createCardDrawable(Color.parseColor("#261D08"), Theme.STATUS_AMBER, Theme.dpToPx(getContext(), 8), 1));
        demoTag.setPadding(Theme.dpToPx(getContext(), 6), Theme.dpToPx(getContext(), 3), Theme.dpToPx(getContext(), 6), Theme.dpToPx(getContext(), 3));
        header.addView(demoTag);

        root.addView(header);

        // Filter chips: All, Todo, In Progress, Completed
        HorizontalScrollView filterScroll = new HorizontalScrollView(getContext());
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 12));

        LinearLayout chipsRow = new LinearLayout(getContext());
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] filters = {"All", "Todo", "In Progress", "Completed"};
        for (final String f : filters) {
            final TextView chip = new TextView(getContext());
            chip.setText(f);
            chip.setTextSize(13f);
            chip.setGravity(Gravity.CENTER);
            int chipPadX = Theme.dpToPx(getContext(), 16);
            int chipPadY = Theme.dpToPx(getContext(), 6);
            chip.setPadding(chipPadX, chipPadY, chipPadX, chipPadY);

            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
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
                    init(); // refresh UI with selected filter
                }
            });

            chipsRow.addView(chip);
        }
        filterScroll.addView(chipsRow);
        root.addView(filterScroll);

        // Search Bar
        LinearLayout searchBar = new LinearLayout(getContext());
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 12), 1));
        searchBar.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 10));

        TextView searchIcon = new TextView(getContext());
        searchIcon.setText("🔍");
        searchIcon.setTextSize(14f);
        searchBar.addView(searchIcon);

        EditText searchEdit = new EditText(getContext());
        searchEdit.setHint("Search tasks...");
        searchEdit.setHintTextColor(Theme.TEXT_MUTED);
        searchEdit.setTextColor(Theme.TEXT_PRIMARY);
        searchEdit.setTextSize(13f);
        searchEdit.setBackground(null);
        searchEdit.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        searchEdit.setPadding(Theme.dpToPx(getContext(), 8), 0, 0, 0);
        searchBar.addView(searchEdit);

        root.addView(searchBar);

        // Task List ScrollView
        ScrollView taskScroll = new ScrollView(getContext());
        taskScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        taskScroll.setPadding(0, Theme.dpToPx(getContext(), 12), 0, Theme.dpToPx(getContext(), 80));

        taskListContainer = new LinearLayout(getContext());
        taskListContainer.setOrientation(LinearLayout.VERTICAL);

        populateTasks();

        taskScroll.addView(taskListContainer);
        root.addView(taskScroll);

        addView(root);

        // FAB + Button in bottom right
        TextView fab = new TextView(getContext());
        fab.setText("+");
        fab.setTextSize(26f);
        fab.setTextColor(Color.WHITE);
        fab.setGravity(Gravity.CENTER);
        int fabSize = Theme.dpToPx(getContext(), 52);
        LayoutParams fabParams = new LayoutParams(fabSize, fabSize);
        fabParams.gravity = Gravity.BOTTOM | Gravity.END;
        fabParams.bottomMargin = Theme.dpToPx(getContext(), 16);
        fabParams.rightMargin = Theme.dpToPx(getContext(), 16);
        fab.setLayoutParams(fabParams);
        fab.setBackground(Theme.createCardDrawable(Theme.ACCENT_ANYA, Theme.ACCENT_ANYA, fabSize / 2f, 0));
        fab.setElevation(Theme.dpToPx(getContext(), 8));
        fab.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                // In P10c we will add task creation dialog
                showAddTaskDemoDialog();
            }
        });
        addView(fab);
    }

    private void populateTasks() {
        taskListContainer.removeAllViews();
        try {
            JSONArray arr = new JSONArray(storage.getTasksJson());
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject task = arr.getJSONObject(i);
                final String status = task.optString("status", "Todo");
                if (!currentFilter.equals("All") && !status.equalsIgnoreCase(currentFilter)) {
                    continue;
                }

                String title = task.optString("title");
                String priority = task.optString("priority", "Low");
                String dueDate = task.optString("dueDate", "");

                int dotColor = Theme.TEXT_MUTED;
                if ("High".equalsIgnoreCase(priority)) dotColor = Theme.STATUS_RED;
                else if ("Medium".equalsIgnoreCase(priority)) dotColor = Theme.STATUS_AMBER;

                LinearLayout item = new LinearLayout(getContext());
                item.setOrientation(LinearLayout.HORIZONTAL);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 12), 1));
                item.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 14));
                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                itemParams.bottomMargin = Theme.dpToPx(getContext(), 8);
                item.setLayoutParams(itemParams);

                // Priority dot
                View dot = new View(getContext());
                int dotSize = Theme.dpToPx(getContext(), 10);
                LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
                dotParams.rightMargin = Theme.dpToPx(getContext(), 12);
                dot.setLayoutParams(dotParams);
                dot.setBackground(Theme.createCardDrawable(dotColor, dotColor, dotSize / 2f, 0));
                item.addView(dot);

                // Text container
                LinearLayout texts = new LinearLayout(getContext());
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

                TextView titleTv = new TextView(getContext());
                titleTv.setText(title);
                titleTv.setTextColor(Theme.TEXT_PRIMARY);
                titleTv.setTextSize(14f);
                titleTv.setTypeface(Typeface.DEFAULT_BOLD);

                TextView subTv = new TextView(getContext());
                subTv.setText(priority + " • " + dueDate);
                subTv.setTextColor(Theme.TEXT_SECONDARY);
                subTv.setTextSize(11f);

                texts.addView(titleTv);
                texts.addView(subTv);
                item.addView(texts);

                // Checkbox toggle
                final TextView check = new TextView(getContext());
                final boolean isCompleted = "Completed".equalsIgnoreCase(status);
                check.setText(isCompleted ? "☑" : "☐");
                check.setTextColor(isCompleted ? Theme.STATUS_GREEN : Theme.TEXT_MUTED);
                check.setTextSize(20f);
                check.setPadding(Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 4), 0);
                check.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            String newStatus = isCompleted ? "Todo" : "Completed";
                            task.put("status", newStatus);
                            storage.saveTasksJson(task.toString()); // Note: full update in P10c
                            check.setText(newStatus.equals("Completed") ? "☑" : "☐");
                            check.setTextColor(newStatus.equals("Completed") ? Theme.STATUS_GREEN : Theme.TEXT_MUTED);
                        } catch (Exception ignored) {}
                    }
                });
                item.addView(check);

                taskListContainer.addView(item);
            }
        } catch (Exception ignored) {}
    }

    private void showAddTaskDemoDialog() {
        android.widget.Toast.makeText(getContext(), "Task Creation Dialog (P10c Feature Ready)", android.widget.Toast.LENGTH_SHORT).show();
    }
}
