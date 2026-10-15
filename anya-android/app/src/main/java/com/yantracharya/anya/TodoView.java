package com.yantracharya.anya;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 6: To-Do Management matching design/mockups/app-shell-v1.png
 * Features: All/Todo/In Progress/Completed filters, search, priority dots, due date, complete/edit/delete, and add task dialog.
 */
public class TodoView extends FrameLayout {

    public interface OnBackClickListener {
        void onBackClicked();
    }

    private final LocalStorage storage;
    private final OnBackClickListener backListener;
    private LinearLayout taskListContainer;
    private String currentFilter = "All";
    private String searchQuery = "";

    public TodoView(Context context, LocalStorage storage, OnBackClickListener backListener) {
        super(context);
        this.storage = storage;
        this.backListener = backListener;
        init();
    }

    private void init() {
        removeAllViews();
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

        // Autonomous pre-authorized live badge
        TextView liveBadge = new TextView(getContext());
        liveBadge.setText("● AUTONOMOUS PRE-AUTHORIZED");
        liveBadge.setTextColor(Theme.STATUS_GREEN);
        liveBadge.setTextSize(10f);
        liveBadge.setTypeface(Typeface.DEFAULT_BOLD);
        liveBadge.setBackground(ClayStyle.createClayCard(getContext(), Color.parseColor("#0F2820"), Theme.STATUS_GREEN, Color.BLACK, 10));
        liveBadge.setPadding(Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4));
        header.addView(liveBadge);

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

