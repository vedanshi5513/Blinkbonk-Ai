package com.neurofocus.ai.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Animated live Teddy mascot for Blinkbonk:
 * - DANCING: Jumps, tilts, happy curved eyes & sparkles ("Wah! Tu to Topper hai!")
 * - YAWNING: Sleepy eyes, open yawn, floating Zzz
 * - ANGRY: Cute furrowed V-brows, puffy red cheeks, cute frown ("Oye! Kaha dekh rahi hai? Wapas aa!")
 * - TIRED: Droopy eyes + water droplet ("Aankhein dukh rahi hai? Thoda paani pi le!")
 * - PARTY: Party hat + joyful dance ("Party time!")
 * - HAPPY: Classic cute winking teddy holding the purple focus clock
 */
public class TeddyBearClockView extends View {

    public enum Mood {
        DANCING,
        HAPPY,
        YAWNING,
        ANGRY,
        TIRED,
        PARTY
    }

    private final Paint furPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerEarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snoutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint angryCheekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockFacePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean iconMode = false;
    private boolean winking = true;
    private Mood mood = Mood.HAPPY;
    private float animPhase = 0f;
    private float tapBounce = 0f;
    private ValueAnimator animator;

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
        cheekPaint.setAlpha(135);
        angryCheekPaint.setColor(Color.parseColor("#FB7185"));
        angryCheekPaint.setAlpha(200);

        darkPaint.setColor(Color.parseColor("#2B1E3E"));

        linePaint.setColor(Color.parseColor("#2B1E3E"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);

        whitePaint.setColor(Color.WHITE);

        clockRimPaint.setColor(Color.parseColor("#8B5CF6"));
        clockFacePaint.setColor(Color.parseColor("#FAF5FF"));

        clockHandPaint.setColor(Color.parseColor("#6D28D9"));
        clockHandPaint.setStyle(Paint.Style.STROKE);
        clockHandPaint.setStrokeCap(Paint.Cap.ROUND);

        accentPaint.setColor(Color.parseColor("#FBBF24"));
        textPaint.setColor(Color.parseColor("#C4B5FD"));
        textPaint.setFakeBoldText(true);
    }

    public void setIconMode(boolean iconMode) {
        this.iconMode = iconMode;
        if (iconMode && animator != null) {
            animator.cancel();
        }
        invalidate();
    }

    public void setWinking(boolean winking) {
        this.winking = winking;
        invalidate();
    }

    public void setMood(Mood mood) {
        this.mood = mood != null ? mood : Mood.HAPPY;
        invalidate();
    }

    public void triggerTapReaction() {
        tapBounce = 1.0f;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!iconMode) {
            startLoop();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    private void startLoop() {
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1400L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            animPhase = (float) a.getAnimatedValue();
            if (tapBounce > 0.01f) {
                tapBounce *= 0.88f;
            } else {
                tapBounce = 0f;
            }
            invalidate();
        });
        animator.start();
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

        double rad = animPhase * Math.PI * 2.0;
        float bounceY = 0f;
        float tiltDeg = 0f;
        float shakeX = 0f;

        if (mood == Mood.DANCING || mood == Mood.PARTY) {
            bounceY = (float) (-Math.abs(Math.sin(rad * 2.0)) * 6.5 * u);
            tiltDeg = (float) (Math.sin(rad) * 7.5);
        } else if (mood == Mood.ANGRY) {
            shakeX = (float) (Math.sin(rad * 4.0) * 2.2 * u);
            tiltDeg = (float) (Math.sin(rad * 2.0) * 3.0);
        } else if (mood == Mood.YAWNING) {
            bounceY = (float) (Math.sin(rad) * 2.0 * u);
            tiltDeg = (float) (Math.sin(rad) * 2.5);
        } else {
            bounceY = (float) (Math.sin(rad) * 1.8 * u);
        }

        if (tapBounce > 0f) {
            bounceY -= tapBounce * 7f * u;
        }

        canvas.translate(shakeX, bounceY);
        canvas.rotate(tiltDeg, 50f * u, 60f * u);

        // Party Hat for PARTY mood
        if (mood == Mood.PARTY) {
            Path hat = new Path();
            hat.moveTo(50f * u, 2f * u);
            hat.lineTo(38f * u, 19f * u);
            hat.lineTo(62f * u, 19f * u);
            hat.close();
            Paint hatPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            hatPaint.setColor(Color.parseColor("#8B5CF6"));
            canvas.drawPath(hat, hatPaint);
            canvas.drawCircle(50f * u, 2.5f * u, 3.2f * u, accentPaint);
        }

