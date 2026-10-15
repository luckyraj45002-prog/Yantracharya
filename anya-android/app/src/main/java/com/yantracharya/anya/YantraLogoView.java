package com.yantracharya.anya;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Animated 3D Claymorphic Yantra Neural Orb Emblem.
 * Renders:
 * 1. Outer breathing cyan-violet aura glow with continuous harmonic pulsation.
 * 2. Counter-rotating dual orbital rings with sacred-geometry nodes.
 * 3. 3D inflated clay central sphere with off-center specular highlight.
 * 4. Inner glowing AI nucleus spark.
 */
public class YantraLogoView extends View {

    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spherePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF ringRect1 = new RectF();
    private final RectF ringRect2 = new RectF();

    private ValueAnimator rotationAnimator;
    private ValueAnimator pulseAnimator;

    private float rotationAngle = 0f;
    private float pulseFraction = 0f;

    public YantraLogoView(Context context) {
        super(context);
        init();
    }

    public YantraLogoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public YantraLogoView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // Outer ring paints
        ringPaint1.setStyle(Paint.Style.STROKE);
        ringPaint1.setStrokeWidth(Theme.dpToPx(getContext(), 2));
        ringPaint1.setColor(Theme.ACCENT_LUCKY);

        ringPaint2.setStyle(Paint.Style.STROKE);
        ringPaint2.setStrokeWidth(Theme.dpToPx(getContext(), 2));
        ringPaint2.setColor(Theme.ACCENT_ANYA);

        nodePaint.setStyle(Paint.Style.FILL);
        nodePaint.setColor(Color.WHITE);

        corePaint.setStyle(Paint.Style.FILL);
        corePaint.setColor(Color.WHITE);

