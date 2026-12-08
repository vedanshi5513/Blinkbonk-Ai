package com.neurofocus.ai.overlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.neurofocus.ai.MainActivity;
import com.neurofocus.ai.engine.FocusScoreEngine;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.ui.EyeYogaActivity;

/**
 * Stealth Floating Bubble Service using WindowManager TYPE_APPLICATION_OVERLAY:
 * - Compact semi-transparent pill over YouTube / PDF / Chrome: "Focus 85% • Blinks 12/min"
 * - Draggable with edge-snap
 * - Single-tap expands quick controls, Double-tap returns directly to Blinkbonk app
 * - Zero camera preview on screen while running silently in background
 */
public class FocusPillService extends Service {

    public static final String ACTION_UPDATE_METRICS = "com.neurofocus.ai.UPDATE_PILL";
    public static final String ACTION_SHOW_ALERT = "com.neurofocus.ai.SHOW_ALERT";
    public static final String ACTION_HIDE_ALERT = "com.neurofocus.ai.HIDE_ALERT";
    public static final String EXTRA_FOCUS = "focus";
    public static final String EXTRA_BLINK_RATE = "blink_rate";
    public static final String EXTRA_FATIGUE = "fatigue";
    public static final String EXTRA_PAUSED = "paused";
    public static final String EXTRA_ALERT_TYPE = "alert_type";
    public static final String EXTRA_ALERT_MSG = "alert_msg";

    private WindowManager windowManager;
    private LinearLayout pillContainer;
    private View statusDot;
    private TextView pillLabel;
    private WindowManager.LayoutParams pillParams;

    private LinearLayout expandedCard;
    private TextView cardTitle;
    private TextView cardStats;
    private WindowManager.LayoutParams cardParams;
    private boolean expandedVisible = false;

    private OverlayAlertView alertView;
    private WindowManager.LayoutParams alertParams;
    private boolean alertVisible = false;

