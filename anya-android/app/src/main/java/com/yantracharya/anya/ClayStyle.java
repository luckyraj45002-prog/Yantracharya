package com.yantracharya.anya;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * 3D Claymorphism Engine for Yantracharya Anya Android.
 * Generates inflated, soft-clay tactile surfaces, specular inner rim highlights,
 * deep bevel shadows, and organic spring touch physics without external dependencies.
 */
public final class ClayStyle {

    private ClayStyle() {}

    /**
     * Create a 3D Claymorphic Card Surface.
     * Combines an outer soft bevel shadow, diagonal gradient body fill,
     * top-left specular highlight rim, and bottom-right deep bevel.
     *
     * @param ctx               Context
     * @param baseColor         Base background fill color
     * @param rimHighlightColor Specular highlight tint (e.g., #38FFFFFF or accent)
     * @param deepBevelColor    Deep bevel shadow tint (e.g., #55000000 or dark tone)
     * @param cornerDp          Corner radius in dp (recommended 22-26dp for clay look)
     * @return LayerDrawable with 3D clay aesthetic
     */
    public static LayerDrawable createClayCard(Context ctx, int baseColor, int rimHighlightColor, int deepBevelColor, float cornerDp) {
        float rPx = Theme.dpToPx(ctx, (int) cornerDp);

        // Layer 0: Deep outer bevel shadow / elevation rim
        GradientDrawable outerShadow = new GradientDrawable();
        outerShadow.setShape(GradientDrawable.RECTANGLE);
        outerShadow.setCornerRadius(rPx);
        outerShadow.setColor(deepBevelColor);

        // Layer 1: Body with soft inflated diagonal gradient
        int topTint = lightenColor(baseColor, 0.16f);
        int bottomTint = darkenColor(baseColor, 0.14f);
        GradientDrawable body = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{topTint, baseColor, bottomTint}
        );
        body.setShape(GradientDrawable.RECTANGLE);
        body.setCornerRadius(rPx);
        body.setStroke(Theme.dpToPx(ctx, 1), rimHighlightColor);

