package com.neurofocus.ai.overlay;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.neurofocus.ai.engine.FocusScoreEngine;

/**
 * Floating overlay alert card rendered over any active app (YouTube/PDF).
 * Supports zero-touch air gestures ("Sir hilaao = Break · 2 baar blink = Snooze")
 * as well as one-tap Break, Snooze, and Dismiss actions.
 */
public class OverlayAlertView extends LinearLayout {

    public interface Callback {
        void onBreakRequested();
        void onSnoozeRequested();
        void onDismissRequested();
    }

    private final TextView titleView;
    private final TextView messageView;
    private final TextView gestureHintView;

    public OverlayAlertView(Context context, Callback callback) {
        super(context);
        setOrientation(VERTICAL);
        int pad = dp(16);
        setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(Color.parseColor("#F20F172A"));
        bg.setStroke(dp(2), Color.parseColor("#3B82F6"));
        setBackground(bg);

        titleView = new TextView(context);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTypeface(null, android.graphics.Typeface.BOLD);
        addView(titleView);

        messageView = new TextView(context);
        messageView.setTextColor(Color.parseColor("#E2E8F0"));
        messageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        messageView.setPadding(0, dp(6), 0, dp(10));
        addView(messageView);

        gestureHintView = new TextView(context);
        gestureHintView.setText("Sir hilaao = Break · 2 baar blink = Snooze");
        gestureHintView.setTextColor(Color.parseColor("#93C5FD"));
        gestureHintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        gestureHintView.setTypeface(null, android.graphics.Typeface.BOLD);
        gestureHintView.setPadding(0, 0, 0, dp(12));
        addView(gestureHintView);

        LinearLayout actionsRow = new LinearLayout(context);
        actionsRow.setOrientation(HORIZONTAL);
        actionsRow.setGravity(Gravity.END);

        Button snoozeBtn = new Button(context);
        snoozeBtn.setText("Snooze 5m");
        snoozeBtn.setOnClickListener(v -> callback.onSnoozeRequested());

        Button breakBtn = new Button(context);
        breakBtn.setText("Eye-Yoga Break");
        breakBtn.setOnClickListener(v -> callback.onBreakRequested());

        Button dismissBtn = new Button(context);
        dismissBtn.setText("Dismiss");
        dismissBtn.setOnClickListener(v -> callback.onDismissRequested());

        actionsRow.addView(dismissBtn);
        actionsRow.addView(snoozeBtn);
        actionsRow.addView(breakBtn);
        addView(actionsRow);
    }

    public void bindAlert(FocusScoreEngine.AlertType type, String message) {
        GradientDrawable bg = (GradientDrawable) getBackground();
        if (type == FocusScoreEngine.AlertType.INTRUDER) {
            titleView.setText("INTRUDER ALERT");
            bg.setColor(Color.parseColor("#F27F1D1D"));
            bg.setStroke(dp(2), Color.parseColor("#EF4444"));
        } else if (type == FocusScoreEngine.AlertType.DISTRACTION) {
            titleView.setText("DISTRACTION GUARD");
            bg.setColor(Color.parseColor("#F20F172A"));
            bg.setStroke(dp(2), Color.parseColor("#F59E0B"));
        } else {
            titleView.setText("NEUROFOCUS CHECK-IN");
            bg.setColor(Color.parseColor("#F20F172A"));
            bg.setStroke(dp(2), Color.parseColor("#3B82F6"));
        }
        messageView.setText(message);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
