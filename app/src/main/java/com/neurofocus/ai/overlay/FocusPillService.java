package com.neurofocus.ai.overlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.neurofocus.ai.engine.FocusScoreEngine;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.ui.EyeYogaActivity;
import com.neurofocus.ai.ui.view.RingScoreView;

/**
 * Manages the 56x56dp semi-transparent floating focus pill over all apps (YouTube/PDF)
 * using WindowManager TYPE_APPLICATION_OVERLAY, edge-snapping, tap-to-expand card,
 * and zero-touch OverlayAlertView alerts.
 */
public class FocusPillService extends Service {

    public static final String ACTION_UPDATE_METRICS = "com.neurofocus.ai.UPDATE_PILL";
    public static final String ACTION_SHOW_ALERT = "com.neurofocus.ai.SHOW_ALERT";
    public static final String ACTION_HIDE_ALERT = "com.neurofocus.ai.HIDE_ALERT";
    public static final String EXTRA_FOCUS = "focus";
    public static final String EXTRA_FATIGUE = "fatigue";
    public static final String EXTRA_PAUSED = "paused";
    public static final String EXTRA_ALERT_TYPE = "alert_type";
    public static final String EXTRA_ALERT_MSG = "alert_msg";

    private WindowManager windowManager;
    private RingScoreView pillView;
    private WindowManager.LayoutParams pillParams;

    private LinearLayout expandedCard;
    private TextView cardTitle;
    private TextView cardStats;
    private WindowManager.LayoutParams cardParams;
    private boolean expandedVisible = false;

    private OverlayAlertView alertView;
    private WindowManager.LayoutParams alertParams;
    private boolean alertVisible = false;

    private int latestFocus = 85;
    private int latestFatigue = 15;
    private boolean latestPaused = false;

    @Override
    public void onCreate() {
        super.onCreate();
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createPillOverlay();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.getAction() != null) {
            String action = intent.getAction();
            if (ACTION_UPDATE_METRICS.equals(action)) {
                latestFocus = intent.getIntExtra(EXTRA_FOCUS, latestFocus);
                latestFatigue = intent.getIntExtra(EXTRA_FATIGUE, latestFatigue);
                latestPaused = intent.getBooleanExtra(EXTRA_PAUSED, false);
                if (pillView != null) {
                    pillView.setScore(latestFocus, latestPaused);
                }
                if (expandedVisible && cardStats != null) {
                    cardStats.setText("Focus: " + latestFocus + "% · Fatigue: " + latestFatigue + "%"
                            + (latestPaused ? " (Paused)" : ""));
                }
            } else if (ACTION_SHOW_ALERT.equals(action)) {
                String typeName = intent.getStringExtra(EXTRA_ALERT_TYPE);
                String msg = intent.getStringExtra(EXTRA_ALERT_MSG);
                FocusScoreEngine.AlertType type = FocusScoreEngine.AlertType.FATIGUE_DROP;
                if (typeName != null) {
                    try {
                        type = FocusScoreEngine.AlertType.valueOf(typeName);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                showAlertCard(type, msg != null ? msg : "Chhota break lein?");
            } else if (ACTION_HIDE_ALERT.equals(action)) {
                hideAlertCard();
            }
        }
        return START_NOT_STICKY;
    }

    private void createPillOverlay() {
        int sizePx = dp(56);
        pillView = new RingScoreView(this);
        pillView.setCompactMode(true);
        pillView.setScore(latestFocus, latestPaused);
        pillView.setAlpha(0.90f);

        pillParams = new WindowManager.LayoutParams(
                sizePx,
                sizePx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        pillParams.gravity = Gravity.TOP | Gravity.START;
        pillParams.x = dp(12);
        pillParams.y = dp(140);

        GestureDetector tapDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                toggleExpandedCard();
                return true;
            }
        });