        // Layer 2: Inner specular highlight rim on top-left edge
        GradientDrawable specularRim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#40FFFFFF"), Color.parseColor("#08FFFFFF"), Color.TRANSPARENT}
        );
        specularRim.setShape(GradientDrawable.RECTANGLE);
        specularRim.setCornerRadius(rPx);

        Drawable[] layers = new Drawable[]{outerShadow, body, specularRim};
        LayerDrawable layerDrawable = new LayerDrawable(layers);

        // Insets: offset body slightly inside shadow for 3D extrusion illusion
        int shadowOffset = Theme.dpToPx(ctx, 3);
        layerDrawable.setLayerInset(0, 0, shadowOffset, 0, 0); // Shadow drops down
        layerDrawable.setLayerInset(1, 0, 0, 0, shadowOffset); // Body shifted slightly up
        layerDrawable.setLayerInset(2, Theme.dpToPx(ctx, 1), Theme.dpToPx(ctx, 1), Theme.dpToPx(ctx, 1), shadowOffset + Theme.dpToPx(ctx, 2));

        return layerDrawable;
    }

    /**
     * Create an inflated 3D Clay Button (Pill or Rounded Squircle).
     *
     * @param ctx        Context
     * @param startColor Top-left gradient color
     * @param endColor   Bottom-right gradient color
     * @param cornerDp   Corner radius in dp (e.g. 24dp for pill)
     * @return LayerDrawable button with glossy 3D clay depth
     */
    public static LayerDrawable createClayButton(Context ctx, int startColor, int endColor, float cornerDp) {
        float rPx = Theme.dpToPx(ctx, (int) cornerDp);

        // Shadow under-bevel
        int shadowColor = darkenColor(endColor, 0.45f);
        GradientDrawable baseShadow = new GradientDrawable();
        baseShadow.setShape(GradientDrawable.RECTANGLE);
        baseShadow.setCornerRadius(rPx);
        baseShadow.setColor(shadowColor);

        // Inflated gradient body
        GradientDrawable buttonBody = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{startColor, endColor}
        );
        buttonBody.setShape(GradientDrawable.RECTANGLE);
        buttonBody.setCornerRadius(rPx);
        buttonBody.setStroke(Theme.dpToPx(ctx, 1), Color.parseColor("#55FFFFFF"));

        // Specular top highlight cap
        GradientDrawable glossCap = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#45FFFFFF"), Color.TRANSPARENT}
        );
        glossCap.setShape(GradientDrawable.RECTANGLE);
        glossCap.setCornerRadius(rPx);

        LayerDrawable ld = new LayerDrawable(new Drawable[]{baseShadow, buttonBody, glossCap});
        int bevelDrop = Theme.dpToPx(ctx, 3);
        ld.setLayerInset(0, 0, bevelDrop, 0, 0);
        ld.setLayerInset(1, 0, 0, 0, bevelDrop);
        ld.setLayerInset(2, Theme.dpToPx(ctx, 1), Theme.dpToPx(ctx, 1), Theme.dpToPx(ctx, 1), bevelDrop + Theme.dpToPx(ctx, 4));

        return ld;
    }

    /**
     * Create a Claymorphic Glow Orb / Circle Drawable (for mic, avatar, voice badges).
     */
    public static LayerDrawable createClayOrb(Context ctx, int coreColor, int glowColor, int diameterDp) {
        float radiusPx = Theme.dpToPx(ctx, diameterDp) / 2f;

        GradientDrawable glow = new GradientDrawable();
        glow.setShape(GradientDrawable.OVAL);
        glow.setColor(glowColor);

        int coreLight = lightenColor(coreColor, 0.25f);
        int coreDark = darkenColor(coreColor, 0.25f);
        GradientDrawable core = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{coreLight, coreColor, coreDark}
        );
        core.setShape(GradientDrawable.OVAL);
        core.setStroke(Theme.dpToPx(ctx, 2), Color.parseColor("#50FFFFFF"));

        GradientDrawable highlight = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#60FFFFFF"), Color.TRANSPARENT}
        );
        highlight.setShape(GradientDrawable.OVAL);

        LayerDrawable ld = new LayerDrawable(new Drawable[]{glow, core, highlight});
        int pad = Theme.dpToPx(ctx, 2);
        ld.setLayerInset(1, pad, pad, pad, pad);
        ld.setLayerInset(2, pad * 2, pad * 2, pad * 2, pad * 3);
        return ld;
    }

    /**
     * Attaches tactile spring touch physics to any interactive View.
     * Compresses to scale 0.93f on ACTION_DOWN and springs back with an overshoot bounce on ACTION_UP.
     *
     * @param view View to enhance
     */
    public static void applyClaySpringTouch(final View view) {
        if (view == null) return;
        view.setClickable(true);
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate()
                                .scaleX(0.93f)
                                .scaleY(0.93f)
                                .translationY(Theme.dpToPx(v.getContext(), 2))
                                .setDuration(110)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .start();
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            v.setElevation(Theme.dpToPx(v.getContext(), 1));
                        }
                        break;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .translationY(0f)
                                .setDuration(280)
                                .setInterpolator(new OvershootInterpolator(2.2f))
                                .start();
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            v.setElevation(Theme.dpToPx(v.getContext(), 6));
                        }
                        if (event.getAction() == MotionEvent.ACTION_UP) {
                            v.performClick();
                        }
                        break;
                }
                return true;
            }
        });
    }

    /**
     * Staggered smooth entrance animation: upward float + fade-in + subtle scale.
     */
    public static void applyEntranceAnimation(View view, long delayMs) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(Theme.dpToPx(view.getContext(), 24));
        view.setScaleX(0.95f);
        view.setScaleY(0.95f);

        view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(delayMs)
                .setDuration(450)
                .setInterpolator(new DecelerateInterpolator(1.8f))
                .start();
    }

    /**
     * Start continuous gentle breathing pulse on a clay orb/button (e.g. listening state).
     */
    public static ObjectAnimator startPulseAnimation(View view) {
        if (view == null) return null;
        ObjectAnimator pulse = ObjectAnimator.ofFloat(view, "scaleX", 1.0f, 1.08f, 1.0f);
        pulse.setDuration(1200);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.start();

        ObjectAnimator pulseY = ObjectAnimator.ofFloat(view, "scaleY", 1.0f, 1.08f, 1.0f);
        pulseY.setDuration(1200);
        pulseY.setRepeatCount(ValueAnimator.INFINITE);
        pulseY.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseY.start();

        return pulse;
    }

    public static int lightenColor(int color, float fraction) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        r = Math.min(255, (int) (r + (255 - r) * fraction));
        g = Math.min(255, (int) (g + (255 - g) * fraction));
        b = Math.min(255, (int) (b + (255 - b) * fraction));
        return Color.argb(Color.alpha(color), r, g, b);
    }

    public static int darkenColor(int color, float fraction) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        r = Math.max(0, (int) (r * (1.0f - fraction)));
        g = Math.max(0, (int) (g * (1.0f - fraction)));
        b = Math.max(0, (int) (b * (1.0f - fraction)));
        return Color.argb(Color.alpha(color), r, g, b);
    }
}