        // Body
        canvas.drawOval(new RectF(27f * u, 56f * u, 73f * u, 95f * u), furPaint);
        canvas.drawOval(new RectF(36f * u, 63f * u, 64f * u, 90f * u), snoutPaint);

        // Head above body
        drawHead(canvas, u, 50f, 39f, 26.5f);

        // Cute round clock held in front of chest
        float cx = 50f * u;
        float cy = 77f * u;
        float cr = 14f * u;
        canvas.drawCircle(cx, cy, cr, clockRimPaint);
        canvas.drawCircle(cx, cy, cr * 0.78f, clockFacePaint);

        clockHandPaint.setStrokeWidth(2.4f * u);
        canvas.drawLine(cx, cy, cx, cy - cr * 0.48f, clockHandPaint);
        canvas.drawLine(cx, cy, cx + cr * 0.42f, cy + cr * 0.16f, clockHandPaint);
        canvas.drawCircle(cx, cy, 1.8f * u, clockRimPaint);

        // Dancing raised paws vs clock-hugging paws
        if (mood == Mood.DANCING || mood == Mood.PARTY) {
            float wave = (float) (Math.sin(rad * 2.0) * 5f * u);
            canvas.drawOval(new RectF(20f * u, (60f * u) + wave, 34f * u, (74f * u) + wave), furPaint);
            canvas.drawOval(new RectF(66f * u, (60f * u) - wave, 80f * u, (74f * u) - wave), furPaint);
        } else {
            canvas.drawOval(new RectF(25f * u, 69f * u, 39f * u, 83f * u), furPaint);
            canvas.drawOval(new RectF(61f * u, 69f * u, 75f * u, 83f * u), furPaint);
        }

        // Floating sparkles / Zzz / heart cues
        if (mood == Mood.DANCING || mood == Mood.PARTY) {
            canvas.drawCircle(16f * u, 26f * u, 2.2f * u, accentPaint);
            canvas.drawCircle(85f * u, 22f * u, 2.6f * u, accentPaint);
        } else if (mood == Mood.YAWNING) {
            textPaint.setTextSize(8.5f * u);
            canvas.drawText("zZ", 76f * u, 20f * u, textPaint);
        } else if (mood == Mood.TIRED) {
            Paint dropPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            dropPaint.setColor(Color.parseColor("#38BDF8"));
            canvas.drawOval(new RectF(31f * u, 41f * u, 35.5f * u, 47.5f * u), dropPaint);
        }

        if (tapBounce > 0.1f) {
            Paint heartPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            heartPaint.setColor(Color.parseColor("#F472B6"));
            heartPaint.setAlpha(Math.round(tapBounce * 255));
            canvas.drawCircle(76f * u, 18f * u, 4f * u, heartPaint);
        }

