package com.neurofocus.ai.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Canvas bar chart rendering Focus DNA hourly averages and session fatigue trends.
 * Zero external charting libraries.
 */
public class BarChartView extends View {

    public static final class BarEntry {
        public final String label;
        public final float value0to100;
        public final boolean highlight;

        public BarEntry(String label, float value0to100, boolean highlight) {
            this.label = label;
            this.value0to100 = value0to100;
            this.highlight = highlight;
        }
    }

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    private final List<BarEntry> entries = new ArrayList<>();

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        gridPaint.setColor(Color.parseColor("#E2E8F0"));
        gridPaint.setStrokeWidth(2f);

        labelPaint.setColor(Color.parseColor("#475569"));
        labelPaint.setTextSize(28f);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(Color.parseColor("#0F172A"));
        valuePaint.setTextSize(26f);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);
    }

    public void setData(List<BarEntry> data) {
        entries.clear();
        if (data != null) {
            entries.addAll(data);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float topPad = 40f;
        float bottomPad = 56f;
        float chartH = Math.max(40f, h - topPad - bottomPad);

        // Baseline & 50% / 100% guides
        canvas.drawLine(24f, topPad + chartH, w - 24f, topPad + chartH, gridPaint);
        canvas.drawLine(24f, topPad + chartH * 0.5f, w - 24f, topPad + chartH * 0.5f, gridPaint);

        if (entries.isEmpty()) {
            labelPaint.setTextSize(34f);
            canvas.drawText("No Focus DNA samples yet", w / 2f, h / 2f, labelPaint);
            return;
        }

        float usableW = w - 48f;
        float slotW = usableW / entries.size();
        float barW = Math.min(54f, slotW * 0.56f);

        for (int i = 0; i < entries.size(); i++) {
            BarEntry e = entries.get(i);
            float cx = 24f + slotW * (i + 0.5f);
            float ratio = Math.max(0.05f, Math.min(1f, e.value0to100 / 100f));
            float barTop = topPad + chartH * (1f - ratio);
            float barBottom = topPad + chartH;

            barPaint.setColor(Color.parseColor(e.highlight ? "#2563EB" : "#94A3B8"));
            barRect.set(cx - barW / 2f, barTop, cx + barW / 2f, barBottom);
            canvas.drawRoundRect(barRect, 10f, 10f, barPaint);

            canvas.drawText(Math.round(e.value0to100) + "%", cx, barTop - 10f, valuePaint);
            canvas.drawText(e.label, cx, h - 18f, labelPaint);
        }
    }
}
