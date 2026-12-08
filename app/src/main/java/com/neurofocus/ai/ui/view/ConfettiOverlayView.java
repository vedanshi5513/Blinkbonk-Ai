package com.neurofocus.ai.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lightweight Canvas confetti celebration burst for Party Mode when finishing a session or leveling up.
 */
public class ConfettiOverlayView extends View {

    private static final int[] COLORS = {
            Color.parseColor("#A855F7"),
            Color.parseColor("#FBBF24"),
            Color.parseColor("#F472B6"),
            Color.parseColor("#34D399"),
            Color.parseColor("#38BDF8")
    };

    private static class Piece {
        float x, y, vx, vy, size, rot, vRot;
        int color;
    }

    private final List<Piece> pieces = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rng = new Random();
    private ValueAnimator animator;

    public ConfettiOverlayView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
    }

    public void burst() {
        pieces.clear();
        int w = Math.max(getWidth(), 800);
        for (int i = 0; i < 65; i++) {
            Piece p = new Piece();
            p.x = w * (0.1f + rng.nextFloat() * 0.8f);
            p.y = -rng.nextFloat() * 140f;
            p.vx = (rng.nextFloat() - 0.5f) * 8f;
            p.vy = 7f + rng.nextFloat() * 9f;
            p.size = 10f + rng.nextFloat() * 12f;
            p.rot = rng.nextFloat() * 360f;
            p.vRot = (rng.nextFloat() - 0.5f) * 16f;
            p.color = COLORS[i % COLORS.length];
            pieces.add(p);
        }

        if (animator != null) animator.cancel();
        setVisibility(VISIBLE);
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2600L);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            float progress = (float) a.getAnimatedValue();
            for (Piece p : pieces) {
                p.x += p.vx;
                p.y += p.vy;
                p.rot += p.vRot;
                p.vy += 0.14f;
            }
            if (progress >= 0.99f) {
                setVisibility(GONE);
                pieces.clear();
            }
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (pieces.isEmpty()) return;
        for (Piece p : pieces) {
            paint.setColor(p.color);
            canvas.save();
            canvas.translate(p.x, p.y);
            canvas.rotate(p.rot);
            canvas.drawRect(-p.size * 0.5f, -p.size * 0.3f, p.size * 0.5f, p.size * 0.3f, paint);
            canvas.restore();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }
}
