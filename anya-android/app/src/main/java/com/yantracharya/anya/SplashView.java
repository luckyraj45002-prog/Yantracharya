package com.yantracharya.anya;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Area 1: Splash Screen matching design/mockups/app-shell-v1.png
 */
public class SplashView extends LinearLayout {

    public interface OnSplashFinishedListener {
        void onSplashFinished();
    }

    private final OnSplashFinishedListener listener;

    public SplashView(Context context, final OnSplashFinishedListener listener) {
        super(context);
        this.listener = listener;
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Brand Logo Emblem
        LogoView logoView = new LogoView(getContext());
        int logoSize = Theme.dpToPx(getContext(), 120);
        LayoutParams logoParams = new LayoutParams(logoSize, logoSize);
        logoParams.bottomMargin = Theme.dpToPx(getContext(), 24);
        logoView.setLayoutParams(logoParams);

        // App Title
        TextView titleView = new TextView(getContext());
        titleView.setText("YANTRACHARYA");
        titleView.setTextColor(Theme.TEXT_PRIMARY);
        titleView.setTextSize(26f);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setLetterSpacing(0.12f);
        titleView.setGravity(Gravity.CENTER);

        // Subtitle
        TextView subtitleView = new TextView(getContext());
        subtitleView.setText("Your AI Workspace");
        subtitleView.setTextColor(Theme.TEXT_SECONDARY);
        subtitleView.setTextSize(16f);
        subtitleView.setGravity(Gravity.CENTER);
        subtitleView.setPadding(0, Theme.dpToPx(getContext(), 6), 0, 0);

        // Agents descriptor
        TextView agentsView = new TextView(getContext());
        agentsView.setText("Lucky  •  Anya");
        agentsView.setTextColor(Theme.ACCENT_LUCKY);
        agentsView.setTextSize(13f);
        agentsView.setTypeface(Typeface.DEFAULT_BOLD);
        agentsView.setGravity(Gravity.CENTER);
        agentsView.setPadding(0, Theme.dpToPx(getContext(), 8), 0, Theme.dpToPx(getContext(), 60));

        // Loading text
        final TextView loadingView = new TextView(getContext());
        loadingView.setText("Loading...");
        loadingView.setTextColor(Theme.TEXT_MUTED);
        loadingView.setTextSize(13f);
        loadingView.setGravity(Gravity.CENTER);

        addView(logoView);
        addView(titleView);
        addView(subtitleView);
        addView(agentsView);
        addView(loadingView);

        // Pulsing animation for loading text
        ObjectAnimator pulse = ObjectAnimator.ofFloat(loadingView, "alpha", 0.3f, 1.0f);
        pulse.setDuration(900);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.start();

        // Tap to skip or auto-proceed after 1.5 seconds
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onSplashFinished();
                }
            }
        });

        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (listener != null) {
                    listener.onSplashFinished();
                }
            }
        }, 1500);
    }

    /**
     * Custom view that renders the glowing cyan/blue delta triangle emblem
     */
    public static class LogoView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public LogoView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w == 0 || h == 0) return;

            float cx = w / 2f;
            float cy = h / 2f;
            float r = Math.min(w, h) * 0.42f;

            // Outer glow
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(Theme.dpToPx(getContext(), 6));
            glowPaint.setColor(Theme.ACCENT_LUCKY);
            glowPaint.setAlpha(60);

            // Inner crisp stroke
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Theme.dpToPx(getContext(), 4));
            paint.setColor(Theme.ACCENT_LUCKY);

            // Stylized delta triangle
            path.reset();
            float topY = cy - r;
            float leftX = cx - (float)(r * Math.sqrt(3) / 2);
            float rightX = cx + (float)(r * Math.sqrt(3) / 2);
            float bottomY = cy + r * 0.6f;

            path.moveTo(cx, topY);
            path.lineTo(rightX, bottomY);
            path.lineTo(leftX, bottomY);
            path.close();

            canvas.drawPath(path, glowPaint);
            canvas.drawPath(path, paint);

            // Inner core delta
            Path innerPath = new Path();
            float innerR = r * 0.5f;
            float inTopY = cy - innerR * 0.4f;
            float inLeftX = cx - (float)(innerR * Math.sqrt(3) / 2);
            float inRightX = cx + (float)(innerR * Math.sqrt(3) / 2);
            float inBottomY = cy + innerR * 0.8f;

            innerPath.moveTo(cx, inTopY);
            innerPath.lineTo(inRightX, inBottomY);
            innerPath.lineTo(inLeftX, inBottomY);
            innerPath.close();

            Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(Theme.ACCENT_BLUE);
            fillPaint.setAlpha(120);
            canvas.drawPath(innerPath, fillPaint);
        }
    }
}
