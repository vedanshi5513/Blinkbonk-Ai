package com.neurofocus.ai.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Renders a 1080x1920 PNG Focus DNA / Session Report share card strictly on Android Canvas
 * (no external images) and dispatches ACTION_SEND via FileProvider.
 */
public final class ShareCardRenderer {

    private ShareCardRenderer() {}

    public static Intent createShareIntent(Context context,
                                           String subject,
                                           int focusPercent,
                                           int durationMinutes,
                                           String bestHourLabel,
                                           int streakDays) throws IOException {
        Bitmap bmp = renderCardBitmap(subject, focusPercent, durationMinutes, bestHourLabel, streakDays);

        File dir = new File(context.getCacheDir(), "share_cards");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Unable to create share_cards cache directory");
        }
        File outFile = new File(dir, "neurofocus_card_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        } finally {
            bmp.recycle();
        }

        Uri uri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                outFile
        );

        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("image/png");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.putExtra(Intent.EXTRA_TEXT, "NeuroFocus AI · " + subject + " · Focus " + focusPercent + "%");
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(share, "Share Focus Card");
    }

    public static Bitmap renderCardBitmap(String subject,
                                          int focusPercent,
                                          int durationMinutes,
                                          String bestHourLabel,
                                          int streakDays) {
        int w = 1080;
        int h = 1920;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // Deep slate background
        c.drawColor(Color.parseColor("#0F172A"));

        Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardPaint.setColor(Color.parseColor("#1E293B"));
        c.drawRoundRect(new RectF(72, 180, w - 72, h - 220), 48, 48, cardPaint);

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(64);
        titlePaint.setFakeBoldText(true);
        c.drawText("NeuroFocus AI", 132, 320, titlePaint);

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(Color.parseColor("#94A3B8"));
        subPaint.setTextSize(38);
        c.drawText("100% On-Device Focus DNA Report", 132, 386, subPaint);

        // Score ring
        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(42);
        trackPaint.setColor(Color.parseColor("#334155"));

        Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(42);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(focusPercent >= 70 ? Color.parseColor("#22C55E") : Color.parseColor("#F59E0B"));

        RectF ringRect = new RectF(310, 520, w - 310, 520 + (w - 620));
        c.drawArc(ringRect, -90, 360, false, trackPaint);
        c.drawArc(ringRect, -90, (focusPercent / 100f) * 360f, false, arcPaint);

        Paint scorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setColor(Color.WHITE);
        scorePaint.setTextSize(132);
        scorePaint.setFakeBoldText(true);
        scorePaint.setTextAlign(Paint.Align.CENTER);
        c.drawText(focusPercent + "%", w / 2f, 795, scorePaint);

        Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#CBD5E1"));
        labelPaint.setTextSize(38);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText("AVG FOCUS SCORE", w / 2f, 865, labelPaint);

        // Metrics rows
        Paint metricLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
        metricLabel.setColor(Color.parseColor("#94A3B8"));
        metricLabel.setTextSize(36);

        Paint metricVal = new Paint(Paint.ANTI_ALIAS_FLAG);
        metricVal.setColor(Color.WHITE);
        metricVal.setTextSize(54);
        metricVal.setFakeBoldText(true);

        drawStatRow(c, 132, 1120, "SUBJECT", subject, metricLabel, metricVal);
        drawStatRow(c, 132, 1280, "STUDY TIME", durationMinutes + " mins", metricLabel, metricVal);
        drawStatRow(c, 132, 1440, "PEAK FOCUS HOUR", bestHourLabel, metricLabel, metricVal);
        drawStatRow(c, 132, 1600, "CURRENT STREAK", streakDays + " days", metricLabel, metricVal);

        Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(Color.parseColor("#64748B"));
        footerPaint.setTextSize(32);
        footerPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText("Zero Cloud · Zero Video Saved · Pure Local Intelligence", w / 2f, h - 120, footerPaint);

        return bmp;
    }

    private static void drawStatRow(Canvas c, float x, float y, String label, String value,
                                    Paint lp, Paint vp) {
        c.drawText(label, x, y, lp);
        c.drawText(value, x, y + 64, vp);
    }
}
