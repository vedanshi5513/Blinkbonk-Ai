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
import com.neurofocus.ai.data.SampleEntity;
import com.neurofocus.ai.data.SessionEntity;
import com.neurofocus.ai.ui.view.BarChartView;
import com.neurofocus.ai.util.ShareCardRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Post-session summary displaying Focus Score, duration, break count,
 * downsampled focus timeline chart, and 1080x1920 PNG Share button.
 */
public class SessionReportActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_ID = "session_id";

    private TextView summaryView;
    private BarChartView chartView;
    private SessionEntity loadedSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        TextView title = new TextView(this);
        title.setText("Session Report");
        title.setTextSize(22f);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        summaryView = new TextView(this);
        summaryView.setText("Loading report...");
        summaryView.setTextSize(15f);
        summaryView.setPadding(0, dp(12), 0, dp(16));
        root.addView(summaryView);

        chartView = new BarChartView(this);
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(240));
        root.addView(chartView, chartLp);

        Button shareBtn = new Button(this);
        shareBtn.setText("Share 1080x1920 Card (PNG)");
        shareBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        shareBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(20);
        shareBtn.setOnClickListener(v -> shareReportCard());
        root.addView(shareBtn, lp);

        setContentView(root);
        loadSession(getIntent().getLongExtra(EXTRA_SESSION_ID, -1L));
    }

    private void loadSession(long sessionId) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            SessionEntity s = sessionId > 0 ? db.sessionDao().getById(sessionId) : db.sessionDao().getLatestSession();
            List<SampleEntity> samples = s != null ? db.sampleDao().getForSession(s.id) : new ArrayList<>();

            List<BarChartView.BarEntry> bars = new ArrayList<>();
            int step = Math.max(1, samples.size() / 6);
            for (int i = 0; i < samples.size() && bars.size() < 6; i += step) {
                SampleEntity se = samples.get(i);
                bars.add(new BarChartView.BarEntry("#" + (bars.size() + 1), se.focusScore, se.focusScore >= 75f));
            }

            runOnUiThread(() -> {
                loadedSession = s;
                if (s == null) {
                    summaryView.setText("No session record available yet.");
                } else {
                    long mins = Math.max(1L, (s.endedAt - s.startedAt) / 60000L);
                    summaryView.setText("Subject: " + s.subject
                            + "\nAvg Focus: " + Math.round(s.avgFocus) + "%"
                            + "\nAvg Fatigue: " + Math.round(s.avgFatigue) + "%"
                            + "\nDuration: " + mins + " mins · Breaks: " + s.breaks);
                }
                chartView.setData(bars);
            });
        });
    }

    private void shareReportCard() {
        String subject = loadedSession != null ? loadedSession.subject : "Physics";
        int focus = loadedSession != null ? Math.round(loadedSession.avgFocus) : 85;
        int mins = loadedSession != null
                ? Math.max(1, (int) ((loadedSession.endedAt - loadedSession.startedAt) / 60000L))
                : 45;
        try {
            Intent share = ShareCardRenderer.createShareIntent(this, subject, focus, mins, "08:00 AM", 5);
            startActivity(share);
        } catch (Exception e) {
            Toast.makeText(this, "Could not generate share card: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
