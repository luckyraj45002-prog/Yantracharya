package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Area 4 & 5: Lucky and Anya Chat Screens matching design/mockups/app-shell-v1.png
 */
public class ChatView extends LinearLayout {

    public interface OnChatBackListener {
        void onBackFromChat();
        void onRequestVoiceInput();
        void onAgentReply(String replyText);
    }

    public static final int AGENT_LUCKY = 1;
    public static final int AGENT_ANYA = 2;

    private final int agentType;
    private final OnChatBackListener listener;
    private final List<ChatMessage> messages = new ArrayList<>();
    private LinearLayout messageContainer;
    private ScrollView scrollView;
    private EditText inputField;
    private LinearLayout typingIndicator;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public static class ChatMessage {
        public final boolean isUser;
        public final String text;
        public final String timestamp;

        public ChatMessage(boolean isUser, String text, String timestamp) {
            this.isUser = isUser;
            this.text = text;
            this.timestamp = timestamp;
        }
    }

    public ChatView(Context context, int agentType, OnChatBackListener listener) {
        super(context);
        this.agentType = agentType;
        this.listener = listener;
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        boolean isLucky = (agentType == AGENT_LUCKY);
        int accentColor = isLucky ? Theme.ACCENT_LUCKY : Theme.ACCENT_ANYA;
        String agentName = isLucky ? "Lucky" : "Anya";
        String agentRole = isLucky ? "Desktop Agent" : "Mobile Agent";
        String warningText = isLucky
                ? "⚠️ Demo mode — not connected to a device"
                : "⚠️ Demo mode — not connected to a physical phone";

        // 1. Header Bar
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10));
        header.setBackgroundColor(Theme.BG_SURFACE);

        TextView backBtn = new TextView(getContext());
        backBtn.setText("←");
        backBtn.setTextColor(Theme.TEXT_PRIMARY);
        backBtn.setTextSize(22f);
        backBtn.setPadding(0, 0, Theme.dpToPx(getContext(), 14), 0);
        backBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onBackFromChat();
            }
        });
        header.addView(backBtn);

        // Agent Avatar Icon
        TextView avatarIcon = new TextView(getContext());
        avatarIcon.setText(isLucky ? "💻" : "🤖");
        avatarIcon.setTextSize(16f);
        avatarIcon.setGravity(Gravity.CENTER);
        int avSize = Theme.dpToPx(getContext(), 34);
        avatarIcon.setLayoutParams(new LayoutParams(avSize, avSize));
        avatarIcon.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, accentColor, avSize / 2f, 1));
        header.addView(avatarIcon);

        LinearLayout titles = new LinearLayout(getContext());
        titles.setOrientation(VERTICAL);
        titles.setPadding(Theme.dpToPx(getContext(), 10), 0, 0, 0);

        TextView nameTv = new TextView(getContext());
        nameTv.setText(agentName);
        nameTv.setTextColor(Theme.TEXT_PRIMARY);
        nameTv.setTextSize(16f);
        nameTv.setTypeface(Typeface.DEFAULT_BOLD);

        TextView roleTv = new TextView(getContext());
        roleTv.setText(agentRole);
        roleTv.setTextColor(Theme.TEXT_SECONDARY);
        roleTv.setTextSize(11f);

        titles.addView(nameTv);
        titles.addView(roleTv);
        header.addView(titles);

        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(0, 1, 1.0f));
        header.addView(spacer);

        TextView menuDots = new TextView(getContext());
        menuDots.setText("⋮");
        menuDots.setTextColor(Theme.TEXT_SECONDARY);
        menuDots.setTextSize(20f);
        header.addView(menuDots);

        addView(header);

        // 2. Warning / Reality Banner
        TextView banner = new TextView(getContext());
        banner.setText(warningText);
        banner.setTextColor(Theme.STATUS_AMBER);
        banner.setTextSize(11f);
        banner.setGravity(Gravity.CENTER);
        banner.setBackgroundColor(Color.parseColor("#1C1608"));
        int banPad = Theme.dpToPx(getContext(), 6);
        banner.setPadding(banPad, banPad, banPad, banPad);
        addView(banner);

        // 3. Scrollable Message Stream
        scrollView = new ScrollView(getContext());
        LayoutParams scrollParams = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollView.setLayoutParams(scrollParams);
        scrollView.setFillViewport(true);

        messageContainer = new LinearLayout(getContext());
        messageContainer.setOrientation(VERTICAL);
        int msgPad = Theme.dpToPx(getContext(), 14);
        messageContainer.setPadding(msgPad, msgPad, msgPad, msgPad);

        // Typing Indicator Container
        typingIndicator = new LinearLayout(getContext());
        typingIndicator.setOrientation(HORIZONTAL);
        typingIndicator.setGravity(Gravity.CENTER_VERTICAL);
        typingIndicator.setPadding(Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 6), Theme.dpToPx(getContext(), 12), Theme.dpToPx(getContext(), 6));
        typingIndicator.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 12), 1));
        LayoutParams typeParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        typeParams.topMargin = Theme.dpToPx(getContext(), 8);
        typingIndicator.setLayoutParams(typeParams);

        TextView typeText = new TextView(getContext());
        typeText.setText("● ● ●  " + agentName + " is typing...");
        typeText.setTextColor(Theme.TEXT_MUTED);
        typeText.setTextSize(12f);
        typingIndicator.addView(typeText);
        typingIndicator.setVisibility(GONE);

        // Seed initial mockup conversation
        seedMockupConversation(isLucky);

        scrollView.addView(messageContainer);
        addView(scrollView);

        // 4. Input Dock
        LinearLayout inputDock = new LinearLayout(getContext());
        inputDock.setOrientation(HORIZONTAL);
        inputDock.setGravity(Gravity.CENTER_VERTICAL);
        inputDock.setBackgroundColor(Theme.BG_SURFACE);
        int dockPad = Theme.dpToPx(getContext(), 10);
        inputDock.setPadding(dockPad, dockPad, dockPad, dockPad);

        inputField = new EditText(getContext());
        inputField.setHint("Type a message...");
        inputField.setHintTextColor(Theme.TEXT_MUTED);
        inputField.setTextColor(Theme.TEXT_PRIMARY);
        inputField.setTextSize(14f);
        inputField.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 20), 1));
        int inPadX = Theme.dpToPx(getContext(), 16);
        int inPadY = Theme.dpToPx(getContext(), 10);
        inputField.setPadding(inPadX, inPadY, inPadX, inPadY);
        LayoutParams inParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        inParams.rightMargin = Theme.dpToPx(getContext(), 8);
        inputField.setLayoutParams(inParams);
        inputDock.addView(inputField);

        // Mic Button
        TextView micBtn = new TextView(getContext());
        micBtn.setText("🎤");
        micBtn.setTextSize(16f);
        micBtn.setGravity(Gravity.CENTER);
        int btnSize = Theme.dpToPx(getContext(), 40);
        LayoutParams micParams = new LayoutParams(btnSize, btnSize);
        micParams.rightMargin = Theme.dpToPx(getContext(), 8);
        micBtn.setLayoutParams(micParams);
        micBtn.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, btnSize / 2f, 1));
        micBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onRequestVoiceInput();
            }
        });
        inputDock.addView(micBtn);

        // Send Button
        TextView sendBtn = new TextView(getContext());
        sendBtn.setText("➤");
        sendBtn.setTextColor(Color.WHITE);
        sendBtn.setTextSize(15f);
        sendBtn.setGravity(Gravity.CENTER);
        LayoutParams sendParams = new LayoutParams(btnSize, btnSize);
        sendBtn.setLayoutParams(sendParams);
        sendBtn.setBackground(Theme.createCardDrawable(Theme.COLOR_BLUE, Theme.COLOR_BLUE, btnSize / 2f, 0));
        sendBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMessage();
            }
        });
        inputDock.addView(sendBtn);

        addView(inputDock);
    }

    private void seedMockupConversation(boolean isLucky) {
        if (isLucky) {
            addMessage(true, "Can you help me research the latest AI trends?", "10:24 AM");
            addMessage(false, "Sure! Here are some of the latest AI trends:\n\n1. Multimodal AI\n2. Agentic AI systems\n3. Smaller, efficient models\n4. AI in scientific research\n\nWould you like a detailed report on any of these?", "10:24 AM");
        } else {
            addMessage(true, "What's the weather like today?", "10:32 AM");
            addMessage(false, "Today's weather is sunny with a high of 32°C and a low of 22°C.\n\nWould you like me to set a reminder for anything?", "10:32 AM");
        }
    }

    public void addMessage(boolean isUser, String text, String timestamp) {
        messages.add(new ChatMessage(isUser, text, timestamp));
        renderMessageItem(isUser, text, timestamp);
    }

    public void insertTranscribedText(String text) {
        if (inputField != null) {
            inputField.setText(text);
            inputField.setSelection(text.length());
        }
    }

    private void renderMessageItem(boolean isUser, String text, String timestamp) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(isUser ? Gravity.END : Gravity.START);
        LayoutParams rowParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = Theme.dpToPx(getContext(), 12);
        row.setLayoutParams(rowParams);

        LinearLayout bubble = new LinearLayout(getContext());
        bubble.setOrientation(VERTICAL);
        int pad = Theme.dpToPx(getContext(), 12);
        bubble.setPadding(pad, pad, pad, pad);
        int maxWidth = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);
        bubble.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        if (isUser) {
            bubble.setBackground(Theme.createCardDrawable(Theme.COLOR_BLUE, Theme.COLOR_BLUE, Theme.dpToPx(getContext(), 16), 0));
        } else {
            bubble.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 16), 1));
        }

        TextView msgTv = new TextView(getContext());
        msgTv.setText(text);
        msgTv.setTextColor(Theme.TEXT_PRIMARY);
        msgTv.setTextSize(14f);
        msgTv.setMaxWidth(maxWidth);
        bubble.addView(msgTv);

        // Reality label for agent replies
        if (!isUser) {
            TextView demoTag = new TextView(getContext());
            demoTag.setText("[DEMO / SIMULATED]");
            demoTag.setTextColor(Theme.STATUS_AMBER);
            demoTag.setTextSize(9f);
            demoTag.setTypeface(Typeface.DEFAULT_BOLD);
            demoTag.setPadding(0, Theme.dpToPx(getContext(), 6), 0, 0);
            bubble.addView(demoTag);
        }

        TextView timeTv = new TextView(getContext());
        timeTv.setText(timestamp);
        timeTv.setTextColor(isUser ? Color.parseColor("#B0D0FF") : Theme.TEXT_MUTED);
        timeTv.setTextSize(10f);
        timeTv.setGravity(isUser ? Gravity.END : Gravity.START);
        timeTv.setPadding(0, Theme.dpToPx(getContext(), 4), 0, 0);
        bubble.addView(timeTv);

        row.addView(bubble);

        // Remove indicator before adding new bubble, then re-append indicator
        messageContainer.removeView(typingIndicator);
        messageContainer.addView(row);
        messageContainer.addView(typingIndicator);

        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }

    private void sendMessage() {
        final String text = inputField.getText().toString().trim();
        if (text.isEmpty()) return;

        inputField.setText("");
        addMessage(true, text, "Now");

        // Show typing indicator
        typingIndicator.setVisibility(VISIBLE);
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });

        // Deterministic simulated agent reply after short delay
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                typingIndicator.setVisibility(GONE);
                boolean isLucky = (agentType == AGENT_LUCKY);
                String simulatedReply;
                if (isLucky) {
                    simulatedReply = "Processed request: \"" + text + "\".\n\nI have prepared a simulated plan and checked available resources.\n(Simulated response from Lucky Desktop Agent)";
                } else {
                    simulatedReply = "Got it! Regarding \"" + text + "\", I've logged the reminder to your local workspace.\n(Simulated response from Anya Mobile Agent)";
                }
                addMessage(false, simulatedReply, "Now");
                if (listener != null) {
                    listener.onAgentReply(simulatedReply);
                }
            }
        }, 1200);
    }
}
