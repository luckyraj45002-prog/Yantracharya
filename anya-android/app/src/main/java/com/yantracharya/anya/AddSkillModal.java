package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Area 9: Add Skill (Modal) matching design/mockups/app-shell-v1.png
 */
public class AddSkillModal extends FrameLayout {

    public interface OnSkillSavedListener {
        void onSkillSaved();
        void onDismiss();
    }

    private final LocalStorage storage;
    private final OnSkillSavedListener listener;

    public AddSkillModal(Context context, LocalStorage storage, OnSkillSavedListener listener) {
        super(context);
        this.storage = storage;
        this.listener = listener;
        init();
    }

    private void init() {
        setBackgroundColor(Color.parseColor("#CC000000")); // dark dimmed overlay
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setClickable(true);
        setFocusable(true);

        // Dialog container centered
        LinearLayout dialog = new LinearLayout(getContext());
        dialog.setOrientation(LinearLayout.VERTICAL);
        dialog.setBackground(Theme.createCardDrawable(Theme.BG_DARK, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 16), 2));
        int pad = Theme.dpToPx(getContext(), 20);
        dialog.setPadding(pad, pad, pad, pad);

        LayoutParams dialogParams = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dialogParams.gravity = Gravity.CENTER;
        dialogParams.leftMargin = Theme.dpToPx(getContext(), 20);
        dialogParams.rightMargin = Theme.dpToPx(getContext(), 20);
        dialog.setLayoutParams(dialogParams);

        // Header: Title + Close X
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));

        TextView title = new TextView(getContext());
        title.setText("Add New Skill");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1.0f));
        header.addView(spacer);

        TextView closeBtn = new TextView(getContext());
        closeBtn.setText("✕");
        closeBtn.setTextColor(Theme.TEXT_SECONDARY);
        closeBtn.setTextSize(18f);
        closeBtn.setPadding(Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 8));
        closeBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onDismiss();
            }
        });
        header.addView(closeBtn);
        dialog.addView(header);

        // Field 1: Skill Name
        TextView nameLabel = createFieldLabel("Skill Name *");
        dialog.addView(nameLabel);
        final EditText nameInput = createInputField("e.g. Web Research", false);
        dialog.addView(nameInput);

        // Field 2: Description
        TextView descLabel = createFieldLabel("Description *");
        dialog.addView(descLabel);
        final EditText descInput = createInputField("e.g. Find and summarize latest AI research...", true);
        dialog.addView(descInput);

        // Field 3: Action
        TextView actionLabel = createFieldLabel("Action (optional)");
        dialog.addView(actionLabel);
        final EditText actionInput = createInputField("e.g. Search -> Summarize -> Report", false);
        dialog.addView(actionInput);

        // Save Button
        TextView saveBtn = new TextView(getContext());
        saveBtn.setText("Save Skill");
        saveBtn.setTextColor(Theme.TEXT_PRIMARY);
        saveBtn.setTextSize(15f);
        saveBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveBtn.setGravity(Gravity.CENTER);
        int btnPadY = Theme.dpToPx(getContext(), 14);
        saveBtn.setPadding(0, btnPadY, 0, btnPadY);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.topMargin = Theme.dpToPx(getContext(), 20);
        saveBtn.setLayoutParams(btnParams);
        saveBtn.setBackground(Theme.createGradient(Theme.COLOR_BLUE, Theme.ACCENT_ANYA, Theme.dpToPx(getContext(), 12), GradientDrawable.Orientation.LEFT_RIGHT));
        saveBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = nameInput.getText().toString().trim();
                String desc = descInput.getText().toString().trim();
                String action = actionInput.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(getContext(), "Please enter a skill name", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    JSONArray arr = new JSONArray(storage.getSkillsJson());
                    JSONObject newObj = new JSONObject();
                    newObj.put("id", String.valueOf(System.currentTimeMillis()));
                    newObj.put("name", name);
                    newObj.put("description", desc);
                    newObj.put("action", action);
                    arr.put(newObj);
                    storage.saveSkillsJson(arr.toString());

                    Toast.makeText(getContext(), "Skill added successfully", Toast.LENGTH_SHORT).show();
                    if (listener != null) listener.onSkillSaved();
                } catch (Exception e) {
                    Toast.makeText(getContext(), "Failed to save skill", Toast.LENGTH_SHORT).show();
                }
            }
        });
        dialog.addView(saveBtn);

        addView(dialog);
    }

    private TextView createFieldLabel(String text) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(Theme.TEXT_SECONDARY);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, Theme.dpToPx(getContext(), 10), 0, Theme.dpToPx(getContext(), 6));
        return tv;
    }

    private EditText createInputField(String placeholder, boolean multiline) {
        EditText et = new EditText(getContext());
        et.setHint(placeholder);
        et.setHintTextColor(Theme.TEXT_MUTED);
        et.setTextColor(Theme.TEXT_PRIMARY);
        et.setTextSize(13f);
        et.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 8), 1));
        int pad = Theme.dpToPx(getContext(), 12);
        et.setPadding(pad, pad, pad, pad);
        if (multiline) {
            et.setLines(3);
            et.setGravity(Gravity.TOP | Gravity.START);
        } else {
            et.setSingleLine(true);
        }
        return et;
    }
}
