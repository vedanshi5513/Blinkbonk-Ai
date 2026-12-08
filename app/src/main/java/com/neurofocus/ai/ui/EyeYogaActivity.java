package com.neurofocus.ai.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.neurofocus.ai.session.SessionService;

/**
 * Dark Purple Premium 20-second eye break screen ("look far away").
 */
public class EyeYogaActivity extends AppCompatActivity {

    private TextView headerText;
    private TextView statusText;
    private EyeYogaCanvasView yogaView;
    private CountDownTimer timer;
    private int followedSeconds = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D081D"));
        root.setPadding(dp(20), dp(28), dp(20), dp(28));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(22), dp(26), dp(22), dp(24));
        card.setElevation(dp(8));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(30));
        cardBg.setColor(Color.parseColor("#1B1236"));
        cardBg.setStroke(dp(1), Color.parseColor("#33245E"));
        card.setBackground(cardBg);

        headerText = new TextView(this);
        headerText.setText("20-Second Eye Break");
        headerText.setTextColor(Color.WHITE);
        headerText.setTextSize(22f);
        headerText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        headerText.setGravity(Gravity.CENTER);
        card.addView(headerText);

        statusText = new TextView(this);
        statusText.setText("Look far away and follow the glowing purple orb");
        statusText.setTextColor(Color.parseColor("#C4B5FD"));
        statusText.setTextSize(14f);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, dp(6), 0, dp(16));
        card.addView(statusText);

        yogaView = new EyeYogaCanvasView(this);
        card.addView(yogaView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(260)));

        TextView skipBtn = new TextView(this);
        skipBtn.setText("Done / Back");
        skipBtn.setTextSize(15f);
        skipBtn.setTextColor(Color.WHITE);
        skipBtn.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        skipBtn.setGravity(Gravity.CENTER);
        GradientDrawable btnBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#6D28D9")}
        );
        btnBg.setCornerRadius(dp(999));
        skipBtn.setBackground(btnBg);
        skipBtn.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        btnLp.topMargin = dp(18);
        card.addView(skipBtn, btnLp);

        root.addView(card);
        setContentView(root);
        startBreakSession();
    }

    private void startBreakSession() {
        Intent rec = new Intent(this, SessionService.class);
        rec.setAction(SessionService.ACTION_RECORD_BREAK);
        startService(rec);

        timer = new CountDownTimer(20_000L, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                int elapsed = 20 - (int) (millisUntilFinished / 1000L);
                String phase = elapsed < 5 ? "Look Far Away" : (elapsed < 10 ? "Soft Blink" : (elapsed < 15 ? "Left Gaze" : "Right Gaze"));
                yogaView.setStep(elapsed);
                followedSeconds++;
                statusText.setText(phase + " · " + (millisUntilFinished / 1000L) + "s left");
            }

            @Override
            public void onFinish() {
                headerText.setText("Eyes Refreshed!");
                statusText.setText("Great job resting your eyes for " + Math.min(20, followedSeconds) + " seconds.");
                yogaView.setCompleted();
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) {
            timer.cancel();
        }
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static final class EyeYogaCanvasView extends View {
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int step = 0;
        private boolean completed = false;

        EyeYogaCanvasView(Context context) {
            super(context);
            glowPaint.setColor(Color.parseColor("#448B5CF6"));
            corePaint.setColor(Color.parseColor("#A855F7"));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(6f);
            ringPaint.setColor(Color.parseColor("#2E2057"));
        }

        void setStep(int s) {
            this.step = s;
            invalidate();
        }

        void setCompleted() {
            this.completed = true;
            corePaint.setColor(Color.parseColor("#10B981"));
            glowPaint.setColor(Color.parseColor("#3310B981"));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            canvas.drawCircle(cx, cy, Math.min(w, h) * 0.36f, ringPaint);

            float x = cx;
            float y = cy;
            float radius = 34f;
            if (!completed) {
                if (step < 5) {
                    radius = 24f;
                } else if (step < 10) {
                    radius = 48f;
                } else if (step < 15) {
                    x = w * 0.24f;
                } else {
                    x = w * 0.76f;
                }
            }
            canvas.drawCircle(x, y, radius * 1.8f, glowPaint);
            canvas.drawCircle(x, y, radius, corePaint);
        }
    }
}