        // Continuous rotation animator for orbital rings
        rotationAnimator = ValueAnimator.ofFloat(0f, 360f);
        rotationAnimator.setDuration(10000);
        rotationAnimator.setRepeatCount(ValueAnimator.INFINITE);
        rotationAnimator.setInterpolator(new LinearInterpolator());
        rotationAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                rotationAngle = (float) animation.getAnimatedValue();
                invalidate();
            }
        });

        // Harmonic breathing aura pulsation
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(2400);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                pulseFraction = (float) animation.getAnimatedValue();
            }
        });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (rotationAnimator != null && !rotationAnimator.isRunning()) {
            rotationAnimator.start();
        }
        if (pulseAnimator != null && !pulseAnimator.isRunning()) {
            pulseAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (rotationAnimator != null) rotationAnimator.cancel();
        if (pulseAnimator != null) pulseAnimator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float cx = w / 2f;
        float cy = h / 2f;
        float baseRadius = Math.min(w, h) * 0.44f;

        // 1. Outer Breathing Aura Glow
        float auraRadius = baseRadius * (1.05f + 0.15f * pulseFraction);
        int auraAlpha = (int) (65 + 50 * pulseFraction);
        RadialGradient auraGradient = new RadialGradient(
                cx, cy, auraRadius,
                new int[]{
                        Color.argb(auraAlpha, 0, 210, 255),  // Cyan
                        Color.argb((int)(auraAlpha * 0.6f), 157, 78, 221), // Violet
                        Color.TRANSPARENT
                },
                new float[]{0.0f, 0.65f, 1.0f},
                Shader.TileMode.CLAMP
        );
        auraPaint.setShader(auraGradient);
        canvas.drawCircle(cx, cy, auraRadius, auraPaint);

        // 2. Orbital Sacred-Geometry Ring 1 (Clockwise Rotation)
        canvas.save();
        canvas.rotate(rotationAngle, cx, cy);
        float r1 = baseRadius * 0.88f;
        ringRect1.set(cx - r1, cy - r1, cx + r1, cy + r1);
        ringPaint1.setAlpha(190);
        canvas.drawArc(ringRect1, 20, 140, false, ringPaint1);
        canvas.drawArc(ringRect1, 200, 140, false, ringPaint1);

        // Orbital nodes on Ring 1
        drawNode(canvas, cx, cy, r1, 20);
        drawNode(canvas, cx, cy, r1, 160);
        drawNode(canvas, cx, cy, r1, 200);
        drawNode(canvas, cx, cy, r1, 340);
        canvas.restore();

        // 3. Counter-Rotating Orbital Ring 2 (Counter-Clockwise Rotation)
        canvas.save();
        canvas.rotate(-rotationAngle * 1.35f, cx, cy);
        float r2 = baseRadius * 0.72f;
        ringRect2.set(cx - r2, cy - r2, cx + r2, cy + r2);
        ringPaint2.setAlpha(180);
        canvas.drawArc(ringRect2, 60, 100, false, ringPaint2);
        canvas.drawArc(ringRect2, 240, 100, false, ringPaint2);

        // Nodes on Ring 2
        drawNode(canvas, cx, cy, r2, 60);
        drawNode(canvas, cx, cy, r2, 160);
        drawNode(canvas, cx, cy, r2, 240);
        drawNode(canvas, cx, cy, r2, 340);
        canvas.restore();

        // 4. Central 3D Inflated Clay Sphere
        float sphereRadius = baseRadius * 0.52f;
        // Radial gradient with light source at top-left (-0.35 r, -0.35 r) creates tactile clay depth
        float lightX = cx - sphereRadius * 0.35f;
        float lightY = cy - sphereRadius * 0.35f;
        RadialGradient sphereGradient = new RadialGradient(
                lightX, lightY, sphereRadius * 1.35f,
                new int[]{
                        Color.parseColor("#44D5FF"), // Bright cyan highlight
                        Color.parseColor("#0F3A66"), // Deep cobalt clay body
                        Color.parseColor("#09172B"), // Deep shadow rim
                        Color.parseColor("#040B16")  // Ambient bevel occlude
                },
                new float[]{0.0f, 0.45f, 0.85f, 1.0f},
                Shader.TileMode.CLAMP
        );
        spherePaint.setShader(sphereGradient);
        canvas.drawCircle(cx, cy, sphereRadius, spherePaint);

        // 5. Specular Gloss Spot (Upper Left)
        RadialGradient glossGradient = new RadialGradient(
                lightX, lightY, sphereRadius * 0.45f,
                new int[]{
                        Color.argb(220, 255, 255, 255),
                        Color.argb(80, 255, 255, 255),
                        Color.TRANSPARENT
                },
                new float[]{0.0f, 0.45f, 1.0f},
                Shader.TileMode.CLAMP
        );
        highlightPaint.setShader(glossGradient);
        canvas.drawCircle(lightX, lightY, sphereRadius * 0.45f, highlightPaint);

        // 6. Neural Nucleus Spark (Center)
        float nucleusPulse = sphereRadius * (0.16f + 0.05f * pulseFraction);
        int nucleusAlpha = (int) (180 + 75 * pulseFraction);
        corePaint.setColor(Color.argb(nucleusAlpha, 255, 255, 255));
        canvas.drawCircle(cx, cy, nucleusPulse, corePaint);

        // Inner glowing cross diamond
        canvas.save();
        canvas.rotate(rotationAngle * 0.5f, cx, cy);
        float dSize = sphereRadius * 0.28f;
        Paint diamondPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        diamondPaint.setStyle(Paint.Style.STROKE);
        diamondPaint.setStrokeWidth(Theme.dpToPx(getContext(), 1));
        diamondPaint.setColor(Color.argb(200, 0, 210, 255));
        canvas.drawRect(cx - dSize / 2f, cy - dSize / 2f, cx + dSize / 2f, cy + dSize / 2f, diamondPaint);
        canvas.restore();
    }

    private void drawNode(Canvas canvas, float cx, float cy, float radius, float angleDeg) {
        double rad = Math.toRadians(angleDeg);
        float nx = cx + (float) (radius * Math.cos(rad));
        float ny = cy + (float) (radius * Math.sin(rad));
        canvas.drawCircle(nx, ny, (float) Theme.dpToPx(getContext(), 2.5f), nodePaint);
    }
}
