package com.yantracharya.anya;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.util.TypedValue;
import android.view.View;

/**
 * Visual styling tokens and helper builders matching design/mockups/app-shell-v1.png
 */
public final class Theme {
    private Theme() {}

    // Color Palette
    public static final int BG_DARK = Color.parseColor("#090D16");
    public static final int BG_SURFACE = Color.parseColor("#131926");
    public static final int BG_CARD = Color.parseColor("#161B26");
    public static final int BG_CARD_ELEVATED = Color.parseColor("#1C2333");
    public static final int BORDER_CARD = Color.parseColor("#232F48");
    public static final int BORDER_SUBTLE = Color.parseColor("#1F2739");

    public static final int ACCENT_LUCKY = Color.parseColor("#00D2FF");
    public static final int ACCENT_ANYA = Color.parseColor("#9D4EDD");
    public static final int ACCENT_BLUE = Color.parseColor("#2563EB");
    public static final int COLOR_BLUE = Color.parseColor("#2563EB");
    
    public static final int STATUS_GREEN = Color.parseColor("#10B981");
    public static final int STATUS_AMBER = Color.parseColor("#F59E0B");
    public static final int STATUS_RED = Color.parseColor("#EF4444");

    public static final int TEXT_PRIMARY = Color.parseColor("#FFFFFF");
    public static final int TEXT_SECONDARY = Color.parseColor("#8F9CAE");
    public static final int TEXT_MUTED = Color.parseColor("#5A687C");

    public static int dpToPx(Context context, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    public static int dpToPx(Context context, float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    public static int spToPx(Context context, int sp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, context.getResources().getDisplayMetrics());
    }

    public static GradientDrawable createCardDrawable(int bgColor, int strokeColor, float radiusPx, int strokeWidthPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(bgColor);
        drawable.setCornerRadius(radiusPx);
        if (strokeWidthPx > 0) {
            drawable.setStroke(strokeWidthPx, strokeColor);
        }
        return drawable;
    }

    public static GradientDrawable createPillDrawable(int bgColor, int strokeColor, float radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(bgColor);
        drawable.setCornerRadius(radiusPx);
        drawable.setStroke(2, strokeColor);
        return drawable;
    }

    public static GradientDrawable createGradient(int startColor, int endColor, float radiusPx, GradientDrawable.Orientation orientation) {
        GradientDrawable drawable = new GradientDrawable(orientation, new int[]{startColor, endColor});
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }
}