    private int latestFocus = 92;
    private int latestBlinkRate = 14;
    private int latestFatigue = 8;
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
                latestBlinkRate = intent.getIntExtra(EXTRA_BLINK_RATE, latestBlinkRate);
                latestFatigue = intent.getIntExtra(EXTRA_FATIGUE, latestFatigue);
                latestPaused = intent.getBooleanExtra(EXTRA_PAUSED, false);
                updatePillText();
                if (expandedVisible && cardStats != null) {
                    cardStats.setText("Focus " + latestFocus + "% • Blinks " + latestBlinkRate
                            + "/min · Fatigue " + latestFatigue + "%"
                            + (latestPaused ? " (Break)" : ""));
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
                showAlertCard(type, msg != null ? msg : "Take a short break?");
            } else if (ACTION_HIDE_ALERT.equals(action)) {
                hideAlertCard();
            }
        }
        return START_NOT_STICKY;
    }

    private void createPillOverlay() {
        pillContainer = new LinearLayout(this);
        pillContainer.setOrientation(LinearLayout.HORIZONTAL);
        pillContainer.setGravity(Gravity.CENTER_VERTICAL);
        pillContainer.setPadding(dp(12), dp(8), dp(14), dp(8));

        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(999));
        pillBg.setColor(Color.parseColor("#E61A1133"));
        pillBg.setStroke(dp(1), Color.parseColor("#8B5CF6"));
        pillContainer.setBackground(pillBg);
        pillContainer.setElevation(dp(8));

        statusDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.parseColor("#10B981"));
        statusDot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9));
        dotLp.rightMargin = dp(8);
        pillContainer.addView(statusDot, dotLp);

        pillLabel = new TextView(this);
        pillLabel.setTextColor(Color.WHITE);
        pillLabel.setTextSize(12f);
        pillLabel.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        pillContainer.addView(pillLabel);

        updatePillText();

        pillParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        pillParams.gravity = Gravity.TOP | Gravity.END;
        pillParams.x = dp(12);
        pillParams.y = dp(90);

        GestureDetector tapDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                toggleExpandedCard();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                hideExpandedCard();
                openMainApp();
                return true;
            }
        });

        pillContainer.setOnTouchListener(new View.OnTouchListener() {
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
                            // Gravity is TOP|END so positive dx moves closer to right edge (smaller x)
                            pillParams.x = Math.max(dp(6), initialX - Math.round(dx));
                            pillParams.y = Math.max(dp(36), initialY + Math.round(dy));
                            safeUpdateView(pillContainer, pillParams);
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
            windowManager.addView(pillContainer, pillParams);
        } catch (Exception ignored) {
            stopSelf();
        }
    }

    private void updatePillText() {
        if (pillLabel == null) return;
        pillLabel.setText("Focus " + latestFocus + "% • Blinks " + latestBlinkRate + "/min");
        if (statusDot != null) {
            GradientDrawable dotBg = (GradientDrawable) statusDot.getBackground();
            if (latestPaused) {
                dotBg.setColor(Color.parseColor("#A855F7"));
            } else if (latestFocus < 65) {
                dotBg.setColor(Color.parseColor("#F59E0B"));
            } else {
                dotBg.setColor(Color.parseColor("#10B981"));
            }
        }
    }

    private void snapPillToNearestEdge() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int pillW = Math.max(dp(180), pillContainer.getWidth());
        int margin = dp(10);
        int leftDist = screenW - pillParams.x - pillW;
        pillParams.x = leftDist < (screenW / 2) ? (screenW - pillW - margin) : margin;
        pillParams.y = Math.max(dp(48), Math.min(dm.heightPixels - dp(80), pillParams.y));
        safeUpdateView(pillContainer, pillParams);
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
        bg.setCornerRadius(dp(20));
        bg.setColor(Color.parseColor("#F21A1133"));
        bg.setStroke(dp(1), Color.parseColor("#8B5CF6"));
        expandedCard.setBackground(bg);

        cardTitle = new TextView(this);
        cardTitle.setText("Blinkbonk Stealth Mode");
        cardTitle.setTextColor(Color.WHITE);
        cardTitle.setTextSize(14f);
        cardTitle.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        expandedCard.addView(cardTitle);

        cardStats = new TextView(this);
        cardStats.setText("Focus " + latestFocus + "% • Blinks " + latestBlinkRate
                + "/min · Fatigue " + latestFatigue + "%");
        cardStats.setTextColor(Color.parseColor("#DDD6FE"));
        cardStats.setTextSize(12f);
        cardStats.setPadding(0, dp(4), 0, dp(10));
        expandedCard.addView(cardStats);

        TextView hint = new TextView(this);
        hint.setText("Double-tap bubble anytime to return to app");
        hint.setTextColor(Color.parseColor("#94A3B8"));
        hint.setTextSize(11f);
        hint.setPadding(0, 0, 0, dp(10));
        expandedCard.addView(hint);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView openBtn = createActionChip("Open App", "#7C3AED");
        openBtn.setOnClickListener(v -> {
            hideExpandedCard();
            openMainApp();
        });

        TextView breakBtn = createActionChip("Eye Break", "#3B2870");
        breakBtn.setOnClickListener(v -> {
            hideExpandedCard();
            launchEyeYoga();
        });

        TextView stopBtn = createActionChip("Stop", "#991B1B");
        stopBtn.setOnClickListener(v -> {
            hideExpandedCard();
            Intent stopIntent = new Intent(this, SessionService.class);
            stopIntent.setAction(SessionService.ACTION_STOP_SESSION);
            startService(stopIntent);
        });

        btnRow.addView(openBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mLp.leftMargin = dp(6);
        btnRow.addView(breakBtn, mLp);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f);
        sLp.leftMargin = dp(6);
        btnRow.addView(stopBtn, sLp);

        expandedCard.addView(btnRow);

        cardParams = new WindowManager.LayoutParams(
                dp(290),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        cardParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        cardParams.y = dp(138);

        try {
            windowManager.addView(expandedCard, cardParams);
            expandedVisible = true;
        } catch (Exception ignored) {
        }
    }

    private TextView createActionChip(String label, String hex) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        bg.setColor(Color.parseColor(hex));
        tv.setBackground(bg);
        return tv;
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

    private void openMainApp() {
        Intent main = new Intent(this, MainActivity.class);
        main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(main);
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
        if (pillContainer != null && windowManager != null) {
            try {
                windowManager.removeView(pillContainer);
            } catch (Exception ignored) {
            }
            pillContainer = null;
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
