package com.neurofocus.ai.overlay;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.neurofocus.ai.engine.FocusScoreEngine;

/**
 * Floating overlay alert card rendered over active apps (YouTube/PDF/Chrome).
 * Highlights Multi-Face Intruder Guard in bright RED and cognitive/fatigue alerts in dark purple.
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
        bg.setCornerRadius(dp(20));
        bg.setColor(Color.parseColor("#F21A1133"));
        bg.setStroke(dp(2), Color.parseColor("#8B5CF6"));
        setBackground(bg);

        titleView = new TextView(context);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        addView(titleView);

        messageView = new TextView(context);
        messageView.setTextColor(Color.parseColor("#E9D5FF"));
        messageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        messageView.setPadding(0, dp(6), 0, dp(8));
        addView(messageView);

        gestureHintView = new TextView(context);
        gestureHintView.setText("Nod head = Snooze 5m · Double blink = Start Break");
        gestureHintView.setTextColor(Color.parseColor("#C4B5FD"));
        gestureHintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        gestureHintView.setPadding(0, 0, 0, dp(12));
        addView(gestureHintView);

        LinearLayout actionsRow = new LinearLayout(context);
        actionsRow.setOrientation(HORIZONTAL);
        actionsRow.setGravity(Gravity.END);

        TextView dismissBtn = chip(context, "Dismiss", "#33245E");
        dismissBtn.setOnClickListener(v -> callback.onDismissRequested());

        TextView snoozeBtn = chip(context, "Snooze 5m", "#3B2870");
        snoozeBtn.setOnClickListener(v -> callback.onSnoozeRequested());

        TextView breakBtn = chip(context, "Eye Break", "#7C3AED");
        breakBtn.setOnClickListener(v -> callback.onBreakRequested());

        actionsRow.addView(dismissBtn);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        sLp.leftMargin = dp(8);
        actionsRow.addView(snoozeBtn, sLp);
        actionsRow.addView(breakBtn, sLp);
        addView(actionsRow);
    }

    private TextView chip(Context ctx, String label, String hex) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        bg.setColor(Color.parseColor(hex));
        tv.setBackground(bg);
        return tv;
    }

    public void bindAlert(FocusScoreEngine.AlertType type, String message) {
        GradientDrawable bg = (GradientDrawable) getBackground();
        if (type == FocusScoreEngine.AlertType.INTRUDER) {
            titleView.setText("PRIVACY ALERT · MULTI-FACE GUARD");
            bg.setColor(Color.parseColor("#F57F1D1D"));
            bg.setStroke(dp(2), Color.parseColor("#EF4444"));
        } else if (type == FocusScoreEngine.AlertType.DISTRACTION) {
            titleView.setText("DISTRACTION GUARD");
            bg.setColor(Color.parseColor("#F21A1133"));
            bg.setStroke(dp(2), Color.parseColor("#F59E0B"));
        } else {
            titleView.setText("BLINKBONK VOICE CHECK-IN");
            bg.setColor(Color.parseColor("#F21A1133"));
            bg.setStroke(dp(2), Color.parseColor("#8B5CF6"));
        }
        messageView.setText(message);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
