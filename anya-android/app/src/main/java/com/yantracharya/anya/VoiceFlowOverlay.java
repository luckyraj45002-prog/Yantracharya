package com.yantracharya.anya;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Area 11: Voice Input Flow matching design/mockups/app-shell-v1.png
 * States: 1. Tap to speak -> 2. Listening... -> 3. Transcribed bubble -> 4. Send
 */
public class VoiceFlowOverlay extends FrameLayout {

    public interface VoiceFlowListener {
        void onTranscriptionResult(String text);
        void onDismissVoiceOverlay();
    }

    private final VoiceFlowListener listener;
    private TextView micButton;
    private TextView statusText;
    private TextView transcriptBubble;
    private ValueAnimator pulseAnimator;
    private boolean isListening = false;

    public VoiceFlowOverlay(Context context, VoiceFlowListener listener) {
        super(context);
        this.listener = listener;
        init();
    }

    private void init() {
        setBackgroundColor(Color.parseColor("#E6090D16")); // dark backdrop
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setClickable(true);
        setFocusable(true);

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        LayoutParams contentParams = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        contentParams.gravity = Gravity.CENTER;
        content.setLayoutParams(contentParams);

        // Header Title
        TextView flowTitle = new TextView(getContext());
        flowTitle.setText("Voice Interaction");
        flowTitle.setTextColor(Theme.TEXT_PRIMARY);
        flowTitle.setTextSize(18f);
        flowTitle.setTypeface(Typeface.DEFAULT_BOLD);
        flowTitle.setGravity(Gravity.CENTER);
        flowTitle.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 8));
        content.addView(flowTitle);

        TextView realityTag = new TextView(getContext());
        realityTag.setText("[DEMO / SIMULATED VOICE ENGINE]");
        realityTag.setTextColor(Theme.STATUS_AMBER);
        realityTag.setTextSize(10f);
        realityTag.setTypeface(Typeface.DEFAULT_BOLD);
        realityTag.setGravity(Gravity.CENTER);
        realityTag.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 36));
        content.addView(realityTag);

        // Mic Button with Pulse Ring
        micButton = new TextView(getContext());
        micButton.setText("🎤");
        micButton.setTextSize(36f);
        micButton.setGravity(Gravity.CENTER);
        int micSize = Theme.dpToPx(getContext(), 88);
        LinearLayout.LayoutParams micParams = new LinearLayout.LayoutParams(micSize, micSize);
        micParams.bottomMargin = Theme.dpToPx(getContext(), 24);
        micButton.setLayoutParams(micParams);
        micButton.setBackground(Theme.createCardDrawable(Theme.BG_CARD_ELEVATED, Theme.ACCENT_ANYA, micSize / 2f, 3));
        micButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isListening) {
                    startListeningFlow();
                } else {
                    finishListeningFlow("Add a new task to my list");
                }
            }
        });
        content.addView(micButton);

        // Status text: "Tap the mic to speak" -> "Listening..."
        statusText = new TextView(getContext());
        statusText.setText("Tap the mic to speak");
        statusText.setTextColor(Theme.TEXT_SECONDARY);
        statusText.setTextSize(15f);
        statusText.setGravity(Gravity.CENTER);
        content.addView(statusText);

        // Transcript Bubble (mockup step 3)
        transcriptBubble = new TextView(getContext());
        transcriptBubble.setText("✔  \"Add a new task to my list\"");
        transcriptBubble.setTextColor(Theme.TEXT_PRIMARY);
        transcriptBubble.setTextSize(14f);
        transcriptBubble.setTypeface(Typeface.DEFAULT_BOLD);
        transcriptBubble.setGravity(Gravity.CENTER);
        int bubPadX = Theme.dpToPx(getContext(), 20);
        int bubPadY = Theme.dpToPx(getContext(), 12);
        transcriptBubble.setPadding(bubPadX, bubPadY, bubPadX, bubPadY);
        transcriptBubble.setBackground(Theme.createCardDrawable(Theme.BG_CARD, Theme.STATUS_GREEN, Theme.dpToPx(getContext(), 16), 2));
        LinearLayout.LayoutParams bubParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bubParams.topMargin = Theme.dpToPx(getContext(), 24);
        transcriptBubble.setLayoutParams(bubParams);
        transcriptBubble.setVisibility(GONE);
        content.addView(transcriptBubble);

        // Close / Dismiss
        TextView closeBtn = new TextView(getContext());
        closeBtn.setText("✕ Close");
        closeBtn.setTextColor(Theme.TEXT_MUTED);
        closeBtn.setTextSize(13f);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setPadding(0, Theme.dpToPx(getContext(), 40), 0, 0);
        closeBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pulseAnimator != null) pulseAnimator.cancel();
                if (listener != null) listener.onDismissVoiceOverlay();
            }
        });
        content.addView(closeBtn);

        addView(content);
    }

    public void startListeningFlow() {
        isListening = true;
        statusText.setText("Listening...");
        statusText.setTextColor(Theme.ACCENT_ANYA);
        transcriptBubble.setVisibility(GONE);

        // Pulse animation
        pulseAnimator = ValueAnimator.ofFloat(1.0f, 1.25f);
        pulseAnimator.setDuration(600);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float val = (float) animation.getAnimatedValue();
                micButton.setScaleX(val);
                micButton.setScaleY(val);
            }
        });
        pulseAnimator.start();

        // Simulate voice recognition capture after 2 seconds
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isListening) {
                    finishListeningFlow("Add a new task to my list");
                }
            }
        }, 2000);
    }

    public void finishListeningFlow(final String transcribedText) {
        isListening = false;
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            micButton.setScaleX(1.0f);
            micButton.setScaleY(1.0f);
        }

        statusText.setText("Transcribed");
        statusText.setTextColor(Theme.STATUS_GREEN);

        transcriptBubble.setText("✔  \"" + transcribedText + "\"");
        transcriptBubble.setVisibility(VISIBLE);

        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (listener != null) {
                    listener.onTranscriptionResult(transcribedText);
                }
            }
        }, 1200);
    }
}