            boolean active = f.equalsIgnoreCase(currentFilter);
            if (active) {
                chip.setBackground(ClayStyle.createClayButton(getContext(), Theme.COLOR_BLUE, Color.parseColor("#1D4ED8"), 16));
            } else {
                chip.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 16));
            }
            chip.setTextColor(active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
            ClayStyle.applyClaySpringTouch(chip);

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
        if (!searchQuery.isEmpty()) {
            searchEdit.setText(searchQuery);
            searchEdit.setSelection(searchQuery.length());
        }
        searchEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim();
                populateTasks();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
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
        ClayStyle.applyEntranceAnimation(root, 0);

        // 3D Clay Floating Action Button (+)
        TextView fab = new TextView(getContext());
        fab.setText("＋");
        fab.setTextSize(24f);
        fab.setTypeface(Typeface.DEFAULT_BOLD);
        fab.setTextColor(Color.WHITE);
        fab.setGravity(Gravity.CENTER);
        int fabSize = Theme.dpToPx(getContext(), 56);
        LayoutParams fabParams = new LayoutParams(fabSize, fabSize);
        fabParams.gravity = Gravity.BOTTOM | Gravity.END;
        fabParams.bottomMargin = Theme.dpToPx(getContext(), 16);
        fabParams.rightMargin = Theme.dpToPx(getContext(), 16);
        fab.setLayoutParams(fabParams);
        fab.setBackground(ClayStyle.createClayOrb(getContext(), Theme.ACCENT_ANYA, Theme.ACCENT_LUCKY, 56));
        ClayStyle.applyClaySpringTouch(fab);
        fab.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTaskDialog();
            }
        });
        addView(fab);
    }

    private void populateTasks() {
        taskListContainer.removeAllViews();
        try {
            final JSONArray arr = new JSONArray(storage.getTasksJson());
            for (int i = 0; i < arr.length(); i++) {
                final int index = i;
                final JSONObject task = arr.getJSONObject(i);
                final String status = task.optString("status", "Todo");

                // Filter matching
                if (!currentFilter.equals("All") && !status.equalsIgnoreCase(currentFilter)) {
                    continue;
                }

                final String title = task.optString("title");
                final String priority = task.optString("priority", "Low");
                final String dueDate = task.optString("dueDate", "");

                // Search query matching
                if (!searchQuery.isEmpty()) {
                    boolean matchTitle = title.toLowerCase().contains(searchQuery.toLowerCase());
                    boolean matchPri = priority.toLowerCase().contains(searchQuery.toLowerCase());
                    if (!matchTitle && !matchPri) continue;
                }

                int dotColor = Theme.TEXT_MUTED;
                if ("High".equalsIgnoreCase(priority)) dotColor = Theme.STATUS_RED;
                else if ("Medium".equalsIgnoreCase(priority)) dotColor = Theme.STATUS_AMBER;

                LinearLayout item = new LinearLayout(getContext());
                item.setOrientation(LinearLayout.HORIZONTAL);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 16));
                ClayStyle.applyClaySpringTouch(item);
                item.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 14));
                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                itemParams.bottomMargin = Theme.dpToPx(getContext(), 10);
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
                subTv.setText(priority + " • " + (dueDate.isEmpty() ? "No due date" : dueDate) + " • " + status);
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
                            arr.put(index, task);
                            storage.saveTasksJson(arr.toString());
                            populateTasks();
                        } catch (Exception ignored) {}
                    }
                });
                item.addView(check);

                // Tap on task item to Edit or Delete
                item.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showTaskOptionsDialog(arr, index, task);
                    }
                });

                taskListContainer.addView(item);
            }
        } catch (Exception ignored) {}
    }

    private void showTaskOptionsDialog(final JSONArray arr, final int index, final JSONObject task) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle(task.optString("title"));
        String[] options = {"Mark Todo", "Mark In Progress", "Mark Completed", "Edit Details", "Delete Task"};
        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    switch (which) {
                        case 0:
                            task.put("status", "Todo");
                            arr.put(index, task);
                            storage.saveTasksJson(arr.toString());
                            populateTasks();
                            break;
                        case 1:
                            task.put("status", "In Progress");
                            arr.put(index, task);
                            storage.saveTasksJson(arr.toString());
                            populateTasks();
                            break;
                        case 2:
                            task.put("status", "Completed");
                            arr.put(index, task);
                            storage.saveTasksJson(arr.toString());
                            populateTasks();
                            break;
                        case 3:
                            showEditTaskDialog(arr, index, task);
                            break;
                        case 4:
                            arr.remove(index);
                            storage.saveTasksJson(arr.toString());
                            populateTasks();
                            Toast.makeText(getContext(), "Task deleted", Toast.LENGTH_SHORT).show();
                            break;
                    }
                } catch (Exception ignored) {}
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showEditTaskDialog(final JSONArray arr, final int index, final JSONObject task) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Edit Task");

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(getContext(), 20);
        layout.setPadding(pad, pad, pad, pad);

        final EditText titleEt = new EditText(getContext());
        titleEt.setHint("Task Title");
        titleEt.setText(task.optString("title"));
        layout.addView(titleEt);

        final EditText priEt = new EditText(getContext());
        priEt.setHint("Priority (High / Medium / Low)");
        priEt.setText(task.optString("priority", "Medium"));
        layout.addView(priEt);

        final EditText dueEt = new EditText(getContext());
        dueEt.setHint("Due Date (e.g. Due tomorrow)");
        dueEt.setText(task.optString("dueDate", "Due tomorrow"));
        layout.addView(dueEt);

        builder.setView(layout);
        builder.setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    task.put("title", titleEt.getText().toString().trim());
                    task.put("priority", priEt.getText().toString().trim());
                    task.put("dueDate", dueEt.getText().toString().trim());
                    arr.put(index, task);
                    storage.saveTasksJson(arr.toString());
                    populateTasks();
                    Toast.makeText(getContext(), "Task updated", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showAddTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Add New Task");

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(getContext(), 20);
        layout.setPadding(pad, pad, pad, pad);

        final EditText titleEt = new EditText(getContext());
        titleEt.setHint("Task Title");
        layout.addView(titleEt);

        final EditText priEt = new EditText(getContext());
        priEt.setHint("Priority (High / Medium / Low)");
        priEt.setText("Medium");
        layout.addView(priEt);

        final EditText dueEt = new EditText(getContext());
        dueEt.setHint("Due Date (e.g. Due today)");
        dueEt.setText("Due tomorrow");
        layout.addView(dueEt);

        builder.setView(layout);
        builder.setPositiveButton("Create", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String title = titleEt.getText().toString().trim();
                if (title.isEmpty()) return;
                try {
                    JSONArray arr = new JSONArray(storage.getTasksJson());
                    JSONObject obj = new JSONObject();
                    obj.put("id", String.valueOf(System.currentTimeMillis()));
                    obj.put("title", title);
                    obj.put("priority", priEt.getText().toString().trim());
                    obj.put("dueDate", dueEt.getText().toString().trim());
                    obj.put("status", "Todo");
                    arr.put(obj);
                    storage.saveTasksJson(arr.toString());
                    populateTasks();
                    Toast.makeText(getContext(), "Task created", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
}
