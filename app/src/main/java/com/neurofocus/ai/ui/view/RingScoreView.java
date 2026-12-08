package com.neurofocus.ai.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

/**
 * Custom Canvas circular purple progress ring.
 * Renders as a lavender-purple halo ring around the hero center card or compact overlay pill.
 */
public class RingScoreView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private int scorePercent = 92;
    private boolean paused = false;
    private boolean compactMode = false;
    private boolean ringOnly = false;

    public RingScoreView(Context context) {
        super(context);
        init();
    }

    public RingScoreView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(Color.parseColor("#EDE9FE"));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.parseColor("#7C3AED"));

        centerBgPaint.setStyle(Paint.Style.FILL);
        centerBgPaint.setColor(Color.parseColor("#E62E1065"));

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setCompactMode(boolean compact) {
        this.compactMode = compact;
        trackPaint.setColor(Color.parseColor(compact ? "#4C1D95" : "#EDE9FE"));
        invalidate();
    }

    public void setRingOnly(boolean ringOnly) {
        this.ringOnly = ringOnly;
        invalidate();
    }

    public void setScore(int scorePercent, boolean paused) {
        this.scorePercent = Math.max(0, Math.min(100, scorePercent));
        this.paused = paused;
        if (paused) {
            progressPaint.setShader(null);
            progressPaint.setColor(Color.parseColor("#94A3B8"));
        } else {
            progressPaint.setColor(Color.parseColor("#7C3AED"));
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        if (size <= 0f) return;

        float stroke = compactMode ? size * 0.12f : size * 0.055f;
        trackPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeWidth(stroke);

        if (!paused) {
            progressPaint.setShader(new SweepGradient(
                    w / 2f, h / 2f,
                    new int[]{
                        Color.parseColor("#A855F7"),
                        Color.parseColor("#7C3AED"),
                        Color.parseColor("#6D28D9"),
                        Color.parseColor("#A855F7")
                    },
                    null
            ));
        }

        float pad = stroke / 2f + 4f;
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        arcBounds.set(left, top, left + size - pad * 2f, top + size - pad * 2f);

        if (compactMode) {
            canvas.drawCircle(w / 2f, h / 2f, (size / 2f) - 2f, centerBgPaint);
        }

        canvas.drawArc(arcBounds, -90f, 360f, false, trackPaint);
        float sweep = paused ? 360f : (scorePercent / 100f) * 360f;
        canvas.drawArc(arcBounds, -90f, sweep, false, progressPaint);

        if (!ringOnly) {
            textPaint.setColor(compactMode ? Color.WHITE : Color.parseColor("#2D1E4F"));
            textPaint.setTextSize(compactMode ? size * 0.30f : size * 0.24f);
            String label = paused ? "II" : (scorePercent + "%");
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float y = (h / 2f) - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, w / 2f, y, textPaint);
        }
    }
}
