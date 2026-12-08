package com.neurofocus.ai.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Custom Canvas circular focus score ring used in the floating stealth pill
 * and the Home dashboard. Zero third-party chart dependencies.
 */
public class RingScoreView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private int scorePercent = 84;
    private boolean paused = false;
    private boolean compactMode = false;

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
        trackPaint.setColor(Color.parseColor("#334155"));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.parseColor("#16A34A"));

        centerBgPaint.setStyle(Paint.Style.FILL);
        centerBgPaint.setColor(Color.parseColor("#CC0F172A"));

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setCompactMode(boolean compact) {
        this.compactMode = compact;
        invalidate();
    }

    public void setScore(int scorePercent, boolean paused) {
        this.scorePercent = Math.max(0, Math.min(100, scorePercent));
        this.paused = paused;
        if (paused) {
            progressPaint.setColor(Color.parseColor("#64748B"));
        } else if (this.scorePercent >= 70) {
            progressPaint.setColor(Color.parseColor("#16A34A"));
        } else if (this.scorePercent >= 45) {
            progressPaint.setColor(Color.parseColor("#D97706"));
        } else {
            progressPaint.setColor(Color.parseColor("#DC2626"));
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        float stroke = compactMode ? size * 0.11f : size * 0.09f;

        trackPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeWidth(stroke);

        float pad = stroke / 2f + 2f;
        arcBounds.set(pad, pad, size - pad, size - pad);

        if (compactMode) {
            canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 2f, centerBgPaint);
        }

        canvas.drawArc(arcBounds, -90f, 360f, false, trackPaint);
        float sweep = paused ? 360f : (scorePercent / 100f) * 360f;
        canvas.drawArc(arcBounds, -90f, sweep, false, progressPaint);

        textPaint.setColor(compactMode ? Color.WHITE : Color.parseColor("#0F172A"));
        textPaint.setTextSize(compactMode ? size * 0.30f : size * 0.24f);
        String label = paused ? "II" : (scorePercent + "%");
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float y = (size / 2f) - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, size / 2f, y, textPaint);
    }
}
