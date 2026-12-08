package com.neurofocus.ai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.data.SessionEntity;
import com.neurofocus.ai.ml.FaceLandmarkerHelper;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.ui.FocusDnaActivity;
import com.neurofocus.ai.ui.GoalSetupActivity;
import com.neurofocus.ai.ui.OnboardingActivity;
import com.neurofocus.ai.ui.SettingsActivity;
import com.neurofocus.ai.ui.view.RingScoreView;
import com.neurofocus.ai.util.SettingsStore;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Home dashboard showing today's Focus Score ring, study streak,
 * privacy status, and entry points to Goal Setup, Focus DNA, and Settings.
 */
public class MainActivity extends AppCompatActivity {

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private RingScoreView ringView;
    private TextView streakText;
    private TextView statusNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!SettingsStore.getInstance(this).isOnboardingDone()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboardStats();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F8FAFC"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));

        TextView title = new TextView(this);
        title.setText("NeuroFocus AI");
        title.setTextSize(26f);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("100% Offline · On-Device Cognitive Tracker");
        subtitle.setTextSize(14f);
        subtitle.setTextColor(Color.parseColor("#475569"));
        subtitle.setPadding(0, dp(4), 0, dp(20));
        root.addView(subtitle);

        // Today's score ring card
        LinearLayout scoreCard = new LinearLayout(this);
        scoreCard.setOrientation(LinearLayout.VERTICAL);
        scoreCard.setGravity(Gravity.CENTER_HORIZONTAL);
        scoreCard.setPadding(dp(20), dp(24), dp(20), dp(24));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(20));
        cardBg.setColor(Color.WHITE);
        cardBg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
        scoreCard.setBackground(cardBg);

        ringView = new RingScoreView(this);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(dp(168), dp(168));
        scoreCard.addView(ringView, ringLp);

        streakText = new TextView(this);
        streakText.setText("Streak: 0 days · Today Avg: --%");
        streakText.setTextSize(15f);
        streakText.setTextColor(Color.parseColor("#0F172A"));
        streakText.setPadding(0, dp(16), 0, dp(4));
        scoreCard.addView(streakText);

        statusNote = new TextView(this);
        statusNote.setTextSize(13f);
        statusNote.setTextColor(Color.parseColor("#64748B"));
        scoreCard.addView(statusNote);

        root.addView(scoreCard);

        // Primary Start Session button
        Button startBtn = new Button(this);
        startBtn.setText("Start Session");
        startBtn.setTextSize(16f);
        startBtn.setTextColor(Color.WHITE);
        startBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        btnLp.topMargin = dp(20);
        startBtn.setOnClickListener(v -> launchSessionFlow());
        root.addView(startBtn, btnLp);

        // Secondary navigation buttons
        Button dnaBtn = new Button(this);
        dnaBtn.setText("Focus DNA (7-Day Analytics)");
        LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        secLp.topMargin = dp(12);
        dnaBtn.setOnClickListener(v -> startActivity(new Intent(this, FocusDnaActivity.class)));
        root.addView(dnaBtn, secLp);

        Button settingsBtn = new Button(this);
        settingsBtn.setText("Settings & Privacy Badge");
        settingsBtn.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        root.addView(settingsBtn, secLp);

        Button stopBtn = new Button(this);
        stopBtn.setText("Stop Active Session");
        stopBtn.setOnClickListener(v -> {
            Intent stop = new Intent(this, SessionService.class);
            stop.setAction(SessionService.ACTION_STOP_SESSION);
            startService(stop);
            Toast.makeText(this, "Stopping live session...", Toast.LENGTH_SHORT).show();
        });
        root.addView(stopBtn, secLp);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void launchSessionFlow() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Camera permission required for focus tracking.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, OnboardingActivity.class));
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Overlay permission required for floating Focus Pill.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, OnboardingActivity.class));
            return;
        }
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)) {
            Toast.makeText(this, "No front camera found on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!FaceLandmarkerHelper.isModelAssetPresent(this)) {
            Toast.makeText(this, "Missing app/src/main/assets/face_landmarker.task model.", Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(this, GoalSetupActivity.class));
    }

    private void refreshDashboardStats() {
        dbExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            List<SessionEntity> sessions = db.sessionDao().getAllSessions();
            int avgFocus = 84;
            if (!sessions.isEmpty()) {
                float sum = 0f;
                for (SessionEntity s : sessions) sum += s.avgFocus;
                avgFocus = Math.round(sum / sessions.size());
            }
            int finalAvg = avgFocus;
            int count = sessions.size();
            boolean modelOk = FaceLandmarkerHelper.isModelAssetPresent(this);
            runOnUiThread(() -> {
                ringView.setScore(finalAvg, false);
                streakText.setText("Sessions: " + count + " · Avg Focus: " + finalAvg + "%");
                statusNote.setText(modelOk
                        ? "Offline MediaPipe model ready · Zero network permissions"
                        : "Place face_landmarker.task in app/src/main/assets/");
            });
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        dbExecutor.shutdown();
        super.onDestroy();
    }
}
