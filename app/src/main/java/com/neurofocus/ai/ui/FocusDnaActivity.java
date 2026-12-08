package com.neurofocus.ai.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.data.SessionEntity;
import com.neurofocus.ai.ui.view.BarChartView;
import com.neurofocus.ai.util.ShareCardRenderer;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * 7-day Focus DNA analytics showing hour-wise average focus bar chart,
 * best study hour, average session length, streak, and demo seeder for testing.
 */
public class FocusDnaActivity extends AppCompatActivity {

    private TextView statsView;
    private BarChartView hourlyChart;
    private String bestHourStr = "08:00";
    private int overallAvgFocus = 85;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        TextView title = new TextView(this);
        title.setText("Focus DNA (Last 7 Days)");
        title.setTextSize(22f);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        statsView = new TextView(this);
        statsView.setTextSize(14f);
        statsView.setTextColor(Color.parseColor("#334155"));
        statsView.setPadding(0, dp(10), 0, dp(14));
        root.addView(statsView);

        hourlyChart = new BarChartView(this);
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(260));
        root.addView(hourlyChart, chartLp);

        Button seedBtn = new Button(this);
        seedBtn.setText("Seed 7-Day Sample Data");
        seedBtn.setOnClickListener(v -> Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase.getInstance(this).seedSevenDayDemoData();
            loadFocusDna();
        }));
        root.addView(seedBtn);

        Button shareBtn = new Button(this);
        shareBtn.setText("Share Focus DNA PNG Card");
        shareBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        shareBtn.setTextColor(Color.WHITE);
        shareBtn.setOnClickListener(v -> {
            try {
                Intent share = ShareCardRenderer.createShareIntent(this, "7-Day Focus DNA", overallAvgFocus, 60, bestHourStr, 7);
                startActivity(share);
            } catch (Exception e) {
                Toast.makeText(this, "Share failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(shareBtn);

        setContentView(root);
        loadFocusDna();
    }

    private void loadFocusDna() {
        Executors.newSingleThreadExecutor().execute(() -> {
            long sevenDaysAgo = System.currentTimeMillis() - (7L * 24L * 60L * 60L * 1000L);
            List<SessionEntity> sessions = AppDatabase.getInstance(this).sessionDao().getSessionsSince(sevenDaysAgo);

            float[] hourSum = new float[24];
            int[] hourCount = new int[24];
            long totalDurationMs = 0L;
            float totalFocus = 0f;

            Calendar cal = Calendar.getInstance();
            for (SessionEntity s : sessions) {
                cal.setTimeInMillis(s.startedAt);
                int h = cal.get(Calendar.HOUR_OF_DAY);
                hourSum[h] += s.avgFocus;
                hourCount[h]++;
                totalDurationMs += Math.max(60_000L, s.endedAt - s.startedAt);
                totalFocus += s.avgFocus;
            }

            int bestHour = -1;
            float bestVal = -1f;
            for (int h = 0; h < 24; h++) {
                if (hourCount[h] > 0) {
                    float avg = hourSum[h] / hourCount[h];
                    if (avg > bestVal) {
                        bestVal = avg;
                        bestHour = h;
                    }
                }
            }

            List<BarChartView.BarEntry> bars = new ArrayList<>();
            for (int h = 0; h < 24; h++) {
                if (hourCount[h] > 0) {
                    float avg = hourSum[h] / hourCount[h];
                    bars.add(new BarChartView.BarEntry(String.format(Locale.US, "%02dh", h), avg, h == bestHour));
                }
            }

            int avgLenMin = sessions.isEmpty() ? 0 : (int) ((totalDurationMs / sessions.size()) / 60000L);
            overallAvgFocus = sessions.isEmpty() ? 0 : Math.round(totalFocus / sessions.size());
            bestHourStr = bestHour >= 0 ? String.format(Locale.US, "%02d:00", bestHour) : "--";

            runOnUiThread(() -> {
                if (sessions.isEmpty()) {
                    statsView.setText("No 7-day history yet. Tap Seed 7-Day Sample Data or finish a session.");
                } else {
                    statsView.setText("Best Study Hour: " + bestHourStr
                            + " · Avg Session: " + avgLenMin + " min"
                            + " · Sessions: " + sessions.size()
                            + " · Avg Focus: " + overallAvgFocus + "%");
                }
                hourlyChart.setData(bars);
            });
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
