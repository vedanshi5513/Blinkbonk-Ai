package com.neurofocus.ai.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Custom Canvas illustration of Blinkbonk: a cute winking teddy bear
 * (one eye closed, one eye open) holding a purple-accented focus clock.
 * Supports full hero mode and compact header icon mode.
 */
public class TeddyBearClockView extends View {

    private final Paint furPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerEarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snoutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockFacePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean iconMode = false;
    private boolean winking = true;

    public TeddyBearClockView(Context context) {
        super(context);
        init();
    }

    public TeddyBearClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        innerEarPaint.setColor(Color.parseColor("#F5C2D7"));
        snoutPaint.setColor(Color.parseColor("#FDEBD8"));
        cheekPaint.setColor(Color.parseColor("#F48FB1"));
        cheekPaint.setAlpha(115);

        darkPaint.setColor(Color.parseColor("#2B1E3E"));

        linePaint.setColor(Color.parseColor("#2B1E3E"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);

        whitePaint.setColor(Color.WHITE);

        clockRimPaint.setColor(Color.parseColor("#7C3AED"));
        clockFacePaint.setColor(Color.parseColor("#FAF5FF"));

        clockHandPaint.setColor(Color.parseColor("#6D28D9"));
        clockHandPaint.setStyle(Paint.Style.STROKE);
        clockHandPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setIconMode(boolean iconMode) {
        this.iconMode = iconMode;
        invalidate();
    }

    public void setWinking(boolean winking) {
        this.winking = winking;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        if (s <= 0f) return;

        furPaint.setShader(new LinearGradient(
                0f, 0f, s, s,
                Color.parseColor("#D49562"),
                Color.parseColor("#AF6F3D"),
                Shader.TileMode.CLAMP
        ));

        canvas.save();
        canvas.translate((w - s) / 2f, (h - s) / 2f);
        float u = s / 100f;

        if (iconMode) {
            drawHead(canvas, u, 50f, 54f, 34f);
            canvas.restore();
            return;
        }

        // Body
        canvas.drawOval(new RectF(27f * u, 56f * u, 73f * u, 95f * u), furPaint);
        canvas.drawOval(new RectF(36f * u, 63f * u, 64f * u, 90f * u), snoutPaint);

        // Head above body
        drawHead(canvas, u, 50f, 38f, 27f);

        // Cute round clock held in front of chest
        float cx = 50f * u;
        float cy = 77f * u;
        float cr = 14.5f * u;
        canvas.drawCircle(cx, cy, cr, clockRimPaint);
        canvas.drawCircle(cx, cy, cr * 0.78f, clockFacePaint);

        // Clock hands
        clockHandPaint.setStrokeWidth(2.4f * u);
        canvas.drawLine(cx, cy, cx, cy - cr * 0.48f, clockHandPaint);
        canvas.drawLine(cx, cy, cx + cr * 0.42f, cy + cr * 0.16f, clockHandPaint);
        canvas.drawCircle(cx, cy, 1.8f * u, clockRimPaint);

        // Paws holding the clock sides
        canvas.drawOval(new RectF(25f * u, 69f * u, 39f * u, 83f * u), furPaint);
        canvas.drawOval(new RectF(61f * u, 69f * u, 75f * u, 83f * u), furPaint);

        canvas.restore();
    }

    private void drawHead(Canvas canvas, float u, float cx, float cy, float r) {
        // Left & right ears
        float earR = r * 0.44f;
        canvas.drawCircle((cx - r * 0.74f) * u, (cy - r * 0.72f) * u, earR * u, furPaint);
        canvas.drawCircle((cx - r * 0.74f) * u, (cy - r * 0.72f) * u, earR * 0.56f * u, innerEarPaint);

        canvas.drawCircle((cx + r * 0.74f) * u, (cy - r * 0.72f) * u, earR * u, furPaint);
        canvas.drawCircle((cx + r * 0.74f) * u, (cy - r * 0.72f) * u, earR * 0.56f * u, innerEarPaint);

        // Head circle
        canvas.drawCircle(cx * u, cy * u, r * u, furPaint);

        // Rosy cheeks
        canvas.drawOval(new RectF(
                (cx - r * 0.68f) * u, (cy + r * 0.12f) * u,
                (cx - r * 0.36f) * u, (cy + r * 0.34f) * u), cheekPaint);
        canvas.drawOval(new RectF(
                (cx + r * 0.36f) * u, (cy + r * 0.12f) * u,
                (cx + r * 0.68f) * u, (cy + r * 0.34f) * u), cheekPaint);

        // Cream snout patch
        canvas.drawOval(new RectF(
                (cx - r * 0.44f) * u, (cy + r * 0.04f) * u,
                (cx + r * 0.44f) * u, (cy + r * 0.66f) * u), snoutPaint);

        // Left eye (open & sparkling)
        float leftEx = (cx - r * 0.36f) * u;
        float eyeY = (cy - r * 0.12f) * u;
        float eyeR = r * 0.13f * u;
        canvas.drawCircle(leftEx, eyeY, eyeR, darkPaint);
        canvas.drawCircle(leftEx - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, whitePaint);

        // Right eye (cute closed wink curve when winking)
        float rightEx = (cx + r * 0.36f) * u;
        if (winking) {
            linePaint.setStrokeWidth(r * 0.11f * u);
            RectF winkArc = new RectF(
                    rightEx - eyeR * 1.15f, eyeY - eyeR * 0.7f,
                    rightEx + eyeR * 1.15f, eyeY + eyeR * 1.0f);
            canvas.drawArc(winkArc, 200f, 140f, false, linePaint);
        } else {
            canvas.drawCircle(rightEx, eyeY, eyeR, darkPaint);
            canvas.drawCircle(rightEx - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, whitePaint);
        }

        // Cute button nose & happy smile
        canvas.drawOval(new RectF(
                (cx - r * 0.14f) * u, (cy + r * 0.12f) * u,
                (cx + r * 0.14f) * u, (cy + r * 0.30f) * u), darkPaint);

        linePaint.setStrokeWidth(r * 0.08f * u);
        RectF smileArc = new RectF(
                (cx - r * 0.20f) * u, (cy + r * 0.24f) * u,
                (cx + r * 0.20f) * u, (cy + r * 0.48f) * u);
        canvas.drawArc(smileArc, 15f, 150f, false, linePaint);
    }
}
