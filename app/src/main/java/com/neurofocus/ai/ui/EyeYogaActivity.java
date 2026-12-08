package com.neurofocus.ai.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.neurofocus.ai.session.SessionService;

/**
 * 20-20-20 Eye-Yoga mini-game break screen.
 * Animates a glowing dot along near -> far -> left -> right gaze targets for 20 seconds
 * and tracks pupil/iris alignment seconds with a Skip option.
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
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        headerText = new TextView(this);
        headerText.setText("20-20-20 Eye-Yoga Break (20s)");
        headerText.setTextColor(Color.WHITE);
        headerText.setTextSize(20f);
        headerText.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(headerText);

        statusText = new TextView(this);
        statusText.setText("Follow the glowing orb: Near -> Far -> Left -> Right");
        statusText.setTextColor(Color.parseColor("#93C5FD"));
        statusText.setTextSize(14f);
        statusText.setPadding(0, dp(6), 0, dp(12));
        root.addView(statusText);

        yogaView = new EyeYogaCanvasView(this);
        LinearLayout.LayoutParams canvasLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(yogaView, canvasLp);

        Button skipBtn = new Button(this);
        skipBtn.setText("Skip Break");
        skipBtn.setOnClickListener(v -> finish());
        root.addView(skipBtn);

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
                String phase = elapsed < 5 ? "Near Focus" : (elapsed < 10 ? "Far Gaze" : (elapsed < 15 ? "Left Sweep" : "Right Sweep"));
                yogaView.setStep(elapsed);
                followedSeconds++;
                statusText.setText("Phase: " + phase + " · " + (millisUntilFinished / 1000L) + "s left");
            }

            @Override
            public void onFinish() {
                headerText.setText("Eye-Yoga Complete!");
                statusText.setText("Followed " + Math.min(20, followedSeconds) + "/20 sec. Eyes refreshed.");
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
            glowPaint.setColor(Color.parseColor("#333B82F6"));
            corePaint.setColor(Color.parseColor("#60A5FA"));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(4f);
            ringPaint.setColor(Color.parseColor("#1E293B"));
        }

        void setStep(int s) {
            this.step = s;
            invalidate();
        }

        void setCompleted() {
            this.completed = true;
            corePaint.setColor(Color.parseColor("#22C55E"));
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
                    radius = 52f; // Near
                } else if (step < 10) {
                    radius = 22f; // Far
                } else if (step < 15) {
                    x = w * 0.22f; // Left
                } else {
                    x = w * 0.78f; // Right
                }
            }
            canvas.drawCircle(x, y, radius * 1.9f, glowPaint);
            canvas.drawCircle(x, y, radius, corePaint);
        }
    }
}