        pillView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float downRawX, downRawY;
            private boolean dragging = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                tapDetector.onTouchEvent(event);
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = pillParams.x;
                        initialY = pillParams.y;
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (Math.hypot(dx, dy) > dp(6)) {
                            dragging = true;
                            pillParams.x = initialX + Math.round(dx);
                            pillParams.y = initialY + Math.round(dy);
                            safeUpdateView(pillView, pillParams);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (dragging) {
                            snapPillToNearestEdge();
                        }
                        return true;
                }
                return false;
            }
        });

        try {
            windowManager.addView(pillView, pillParams);
        } catch (Exception ignored) {
            stopSelf();
        }
    }

    private void snapPillToNearestEdge() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int pillW = dp(56);
        int margin = dp(10);
        pillParams.x = (pillParams.x + pillW / 2) < (screenW / 2) ? margin : (screenW - pillW - margin);
        pillParams.y = Math.max(dp(48), Math.min(dm.heightPixels - pillW - dp(48), pillParams.y));
        safeUpdateView(pillView, pillParams);
    }

    private void toggleExpandedCard() {
        if (expandedVisible) {
            hideExpandedCard();
            return;
        }
        expandedCard = new LinearLayout(this);
        expandedCard.setOrientation(LinearLayout.VERTICAL);
        expandedCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.parseColor("#F20F172A"));
        bg.setStroke(dp(1), Color.parseColor("#334155"));
        expandedCard.setBackground(bg);

        cardTitle = new TextView(this);
        cardTitle.setText("NeuroFocus Live");
        cardTitle.setTextColor(Color.WHITE);
        cardTitle.setTextSize(14f);
        cardTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        expandedCard.addView(cardTitle);

        cardStats = new TextView(this);
        cardStats.setText("Focus: " + latestFocus + "% · Fatigue: " + latestFatigue + "%"
                + (latestPaused ? " (Paused)" : ""));
        cardStats.setTextColor(Color.parseColor("#CBD5E1"));
        cardStats.setPadding(0, dp(4), 0, dp(10));
        expandedCard.addView(cardStats);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button breakBtn = new Button(this);
        breakBtn.setText("Break lein?");
        breakBtn.setOnClickListener(v -> {
            hideExpandedCard();
            launchEyeYoga();
        });

        Button stopBtn = new Button(this);
        stopBtn.setText("Stop");
        stopBtn.setOnClickListener(v -> {
            hideExpandedCard();
            Intent stopIntent = new Intent(this, SessionService.class);
            stopIntent.setAction(SessionService.ACTION_STOP_SESSION);
            startService(stopIntent);
        });

        btnRow.addView(breakBtn);
        btnRow.addView(stopBtn);
        expandedCard.addView(btnRow);

        cardParams = new WindowManager.LayoutParams(
                dp(250),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        cardParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        cardParams.y = dp(90);

        try {
            windowManager.addView(expandedCard, cardParams);
            expandedVisible = true;
        } catch (Exception ignored) {
        }
    }

    private void hideExpandedCard() {
        if (expandedVisible && expandedCard != null && windowManager != null) {
            try {
                windowManager.removeView(expandedCard);
            } catch (Exception ignored) {
            }
            expandedVisible = false;
            expandedCard = null;
        }
    }

    private void showAlertCard(FocusScoreEngine.AlertType type, String msg) {
        if (windowManager == null) return;
        if (alertView == null) {
            alertView = new OverlayAlertView(this, new OverlayAlertView.Callback() {
                @Override
                public void onBreakRequested() {
                    hideAlertCard();
                    launchEyeYoga();
                }

                @Override
                public void onSnoozeRequested() {
                    hideAlertCard();
                    Intent snooze = new Intent(FocusPillService.this, SessionService.class);
                    snooze.setAction(SessionService.ACTION_SNOOZE_5M);
                    startService(snooze);
                }

                @Override
                public void onDismissRequested() {
                    hideAlertCard();
                }
            });
        }
        alertView.bindAlert(type, msg);

        if (!alertVisible) {
            alertParams = new WindowManager.LayoutParams(
                    dp(320),
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT
            );
            alertParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            alertParams.y = dp(72);
            try {
                windowManager.addView(alertView, alertParams);
                alertVisible = true;
            } catch (Exception ignored) {
            }
        }
    }

    private void hideAlertCard() {
        if (alertVisible && alertView != null && windowManager != null) {
            try {
                windowManager.removeView(alertView);
            } catch (Exception ignored) {
            }
            alertVisible = false;
        }
    }

    private void launchEyeYoga() {
        Intent yoga = new Intent(this, EyeYogaActivity.class);
        yoga.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(yoga);
    }

    private void safeUpdateView(View view, WindowManager.LayoutParams params) {
        if (windowManager != null && view != null && view.isAttachedToWindow()) {
            try {
                windowManager.updateViewLayout(view, params);
            } catch (Exception ignored) {
            }
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        hideExpandedCard();
        hideAlertCard();
        if (pillView != null && windowManager != null) {
            try {
                windowManager.removeView(pillView);
            } catch (Exception ignored) {
            }
            pillView = null;
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
