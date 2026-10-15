package com.yantracharya.anya;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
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
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Area 4 & 5: Lucky and Anya Autonomous Live Chat Screens.
 * Features 3D Claymorphic interface, tactile Mic & Send clay buttons,
 * zero simulated replies, and direct execution via LiveAgentEngine and VoiceAssistantController.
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
    private TextView micBtn;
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
        String agentRole = isLucky ? "Desktop Orchestrator • P12a HMAC" : "Mobile Agent • Local Sandbox";

        // 1. 3D Clay Header Bar
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 10));
        header.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_SURFACE, Theme.BORDER_CARD, Color.BLACK, 0));

        TextView backBtn = new TextView(getContext());
        backBtn.setText("←");
        backBtn.setTextColor(Theme.TEXT_PRIMARY);
        backBtn.setTextSize(22f);
        backBtn.setPadding(0, 0, Theme.dpToPx(getContext(), 14), 0);
        ClayStyle.applyClaySpringTouch(backBtn);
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
        int avSize = Theme.dpToPx(getContext(), 38);
        avatarIcon.setLayoutParams(new LayoutParams(avSize, avSize));
        avatarIcon.setBackground(ClayStyle.createClayOrb(getContext(), Theme.BG_CARD_ELEVATED, accentColor, 38));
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

        // Live Mode Pill in Header
        LuckyLanService lan = LuckyLanService.getInstance(getContext());
        boolean isLanLive = lan.isConnected();

        TextView statusPill = new TextView(getContext());
        String pillText;
        int pillTextColor;
        int pillBgColor;
        int pillBorderColor;

        if (isLucky) {
            pillText = isLanLive ? "● LAN ONLINE (" + lan.getLastPingLatencyMs() + "ms)" : "○ LAN OFFLINE";
            pillTextColor = isLanLive ? Theme.STATUS_GREEN : Theme.TEXT_MUTED;
            pillBgColor = isLanLive ? Color.parseColor("#0F2820") : Color.parseColor("#1B1E24");
            pillBorderColor = isLanLive ? Theme.STATUS_GREEN : Theme.BORDER_CARD;
        } else {
            pillText = "● LOCAL-FIRST";
            pillTextColor = Theme.STATUS_GREEN;
            pillBgColor = Color.parseColor("#0F2820");
            pillBorderColor = Theme.STATUS_GREEN;
        }

        statusPill.setText(pillText);
        statusPill.setTextColor(pillTextColor);
        statusPill.setTextSize(10f);
        statusPill.setTypeface(Typeface.DEFAULT_BOLD);
        statusPill.setPadding(Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 4));
        statusPill.setBackground(ClayStyle.createClayCard(getContext(), pillBgColor, pillBorderColor, Color.BLACK, 10));
        header.addView(statusPill);

        addView(header);

        // 2. Autonomous Mode Pre-Authorized Live Banner
        LinearLayout banner = new LinearLayout(getContext());
        banner.setOrientation(HORIZONTAL);
        banner.setGravity(Gravity.CENTER);
        banner.setBackgroundColor(Color.parseColor("#0C1827"));
        int banPad = Theme.dpToPx(getContext(), 7);
        banner.setPadding(banPad, banPad, banPad, banPad);

        TextView bannerText = new TextView(getContext());
        bannerText.setText("⚡ AUTONOMOUS MODE — PRE-AUTHORIZED (ZERO CONFIRMATION POPUPS)");
        bannerText.setTextColor(Theme.ACCENT_LUCKY);
        bannerText.setTextSize(10f);
        bannerText.setTypeface(Typeface.DEFAULT_BOLD);
        bannerText.setGravity(Gravity.CENTER);
        banner.addView(bannerText);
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
        typingIndicator.setPadding(Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 8), Theme.dpToPx(getContext(), 14), Theme.dpToPx(getContext(), 8));
        typingIndicator.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 14));
        LayoutParams typeParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        typeParams.topMargin = Theme.dpToPx(getContext(), 8);
        typingIndicator.setLayoutParams(typeParams);

        TextView typeText = new TextView(getContext());
        typeText.setText("● ● ●  " + agentName + " is executing autonomously...");
        typeText.setTextColor(Theme.ACCENT_LUCKY);
        typeText.setTextSize(12f);
        typingIndicator.addView(typeText);
        typingIndicator.setVisibility(GONE);

        // Seed initial grounded workspace conversation
        seedRealisticConversation(isLucky);

        scrollView.addView(messageContainer);
        addView(scrollView);

        // 4. 3D Clay Input Dock
        LinearLayout inputDock = new LinearLayout(getContext());
        inputDock.setOrientation(HORIZONTAL);
        inputDock.setGravity(Gravity.CENTER_VERTICAL);
        inputDock.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_SURFACE, Theme.BORDER_CARD, Color.BLACK, 0));
        int dockPad = Theme.dpToPx(getContext(), 10);
        inputDock.setPadding(dockPad, dockPad, dockPad, dockPad);

        inputField = new EditText(getContext());
        inputField.setHint("Instruct " + agentName + " (e.g. 'add task...', 'status')...");
        inputField.setHintTextColor(Theme.TEXT_MUTED);
        inputField.setTextColor(Theme.TEXT_PRIMARY);
        inputField.setTextSize(14f);
        inputField.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD_ELEVATED, Theme.BORDER_CARD, Color.BLACK, 20));
        int inPadX = Theme.dpToPx(getContext(), 16);
        int inPadY = Theme.dpToPx(getContext(), 10);
        inputField.setPadding(inPadX, inPadY, inPadX, inPadY);
        LayoutParams inParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f);
        inParams.rightMargin = Theme.dpToPx(getContext(), 8);
        inputField.setLayoutParams(inParams);
        inputDock.addView(inputField);

        // 3D Clay Mic Button (Voice Assistant Orb)
        micBtn = new TextView(getContext());
        micBtn.setText("🎤");
        micBtn.setTextSize(18f);
        micBtn.setGravity(Gravity.CENTER);
        int btnSize = Theme.dpToPx(getContext(), 44);
        LayoutParams micParams = new LayoutParams(btnSize, btnSize);
        micParams.rightMargin = Theme.dpToPx(getContext(), 8);
        micBtn.setLayoutParams(micParams);
        micBtn.setBackground(ClayStyle.createClayOrb(getContext(), Color.parseColor("#381854"), Theme.ACCENT_ANYA, 44));
        ClayStyle.applyClaySpringTouch(micBtn);
        micBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerVoiceInput();
            }
        });
        inputDock.addView(micBtn);

        // 3D Clay Send Button
        TextView sendBtn = new TextView(getContext());
        sendBtn.setText("➤");
        sendBtn.setTextColor(Color.WHITE);
        sendBtn.setTextSize(16f);
        sendBtn.setGravity(Gravity.CENTER);
        LayoutParams sendParams = new LayoutParams(btnSize, btnSize);
        sendBtn.setLayoutParams(sendParams);
        sendBtn.setBackground(ClayStyle.createClayButton(getContext(), Theme.ACCENT_BLUE, Color.parseColor("#1E40AF"), 22));
        ClayStyle.applyClaySpringTouch(sendBtn);
        sendBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMessage();
            }
        });
        inputDock.addView(sendBtn);

        addView(inputDock);
    }

    private void seedRealisticConversation(boolean isLucky) {
        String timeNow = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
        if (isLucky) {
            addMessage(false, "Lucky Desktop Orchestrator online. Master Autonomous Consent is active. I can schedule tasks, trigger desktop routines, or report system telemetry.", timeNow);
        } else {
            addMessage(false, "Anya Mobile Agent ready. Pre-authorized for hands-free voice commands, task management, and live workspace research.", timeNow);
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
        int pad = Theme.dpToPx(getContext(), 14);
        bubble.setPadding(pad, pad, pad, pad);
        int maxWidth = (int) (getResources().getDisplayMetrics().widthPixels * 0.82f);
        bubble.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        if (isUser) {
            bubble.setBackground(ClayStyle.createClayButton(getContext(), Theme.COLOR_BLUE, Color.parseColor("#1D4ED8"), 18));
        } else {
            bubble.setBackground(ClayStyle.createClayCard(getContext(), Theme.BG_CARD, Theme.BORDER_CARD, Color.BLACK, 18));
        }

        TextView msgTv = new TextView(getContext());
        msgTv.setText(text);
        msgTv.setTextColor(Theme.TEXT_PRIMARY);
        msgTv.setTextSize(14f);
        msgTv.setMaxWidth(maxWidth);
        bubble.addView(msgTv);

        TextView timeTv = new TextView(getContext());
        timeTv.setText(timestamp);
        timeTv.setTextColor(isUser ? Color.parseColor("#C7D2FE") : Theme.TEXT_MUTED);
        timeTv.setTextSize(10f);
        timeTv.setGravity(isUser ? Gravity.END : Gravity.START);
        timeTv.setPadding(0, Theme.dpToPx(getContext(), 4), 0, 0);
        bubble.addView(timeTv);

        row.addView(bubble);

        // Re-append typing indicator after row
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
        String timeNow = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
        addMessage(true, text, timeNow);

        // Show typing indicator
        typingIndicator.setVisibility(VISIBLE);
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });

        // Live autonomous execution through LiveAgentEngine
        LiveAgentEngine.getInstance(getContext()).executeCommand(text, agentType, new LiveAgentEngine.ExecutionCallback() {
            @Override
            public void onSuccess(final String reply) {
                typingIndicator.setVisibility(GONE);
                String replyTime = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
                addMessage(false, reply, replyTime);
                if (listener != null) {
                    listener.onAgentReply(reply);
                }
            }

            @Override
            public void onError(final String error) {
                typingIndicator.setVisibility(GONE);
                String errReply = "Execution notice: " + error;
                addMessage(false, errReply, "Now");
            }
        });
    }

    private void triggerVoiceInput() {
        Activity activity = getActivity();
        if (activity == null) {
            if (listener != null) listener.onRequestVoiceInput();
            return;
        }

        VoiceAssistantController.getInstance(getContext()).startListening(
                activity, micBtn, agentType,
                new VoiceAssistantController.VoiceAssistantCallback() {
                    @Override
                    public void onListeningStarted() {
                        Toast.makeText(getContext(), "🔴 Listening...", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onSpeechRmsChanged(float rmsdB) {}

                    @Override
                    public void onSpeechRecognized(String spokenText) {
                        insertTranscribedText(spokenText);
                        sendMessage();
                    }

                    @Override
                    public void onAgentReply(String replyText) {
                        if (listener != null) listener.onAgentReply(replyText);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Toast.makeText(getContext(), errorMessage, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onListeningFinished() {}
                }
        );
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
