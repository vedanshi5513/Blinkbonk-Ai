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

import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.data.GoalEntity;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.util.SettingsStore;

import java.util.concurrent.Executors;

/**
 * Goal Setup screen: subject selection + target minutes picker.
 * Initializes 25/5 adaptive blocks in Room + DataStore and starts SessionService.
 */
public class GoalSetupActivity extends AppCompatActivity {

    private String selectedSubject = "Physics + Maths";
    private int targetMinutes = 120;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        TextView header = new TextView(this);
        header.setText("Study Goal Setup");
        header.setTextSize(22f);
        header.setTextColor(Color.parseColor("#0F172A"));
        header.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(header);

        TextView subjectLabel = new TextView(this);
        subjectLabel.setText("Selected Subject: " + selectedSubject);
        subjectLabel.setTextSize(15f);
        subjectLabel.setPadding(0, dp(16), 0, dp(8));
        root.addView(subjectLabel);

        String[] subjects = {"Physics + Maths", "Biology / NEET", "Coding & CS", "PDF Reading"};
        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.VERTICAL);
        for (String sub : subjects) {
            Button chip = new Button(this);
            chip.setText(sub);
            chip.setOnClickListener(v -> {
                selectedSubject = sub;
                subjectLabel.setText("Selected Subject: " + selectedSubject);
            });
            chipsRow.addView(chip);
        }
        root.addView(chipsRow);

        TextView hoursText = new TextView(this);
        hoursText.setText("Target: 120 mins (25/5 Adaptive Blocks)");
        hoursText.setTextSize(15f);
        hoursText.setPadding(0, dp(18), 0, dp(8));
        root.addView(hoursText);

        SeekBar slider = new SeekBar(this);
        slider.setMax(5); // 30 to 180 min in 30-min steps
        slider.setProgress(3);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                targetMinutes = (progress + 1) * 30;
                hoursText.setText("Target: " + targetMinutes + " mins (25/5 Adaptive Blocks)");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(slider);

        Button startSessionBtn = new Button(this);
        startSessionBtn.setText("Start Live Focus Session");
        startSessionBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        startSessionBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        lp.topMargin = dp(24);
        startSessionBtn.setOnClickListener(v -> startSession());
        root.addView(startSessionBtn, lp);

        setContentView(root);
    }

    private void startSession() {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase.getInstance(this).goalDao().insert(
                    new GoalEntity(selectedSubject, targetMinutes, System.currentTimeMillis())
            );
            SettingsStore.getInstance(this).savePlannerState(selectedSubject, targetMinutes, 0, 25, 5);
        });

        Intent svc = new Intent(this, SessionService.class);
        svc.setAction(SessionService.ACTION_START_SESSION);
        svc.putExtra(SessionService.EXTRA_SUBJECT, selectedSubject);
        svc.putExtra(SessionService.EXTRA_TARGET_MINUTES, targetMinutes);
        ContextCompat.startForegroundService(this, svc);

        Toast.makeText(this, "Stealth Focus Pill active! You can switch to YouTube or PDF.", Toast.LENGTH_LONG).show();
        finish();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
