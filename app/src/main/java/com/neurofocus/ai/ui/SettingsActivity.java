package com.neurofocus.ai.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.neurofocus.ai.R;
import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.util.SettingsStore;

import java.util.concurrent.Executors;

/**
 * Settings screen displaying the permanent On-Device Privacy Badge,
 * alert sensitivity slider, 5-second baseline recalibration, and full Room data wipe.
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        TextView badgeTitle = new TextView(this);
        badgeTitle.setText(R.string.privacy_badge_title);
        badgeTitle.setTextSize(18f);
        badgeTitle.setTextColor(Color.parseColor("#166534"));
        badgeTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(badgeTitle);

        TextView badgeBody = new TextView(this);
        badgeBody.setText(R.string.privacy_badge_body);
        badgeBody.setTextSize(14f);
        badgeBody.setTextColor(Color.parseColor("#334155"));
        badgeBody.setPadding(0, dp(6), 0, dp(20));
        root.addView(badgeBody);

        SettingsStore store = SettingsStore.getInstance(this);
        TextView sensLabel = new TextView(this);
        sensLabel.setText("Alert Sensitivity: " + String.format("%.1fx", store.getAlertSensitivity()));
        sensLabel.setTextSize(15f);
        root.addView(sensLabel);

        SeekBar sensBar = new SeekBar(this);
        sensBar.setMax(8); // 0.6 to 1.4
        sensBar.setProgress(Math.round((store.getAlertSensitivity() - 0.6f) * 10f));
        sensBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float s = 0.6f + (progress * 0.1f);
                sensLabel.setText("Alert Sensitivity: " + String.format("%.1fx", s));
                store.setAlertSensitivity(s);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sensBar);

        Button calibBtn = new Button(this);
        calibBtn.setText("Redo 5-Second Baseline Calibration");
        calibBtn.setOnClickListener(v -> {
            Intent svc = new Intent(this, SessionService.class);
            svc.setAction(SessionService.ACTION_START_SESSION);
            svc.putExtra(SessionService.EXTRA_CALIBRATE_ONLY, true);
            ContextCompat.startForegroundService(this, svc);
            Toast.makeText(this, "Look normally at screen for 5 seconds...", Toast.LENGTH_LONG).show();
        });
        root.addView(calibBtn);

        Button deleteBtn = new Button(this);
        deleteBtn.setText("Delete All Data");
        deleteBtn.setBackgroundColor(Color.parseColor("#DC2626"));
        deleteBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        delLp.topMargin = dp(20);
        deleteBtn.setOnClickListener(v -> Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            db.wipeAllData();
            int remaining = db.sessionDao().countSessions()
                    + db.sampleDao().countSamples()
                    + db.goalDao().countGoals();
            runOnUiThread(() -> Toast.makeText(
                    this,
                    "All Room data wiped (" + remaining + " rows remaining).",
                    Toast.LENGTH_LONG).show());
        }));
        root.addView(deleteBtn, delLp);

        setContentView(root);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
