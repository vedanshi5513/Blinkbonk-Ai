package com.neurofocus.ai;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.data.SessionEntity;
import com.neurofocus.ai.session.SessionService;
import com.neurofocus.ai.ui.EyeYogaActivity;
import com.neurofocus.ai.ui.view.BarChartView;
import com.neurofocus.ai.ui.view.RingScoreView;
import com.neurofocus.ai.ui.view.TeddyBearClockView;
import com.neurofocus.ai.util.ShareCardRenderer;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main Blinkbonk AI screen matching the pastel lavender (#E8E0F5) design:
 * - Header: small teddy icon + "Blinkbonk" logo + "Pro" badge
 * - Center rounded card with purple circular ring, winking teddy holding a clock,
 *   "Great focus!", big bold "92%", "You're doing amazing!" (or "Show your face to start")
 * - 3 stat cards: Focus %, Sessions, Blink Rate (/min)
 * - Big purple rounded "Start Session" button
 * - Bottom navigation: Home, Stats, Settings
 */
public class MainActivity extends AppCompatActivity {

    private static final int TAB_HOME = 0;
    private static final int TAB_STATS = 1;
    private static final int TAB_SETTINGS = 2;

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    private int activeTab = TAB_HOME;
    private boolean sessionActive = false;
    private int liveFocusPct = 92;
    private int liveBlinkRate = 0;
    private int liveFaceCount = 1;
    private int totalSessions = 0;

    private FrameLayout contentContainer;
    private View homeView;
    private View statsView;
    private View settingsView;

    // Home views
    private RingScoreView heroRingView;
    private TeddyBearClockView heroBearView;
    private TextView heroHeadline;
    private TextView heroScoreText;
    private TextView heroSubtitle;
    private TextView statFocusVal;
    private TextView statSessionsVal;
    private TextView statBlinkVal;
    private TextView startSessionBtn;

    // Stats views
    private BarChartView statsBarChart;
    private TextView statsSummaryText;

    // Bottom nav views
    private TextView navHomeLabel;
    private TextView navStatsLabel;
    private TextView navSettingsLabel;
    private ImageView navHomeIcon;
    private ImageView navStatsIcon;
    private ImageView navSettingsIcon;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchBackgroundSessionService();
                } else {
                    Toast.makeText(this, "Camera permission is needed to detect eye blinks.", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> startCameraSessionFlow());

    private final BroadcastReceiver liveReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String err = intent.getStringExtra(SessionService.EXTRA_ERROR_MSG);
            if (err != null && !err.isEmpty()) {
                Toast.makeText(MainActivity.this, err, Toast.LENGTH_LONG).show();
                sessionActive = false;
                updateHomeUi();
                return;
            }
            sessionActive = intent.getBooleanExtra(SessionService.EXTRA_SESSION_ACTIVE, sessionActive);
            liveFocusPct = intent.getIntExtra(SessionService.EXTRA_FOCUS_PCT, liveFocusPct);
            liveBlinkRate = intent.getIntExtra(SessionService.EXTRA_BLINK_RATE, liveBlinkRate);
            liveFaceCount = intent.getIntExtra(SessionService.EXTRA_FACE_COUNT, liveFaceCount);
            updateHomeUi();
            if (!sessionActive) {
                refreshDatabaseStats();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildRootLayout();
        switchTab(TAB_HOME);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ContextCompat.registerReceiver(
                this,
                liveReceiver,
                new IntentFilter(SessionService.BROADCAST_LIVE_STATUS),
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
        refreshDatabaseStats();
    }

    @Override
    protected void onPause() {
        try {
            unregisterReceiver(liveReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onPause();
    }

    private void buildRootLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#E8E0F5"));

        // Top Header: Teddy icon + "Blinkbonk" + right "Pro" badge
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(18), dp(20), dp(10));

        TeddyBearClockView headerBear = new TeddyBearClockView(this);
        headerBear.setIconMode(true);
        LinearLayout.LayoutParams bearIconLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        header.addView(headerBear, bearIconLp);

        TextView logoText = new TextView(this);
        logoText.setText("Blinkbonk");
        logoText.setTextSize(22f);
        logoText.setTextColor(Color.parseColor("#2D1E4F"));
        logoText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        logoText.setPadding(dp(8), 0, 0, 0);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(logoText, logoLp);

        TextView proBadge = new TextView(this);
        proBadge.setText("Pro");
        proBadge.setTextSize(12f);
        proBadge.setTextColor(Color.parseColor("#6D28D9"));
        proBadge.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        proBadge.setPadding(dp(14), dp(5), dp(14), dp(5));
        GradientDrawable proBg = new GradientDrawable();
        proBg.setCornerRadius(dp(999));
        proBg.setColor(Color.parseColor("#DDD6FE"));
        proBadge.setBackground(proBg);
        header.addView(proBadge);

        root.addView(header);

        // Scrollable tab content container
        contentContainer = new FrameLayout(this);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        homeView = buildHomeTab();
        statsView = buildStatsTab();
        settingsView = buildSettingsTab();
        contentContainer.addView(homeView);
        contentContainer.addView(statsView);
        contentContainer.addView(settingsView);
        root.addView(contentContainer, contentLp);

        // Bottom Navigation Bar: Home, Stats, Settings
        root.addView(buildBottomNav());

        setContentView(root);
    }

    private View buildHomeTab() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(8), dp(20), dp(16));

        // Center Big Rounded Card
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCard.setPadding(dp(22), dp(24), dp(22), dp(24));
        heroCard.setElevation(dp(8));
        GradientDrawable heroBg = new GradientDrawable();
        heroBg.setCornerRadius(dp(30));
        heroBg.setColor(Color.WHITE);
        heroCard.setBackground(heroBg);

        // Circular purple progress ring surrounding cute winking teddy holding clock
        FrameLayout ringWrap = new FrameLayout(this);
        LinearLayout.LayoutParams ringWrapLp = new LinearLayout.LayoutParams(dp(206), dp(206));
        ringWrapLp.bottomMargin = dp(12);

        heroRingView = new RingScoreView(this);
        heroRingView.setRingOnly(true);
        heroRingView.setScore(92, false);
        ringWrap.addView(heroRingView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        heroBearView = new TeddyBearClockView(this);
        heroBearView.setWinking(true);
        FrameLayout.LayoutParams bearLp = new FrameLayout.LayoutParams(dp(146), dp(146));
        bearLp.gravity = Gravity.CENTER;
        ringWrap.addView(heroBearView, bearLp);

        heroCard.addView(ringWrap, ringWrapLp);

        heroHeadline = new TextView(this);
        heroHeadline.setText("Great focus!");
        heroHeadline.setTextSize(18f);
        heroHeadline.setTextColor(Color.parseColor("#6D28D9"));
        heroHeadline.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroHeadline.setGravity(Gravity.CENTER);
        heroCard.addView(heroHeadline);

        heroScoreText = new TextView(this);
        heroScoreText.setText("92%");
        heroScoreText.setTextSize(46f);
        heroScoreText.setTextColor(Color.parseColor("#2D1E4F"));
        heroScoreText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroScoreText.setGravity(Gravity.CENTER);
        heroScoreText.setPadding(0, dp(2), 0, dp(2));
        heroCard.addView(heroScoreText);

        heroSubtitle = new TextView(this);
        heroSubtitle.setText("You're doing amazing!");
        heroSubtitle.setTextSize(14f);
        heroSubtitle.setTextColor(Color.parseColor("#6B5B8A"));
        heroSubtitle.setGravity(Gravity.CENTER);
        heroCard.addView(heroSubtitle);

        col.addView(heroCard);

        // 3 Small Stat Cards: Focus 92%, Sessions 0, Blink Rate 0/min
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(16);

        statFocusVal = addSmallStatCard(statsRow, "Focus", "92%", 0);
        statSessionsVal = addSmallStatCard(statsRow, "Sessions", "0", dp(10));
        statBlinkVal = addSmallStatCard(statsRow, "Blink Rate", "0/min", dp(10));

        col.addView(statsRow, rowLp);

        // Big Purple Rounded Start Session Button
        startSessionBtn = new TextView(this);
        startSessionBtn.setText("Start Session");
        startSessionBtn.setTextSize(16f);
        startSessionBtn.setTextColor(Color.WHITE);
        startSessionBtn.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        startSessionBtn.setGravity(Gravity.CENTER);
        startSessionBtn.setElevation(dp(6));
        GradientDrawable btnBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#6D28D9")}
        );
        btnBg.setCornerRadius(dp(999));
        startSessionBtn.setBackground(btnBg);
        startSessionBtn.setOnClickListener(v -> toggleSession());

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        btnLp.topMargin = dp(18);
        col.addView(startSessionBtn, btnLp);

        scroll.addView(col);
        return scroll;
    }

    private TextView addSmallStatCard(LinearLayout row, String label, String initialValue, int leftMarginPx) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10), dp(14), dp(10), dp(14));
        card.setElevation(dp(4));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(Color.WHITE);
        card.setBackground(bg);

        TextView valView = new TextView(this);
        valView.setText(initialValue);
        valView.setTextSize(17f);
        valView.setTextColor(Color.parseColor("#2D1E4F"));
        valView.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        valView.setGravity(Gravity.CENTER);
        card.addView(valView);

        TextView lblView = new TextView(this);
        lblView.setText(label);
        lblView.setTextSize(12f);
        lblView.setTextColor(Color.parseColor("#6B5B8A"));
        lblView.setGravity(Gravity.CENTER);
        lblView.setPadding(0, dp(3), 0, 0);
        card.addView(lblView);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = leftMarginPx;
        row.addView(card, lp);
        return valView;
    }

    private View buildStatsTab() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(10), dp(20), dp(20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setElevation(dp(6));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(28));
        cardBg.setColor(Color.WHITE);
        card.setBackground(cardBg);

        TextView title = new TextView(this);
        title.setText("Focus Stats");
        title.setTextSize(20f);
        title.setTextColor(Color.parseColor("#2D1E4F"));
        title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        card.addView(title);

        statsSummaryText = new TextView(this);
        statsSummaryText.setText("Complete a session to see your hourly focus chart.");
        statsSummaryText.setTextSize(13f);
        statsSummaryText.setTextColor(Color.parseColor("#6B5B8A"));
        statsSummaryText.setPadding(0, dp(6), 0, dp(14));
        card.addView(statsSummaryText);

        statsBarChart = new BarChartView(this);
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(220));
        card.addView(statsBarChart, chartLp);

        TextView shareBtn = createRoundedButton("Share Focus Card", "#7C3AED", Color.WHITE);
        shareBtn.setOnClickListener(v -> shareSummaryCard());
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        bLp.topMargin = dp(16);
        card.addView(shareBtn, bLp);

        TextView seedBtn = createRoundedButton("Load Sample Week", "#EDE9FE", Color.parseColor("#6D28D9"));
        seedBtn.setOnClickListener(v -> dbExecutor.execute(() -> {
            AppDatabase.getInstance(this).seedSevenDayDemoData();
            refreshDatabaseStats();
        }));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        sLp.topMargin = dp(10);
        card.addView(seedBtn, sLp);

        col.addView(card);
        scroll.addView(col);
        return scroll;
    }

    private View buildSettingsTab() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(10), dp(20), dp(20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(22), dp(20), dp(22));
        card.setElevation(dp(6));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(28));
        cardBg.setColor(Color.WHITE);
        card.setBackground(cardBg);

        TextView title = new TextView(this);
        title.setText("Privacy & Settings");
        title.setTextSize(20f);
        title.setTextColor(Color.parseColor("#2D1E4F"));
        title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText("100% On-Device with Google ML Kit Face Detection. Camera frames stay in RAM and are never saved or uploaded.");
        desc.setTextSize(14f);
        desc.setTextColor(Color.parseColor("#6B5B8A"));
        desc.setPadding(0, dp(8), 0, dp(18));
        card.addView(desc);

        TextView yogaBtn = createRoundedButton("20-Second Eye Break", "#EDE9FE", Color.parseColor("#6D28D9"));
        yogaBtn.setOnClickListener(v -> startActivity(new Intent(this, EyeYogaActivity.class)));
        LinearLayout.LayoutParams yLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        card.addView(yogaBtn, yLp);

        TextView deleteBtn = createRoundedButton("Delete All Data", "#DC2626", Color.WHITE);
        deleteBtn.setOnClickListener(v -> dbExecutor.execute(() -> {
            AppDatabase.getInstance(this).wipeAllData();
            refreshDatabaseStats();
            runOnUiThread(() -> Toast.makeText(this, "All local data deleted.", Toast.LENGTH_SHORT).show());
        }));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        dLp.topMargin = dp(12);
        card.addView(deleteBtn, dLp);

        col.addView(card);
        scroll.addView(col);
        return scroll;
    }

    private TextView createRoundedButton(String label, String bgHex, int textColor) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextSize(15f);
        btn.setTextColor(textColor);
        btn.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        btn.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        bg.setColor(Color.parseColor(bgHex));
        btn.setBackground(bg);
        return btn;
    }

    private View buildBottomNav() {
        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.HORIZONTAL);
        navWrap.setBackgroundColor(Color.WHITE);
        navWrap.setElevation(dp(10));
        navWrap.setPadding(dp(12), dp(8), dp(12), dp(10));

        LinearLayout homeItem = createNavItem(R.drawable.ic_nav_home, "Home", () -> switchTab(TAB_HOME));
        navHomeIcon = (ImageView) homeItem.getChildAt(0);
        navHomeLabel = (TextView) homeItem.getChildAt(1);

        LinearLayout statsItem = createNavItem(R.drawable.ic_nav_stats, "Stats", () -> switchTab(TAB_STATS));
        navStatsIcon = (ImageView) statsItem.getChildAt(0);
        navStatsLabel = (TextView) statsItem.getChildAt(1);

        LinearLayout settingsItem = createNavItem(R.drawable.ic_nav_settings, "Settings", () -> switchTab(TAB_SETTINGS));
        navSettingsIcon = (ImageView) settingsItem.getChildAt(0);
        navSettingsLabel = (TextView) settingsItem.getChildAt(1);

        navWrap.addView(homeItem);
        navWrap.addView(statsItem);
        navWrap.addView(settingsItem);
        return navWrap;
    }

    private LinearLayout createNavItem(int iconRes, String label, Runnable onClick) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(8), dp(4), dp(8), dp(4));
        item.setOnClickListener(v -> onClick.run());

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(24), dp(24));
        item.addView(icon, iLp);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setPadding(0, dp(3), 0, 0);
        item.addView(tv);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        item.setLayoutParams(lp);
        return item;
    }

    private void switchTab(int tab) {
        activeTab = tab;
        homeView.setVisibility(tab == TAB_HOME ? View.VISIBLE : View.GONE);
        statsView.setVisibility(tab == TAB_STATS ? View.VISIBLE : View.GONE);
        settingsView.setVisibility(tab == TAB_SETTINGS ? View.VISIBLE : View.GONE);

        int activeColor = Color.parseColor("#7C3AED");
        int idleColor = Color.parseColor("#94A3B8");

        navHomeIcon.setColorFilter(tab == TAB_HOME ? activeColor : idleColor);
        navHomeLabel.setTextColor(tab == TAB_HOME ? activeColor : idleColor);

        navStatsIcon.setColorFilter(tab == TAB_STATS ? activeColor : idleColor);
        navStatsLabel.setTextColor(tab == TAB_STATS ? activeColor : idleColor);

        navSettingsIcon.setColorFilter(tab == TAB_SETTINGS ? activeColor : idleColor);
        navSettingsLabel.setTextColor(tab == TAB_SETTINGS ? activeColor : idleColor);
    }

    private void toggleSession() {
        if (sessionActive) {
            Intent stop = new Intent(this, SessionService.class);
            stop.setAction(SessionService.ACTION_STOP_SESSION);
            startService(stop);
            sessionActive = false;
            updateHomeUi();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        startCameraSessionFlow();
    }

    private void startCameraSessionFlow() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)) {
            Toast.makeText(this, "No front camera found on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }
        launchBackgroundSessionService();
    }

    private void launchBackgroundSessionService() {
        Intent svc = new Intent(this, SessionService.class);
        svc.setAction(SessionService.ACTION_START_SESSION);
        svc.putExtra(SessionService.EXTRA_SUBJECT, "Focus Session");
        svc.putExtra(SessionService.EXTRA_TARGET_MINUTES, 25);
        ContextCompat.startForegroundService(this, svc);
        sessionActive = true;
        liveFaceCount = 0;
        updateHomeUi();
    }

    private void updateHomeUi() {
        if (heroRingView == null) return;

        if (sessionActive && liveFaceCount == 0) {
            heroHeadline.setText("Show your face to start");
            heroScoreText.setText(liveFocusPct + "%");
            heroSubtitle.setText("Camera is looking for your face...");
            heroBearView.setWinking(false);
        } else if (sessionActive) {
            heroHeadline.setText(liveFocusPct >= 75 ? "Great focus!" : "Stay focused!");
            heroScoreText.setText(liveFocusPct + "%");
            heroSubtitle.setText(liveFocusPct >= 75 ? "You're doing amazing!" : "Take slow blinks and relax.");
            heroBearView.setWinking(true);
        } else {
            heroHeadline.setText("Great focus!");
            heroScoreText.setText(liveFocusPct + "%");
            heroSubtitle.setText("You're doing amazing!");
            heroBearView.setWinking(true);
        }

        heroRingView.setScore(liveFocusPct, sessionActive && liveFaceCount == 0);
        statFocusVal.setText(liveFocusPct + "%");
        statSessionsVal.setText(String.valueOf(totalSessions));
        statBlinkVal.setText(liveBlinkRate + "/min");

        startSessionBtn.setText(sessionActive ? "Stop Session" : "Start Session");
    }

    private void refreshDatabaseStats() {
        dbExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            List<SessionEntity> sessions = db.sessionDao().getAllSessions();
            totalSessions = sessions.size();

            float[] hourSum = new float[24];
            int[] hourCount = new int[24];
            Calendar cal = Calendar.getInstance();
            float totalF = 0f;
            for (SessionEntity s : sessions) {
                cal.setTimeInMillis(s.startedAt);
                int h = cal.get(Calendar.HOUR_OF_DAY);
                hourSum[h] += s.avgFocus;
                hourCount[h]++;
                totalF += s.avgFocus;
            }

            int bestHour = -1;
            float bestVal = -1f;
            for (int h = 0; h < 24; h++) {
                if (hourCount[h] > 0 && (hourSum[h] / hourCount[h]) > bestVal) {
                    bestVal = hourSum[h] / hourCount[h];
                    bestHour = h;
                }
            }

            List<BarChartView.BarEntry> bars = new ArrayList<>();
            for (int h = 0; h < 24; h++) {
                if (hourCount[h] > 0) {
                    bars.add(new BarChartView.BarEntry(
                            String.format(Locale.US, "%02dh", h),
                            hourSum[h] / hourCount[h],
                            h == bestHour
                    ));
                }
            }

            if (!sessionActive && !sessions.isEmpty()) {
                liveFocusPct = Math.round(totalF / sessions.size());
            } else if (!sessionActive) {
                liveFocusPct = 92;
                liveBlinkRate = 0;
            }

            final int avgAll = sessions.isEmpty() ? 92 : Math.round(totalF / sessions.size());
            final String bestHourStr = bestHour >= 0 ? String.format(Locale.US, "%02d:00", bestHour) : "--";

            runOnUiThread(() -> {
                updateHomeUi();
                statsBarChart.setData(bars);
                statsSummaryText.setText(sessions.isEmpty()
                        ? "Complete a session to see your hourly focus chart."
                        : "Sessions: " + sessions.size() + " · Avg Focus: " + avgAll + "% · Best Hour: " + bestHourStr);
            });
        });
    }

    private void shareSummaryCard() {
        try {
            Intent share = ShareCardRenderer.createShareIntent(
                    this, "Focus Session", liveFocusPct, 25, "09:00 AM", Math.max(1, totalSessions));
            startActivity(share);
        } catch (Exception e) {
            Toast.makeText(this, "Could not share card: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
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