        canvas.restore();
    }

    private void drawHead(Canvas canvas, float u, float cx, float cy, float r) {
        float earR = r * 0.44f;
        canvas.drawCircle((cx - r * 0.74f) * u, (cy - r * 0.72f) * u, earR * u, furPaint);
        canvas.drawCircle((cx - r * 0.74f) * u, (cy - r * 0.72f) * u, earR * 0.56f * u, innerEarPaint);

        canvas.drawCircle((cx + r * 0.74f) * u, (cy - r * 0.72f) * u, earR * u, furPaint);
        canvas.drawCircle((cx + r * 0.74f) * u, (cy - r * 0.72f) * u, earR * 0.56f * u, innerEarPaint);

        canvas.drawCircle(cx * u, cy * u, r * u, furPaint);

        Paint cp = (mood == Mood.ANGRY) ? angryCheekPaint : cheekPaint;
        canvas.drawOval(new RectF(
                (cx - r * 0.68f) * u, (cy + r * 0.12f) * u,
                (cx - r * 0.36f) * u, (cy + r * 0.34f) * u), cp);
        canvas.drawOval(new RectF(
                (cx + r * 0.36f) * u, (cy + r * 0.12f) * u,
                (cx + r * 0.68f) * u, (cy + r * 0.34f) * u), cp);

        canvas.drawOval(new RectF(
                (cx - r * 0.44f) * u, (cy + r * 0.04f) * u,
                (cx + r * 0.44f) * u, (cy + r * 0.66f) * u), snoutPaint);

        float leftEx = (cx - r * 0.36f) * u;
        float rightEx = (cx + r * 0.36f) * u;
        float eyeY = (cy - r * 0.12f) * u;
        float eyeR = r * 0.13f * u;

        if (!iconMode && (mood == Mood.DANCING || mood == Mood.PARTY)) {
            // Happy curved ^_^ eyes
            linePaint.setStrokeWidth(r * 0.11f * u);
            canvas.drawArc(new RectF(leftEx - eyeR * 1.15f, eyeY - eyeR * 0.6f,
                    leftEx + eyeR * 1.15f, eyeY + eyeR * 1.0f), 195f, 150f, false, linePaint);
            canvas.drawArc(new RectF(rightEx - eyeR * 1.15f, eyeY - eyeR * 0.6f,
                    rightEx + eyeR * 1.15f, eyeY + eyeR * 1.0f), 195f, 150f, false, linePaint);
        } else if (!iconMode && (mood == Mood.YAWNING || mood == Mood.TIRED)) {
            // Sleepy droopy U eyes
            linePaint.setStrokeWidth(r * 0.10f * u);
            canvas.drawArc(new RectF(leftEx - eyeR * 1.1f, eyeY - eyeR * 0.6f,
                    leftEx + eyeR * 1.1f, eyeY + eyeR * 0.8f), 15f, 150f, false, linePaint);
            canvas.drawArc(new RectF(rightEx - eyeR * 1.1f, eyeY - eyeR * 0.6f,
                    rightEx + eyeR * 1.1f, eyeY + eyeR * 0.8f), 15f, 150f, false, linePaint);
        } else {
            canvas.drawCircle(leftEx, eyeY, eyeR, darkPaint);
            canvas.drawCircle(leftEx - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, whitePaint);

            if (winking && (iconMode || mood != Mood.ANGRY)) {
                linePaint.setStrokeWidth(r * 0.11f * u);
                canvas.drawArc(new RectF(rightEx - eyeR * 1.15f, eyeY - eyeR * 0.7f,
                        rightEx + eyeR * 1.15f, eyeY + eyeR * 1.0f), 200f, 140f, false, linePaint);
            } else {
                canvas.drawCircle(rightEx, eyeY, eyeR, darkPaint);
                canvas.drawCircle(rightEx - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, whitePaint);
            }

            if (!iconMode && mood == Mood.ANGRY) {
                linePaint.setStrokeWidth(r * 0.10f * u);
                canvas.drawLine(leftEx - eyeR * 1.2f, eyeY - eyeR * 1.8f, leftEx + eyeR * 1.0f, eyeY - eyeR * 1.0f, linePaint);
                canvas.drawLine(rightEx + eyeR * 1.2f, eyeY - eyeR * 1.8f, rightEx - eyeR * 1.0f, eyeY - eyeR * 1.0f, linePaint);
            }
        }

        // Cute button nose
        canvas.drawOval(new RectF(
                (cx - r * 0.14f) * u, (cy + r * 0.12f) * u,
                (cx + r * 0.14f) * u, (cy + r * 0.30f) * u), darkPaint);

        // Mouth matching mood
        if (!iconMode && mood == Mood.YAWNING) {
            canvas.drawOval(new RectF(
                    (cx - r * 0.13f) * u, (cy + r * 0.31f) * u,
                    (cx + r * 0.13f) * u, (cy + r * 0.56f) * u), darkPaint);
        } else if (!iconMode && (mood == Mood.ANGRY || mood == Mood.TIRED)) {
            linePaint.setStrokeWidth(r * 0.08f * u);
            canvas.drawArc(new RectF(
                    (cx - r * 0.18f) * u, (cy + r * 0.34f) * u,
                    (cx + r * 0.18f) * u, (cy + r * 0.54f) * u), 200f, 140f, false, linePaint);
        } else {
            linePaint.setStrokeWidth(r * 0.08f * u);
            canvas.drawArc(new RectF(
                    (cx - r * 0.20f) * u, (cy + r * 0.24f) * u,
                    (cx + r * 0.20f) * u, (cy + r * 0.48f) * u), 15f, 150f, false, linePaint);
        }
    }
}
