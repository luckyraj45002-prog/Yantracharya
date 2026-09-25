package com.yantracharya.anya;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Animated dark-themed dashboard for Anya.
 */
public class MainActivity extends Activity {
    
    private int currentState = 0; // 0: Disconnected, 1: Connecting, 2: Connected
    private View statusDot;
    private TextView statusText;
    private ValueAnimator pulseAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Root Layout
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        root.setPadding(60, 100, 60, 60);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Header
        TextView header = new TextView(this);
        header.setText("Anya Dashboard");
        header.setTextColor(Color.WHITE);
        header.setTextSize(32f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        
        // Status Card
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.HORIZONTAL);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setPadding(50, 60, 50, 60);
        
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#1E1E1E"));
        cardBg.setCornerRadius(30f);
        cardBg.setStroke(2, Color.parseColor("#333333"));
        statusCard.setBackground(cardBg);
        
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = 80;
        statusCard.setLayoutParams(cardParams);
        statusCard.setElevation(10f);

        // Status Dot
        statusDot = new View(this);
        int dotSize = 40;
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
        dotParams.rightMargin = 40;
        statusDot.setLayoutParams(dotParams);
        
        // Status Text
        statusText = new TextView(this);
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(20f);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        
        statusCard.addView(statusDot);
        statusCard.addView(statusText);
        
        // Action Card
        LinearLayout actionCard = new LinearLayout(this);
        actionCard.setOrientation(LinearLayout.VERTICAL);
        actionCard.setPadding(50, 50, 50, 50);
        actionCard.setBackground(cardBg);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 
                ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.topMargin = 40;
        actionCard.setLayoutParams(actionParams);
        actionCard.setElevation(10f);
        
        TextView actionTitle = new TextView(this);
        actionTitle.setText("System Operations");
        actionTitle.setTextColor(Color.parseColor("#AAAAAA"));
        actionTitle.setTextSize(16f);
        
        TextView actionDesc = new TextView(this);
        actionDesc.setText("Awaiting commands from Lucky...");
        actionDesc.setTextColor(Color.parseColor("#FFFFFF"));
        actionDesc.setTextSize(18f);
        actionDesc.setPadding(0, 20, 0, 0);
        
        actionCard.addView(actionTitle);
        actionCard.addView(actionDesc);
        
        root.addView(header);
        root.addView(statusCard);
        root.addView(actionCard);
        
        setContentView(root);
        
        updateState(0);
        
        // Tap card to cycle states for demo
        statusCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentState = (currentState + 1) % 3;
                updateState(currentState);
            }
        });
        
        // Entrance Animations
        header.setAlpha(0f);
        header.setTranslationY(-50f);
        statusCard.setAlpha(0f);
        statusCard.setTranslationY(100f);
        actionCard.setAlpha(0f);
        actionCard.setTranslationY(100f);
        
        ObjectAnimator hAlpha = ObjectAnimator.ofFloat(header, "alpha", 0f, 1f);
        ObjectAnimator hTrans = ObjectAnimator.ofFloat(header, "translationY", -50f, 0f);
        
        ObjectAnimator sAlpha = ObjectAnimator.ofFloat(statusCard, "alpha", 0f, 1f);
        ObjectAnimator sTrans = ObjectAnimator.ofFloat(statusCard, "translationY", 100f, 0f);
        sTrans.setInterpolator(new OvershootInterpolator(1.2f));
        
        ObjectAnimator aAlpha = ObjectAnimator.ofFloat(actionCard, "alpha", 0f, 1f);
        ObjectAnimator aTrans = ObjectAnimator.ofFloat(actionCard, "translationY", 100f, 0f);
        aTrans.setInterpolator(new OvershootInterpolator(1.2f));
        
        AnimatorSet entrance = new AnimatorSet();
        entrance.playTogether(hAlpha, hTrans);
        
        AnimatorSet cards = new AnimatorSet();
        cards.play(sAlpha).with(sTrans);
        cards.play(aAlpha).with(aTrans).after(100);
        
        AnimatorSet full = new AnimatorSet();
        full.playSequentially(entrance, cards);
        full.setDuration(600);
        full.start();
    }
    
    private void updateState(int state) {
        String text = "";
        int color = 0;
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            statusDot.setScaleX(1f);
            statusDot.setScaleY(1f);
            statusDot.setAlpha(1f);
        }
        
        if (state == 0) {
            text = "Disconnected";
            color = Color.parseColor("#F44336");
        } else if (state == 1) {
            text = "Connecting...";
            color = Color.parseColor("#FFC107");
            startPulseAnimation();
        } else if (state == 2) {
            text = "Connected";
            color = Color.parseColor("#4CAF50");
        }
        
        statusText.setText(text);
        statusText.setTextColor(color);
        
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(color);
        statusDot.setBackground(dotBg);
    }
    
    private void startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0.8f, 1.2f);
        pulseAnimator.setDuration(800);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float val = (float) animation.getAnimatedValue();
                statusDot.setScaleX(val);
                statusDot.setScaleY(val);
                statusDot.setAlpha(2f - val);
            }
        });
        pulseAnimator.start();
    }
}
