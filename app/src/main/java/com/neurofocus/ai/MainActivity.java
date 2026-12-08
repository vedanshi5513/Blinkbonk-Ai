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
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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
import com.neurofocus.ai.ui.view.ConfettiOverlayView;
import com.neurofocus.ai.ui.view.RingScoreView;
import com.neurofocus.ai.ui.view.TeddyBearClockView;
import com.neurofocus.ai.util.SettingsStore;
import com.neurofocus.ai.util.ShareCardRenderer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Blinkbonk AI Dashboard (Dark Purple Premium Theme + Cute Teddy Bear):
 * 1. Green Privacy Badge: "100% Offline • No Video Saved • Local Processing"
 * 2. Stealth Floating Mode ("Start Floating" -> background pill "Focus 85% • Blinks 12/min")
 * 3. Cognitive Load ("Low/Medium/High") + Fatigue Warning
 * 4. Smart Activity ("Writing Notes...", >30s Distracted) + Multi-Face RED Guard
 * 5. AI Adaptive Study Goal Planner ("Physics - 3 Hours" + live progress bar + auto-shortened blocks)
 */
public class MainActivity extends AppCompatActivity {

    private static final int TAB_HOME = 0;
    private static final int TAB_STATS = 1;
    private static final int TAB_SETTINGS = 2;

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private SettingsStore settingsStore;

    private int activeTab = TAB_HOME;
    private String selectedMode = "STUDY";
    private boolean voiceMuted = false;

    // Goal Planner state
    private String goalSubject = "Physics";
    private int targetHours = 3;
    private int completedMinutes = 0;
    private int blockMinutes = 25;
    private int breakMinutes = 5;
    private boolean blockAdapted = false;

    // Live session metrics
    private boolean sessionActive = false;
    private boolean pendingFloatingLaunch = false;
    private int liveFocusPct = 92;
    private int liveBlinkRate = 0;
    private int liveElapsedSec = 0;
    private String liveStatusText = "Looking at screen...";
    private String liveEyeStrain = "Low";
    private String liveCogLoad = "Low";
    private boolean liveFatigueWarning = false;
    private boolean liveIntruderAlert = false;
    private String liveTeddyMood = "HAPPY";
    private String liveTeddyQuote = "Tap me! Ready to study & play!";
    private int gameXp = 0;
    private int coins = 50;
    private String ownedCostumes = "NONE";
    private String equippedCostume = "NONE";
    private int focusCombo = 1;
    private int totalSessions = 0;

    private FrameLayout contentContainer;
    private ConfettiOverlayView confettiView;
    private View homeView;
    private View statsView;
    private View settingsView;

    // Home views
    private TextView gameLevelText;
    private TextView gameComboText;
    private LinearLayout intruderBanner;
    private LinearLayout fatigueBanner;
    private TextView goalHeaderText;
    private TextView goalProgressLabel;
    private ProgressBar goalProgressBar;
    private TextView goalBlockBadge;
    private LinearLayout subjectChipsRow;
    private LinearLayout hoursChipsRow;
    private LinearLayout shopChipsRow;

    private TextView modeStudyBtn;
    private TextView modeScreenBtn;
    private TextView modeBreakBtn;

    private RingScoreView heroRingView;
    private TeddyBearClockView heroBearView;
    private TextView teddyBubbleText;
    private TextView heroStatusPill;
    private TextView heroHeadline;
    private TextView heroScoreText;
    private TextView heroSubtitle;
    private TextView heroStrainBadge;
    private TextView heroCogBadge;
    private TextView statFocusVal;
    private TextView statSessionsVal;
    private TextView statBlinkVal;
    private TextView startSessionBtn;
    private TextView startFloatingBtn;

    // Stats views
    private TextView streakValueText;
    private TextView badgePillText;
    private TextView dailyTotalFocusTimeText;
    private TextView dailyBestSessionText;
    private TextView goldenHoursText;
    private BarChartView statsBarChart;
    private LinearLayout historyListContainer;

    // Settings views
    private TextView voiceToggleBtn;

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
                    launchBackgroundSessionService(pendingFloatingLaunch);
                } else {
                    pendingFloatingLaunch = false;
                    Toast.makeText(this, "Camera permission is needed for Blinkbonk AI.", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> startCameraSessionFlow());

    private final ActivityResultLauncher<Intent> overlayPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), res -> {
                if (Settings.canDrawOverlays(this)) {
                    pendingFloatingLaunch = true;
                    toggleSessionInternal(true);
                } else {
                    pendingFloatingLaunch = false;
                    Toast.makeText(this, "Allow 'Display over other apps' to use Stealth Floating Mode.", Toast.LENGTH_LONG).show();
                }
            });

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
            liveElapsedSec = intent.getIntExtra(SessionService.EXTRA_ELAPSED_SEC, liveElapsedSec);
            liveFatigueWarning = intent.getBooleanExtra(SessionService.EXTRA_FATIGUE_WARNING, false);
            liveIntruderAlert = intent.getBooleanExtra(SessionService.EXTRA_INTRUDER_ALERT, false);
            blockMinutes = intent.getIntExtra(SessionService.EXTRA_BLOCK_MINUTES, blockMinutes);
            breakMinutes = intent.getIntExtra(SessionService.EXTRA_BREAK_MINUTES, breakMinutes);
            blockAdapted = intent.getBooleanExtra(SessionService.EXTRA_BLOCK_ADAPTED, blockAdapted);

            String sText = intent.getStringExtra(SessionService.EXTRA_STATUS_TEXT);
            if (sText != null && !sText.isEmpty()) liveStatusText = sText;
            String strain = intent.getStringExtra(SessionService.EXTRA_EYE_STRAIN);
            if (strain != null && !strain.isEmpty()) liveEyeStrain = strain;
            String cog = intent.getStringExtra(SessionService.EXTRA_COGNITIVE_LOAD);
            if (cog != null && !cog.isEmpty()) liveCogLoad = cog;

            String tMood = intent.getStringExtra(SessionService.EXTRA_TEDDY_MOOD);
            if (tMood != null && !tMood.isEmpty()) liveTeddyMood = tMood;
            String tQuote = intent.getStringExtra(SessionService.EXTRA_TEDDY_QUOTE);
            if (tQuote != null && !tQuote.isEmpty()) liveTeddyQuote = tQuote;

            if (sessionActive) {
                focusCombo = liveFocusPct > 85 ? Math.min(5, Math.max(2, liveElapsedSec / 20 + 1)) : 1;
            } else if ("PARTY".equals(liveTeddyMood)) {
                focusCombo = 1;
                if (confettiView != null) confettiView.burst();
                dbExecutor.execute(() -> {
                    int prevLevel = Math.max(1, (gameXp / 100) + 1);
                    gameXp = settingsStore.addGameXp(50);
                    coins = settingsStore.addCoins(25);
                    int nextLevel = Math.max(1, (gameXp / 100) + 1);
                    runOnUiThread(() -> {
                        if (nextLevel > prevLevel) {
                            liveTeddyQuote = "Level Up! Welcome to Level " + nextLevel + "!";
                            if (teddyBubbleText != null) teddyBubbleText.setText(liveTeddyQuote);
                            if (confettiView != null) confettiView.burst();
                        }
                        updateGameHudUi();
                    });
                });
            }

            updateHomeUi();
            if (!sessionActive) {
                refreshDatabaseStats();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settingsStore = SettingsStore.getInstance(this);
        selectedMode = settingsStore.getFocusMode();
        voiceMuted = settingsStore.isVoiceMuted();
        gameXp = settingsStore.getGameXp();
        coins = settingsStore.getCoins();
        ownedCostumes = settingsStore.getOwnedCostumes();
        equippedCostume = settingsStore.getEquippedCostume();

        SettingsStore.PlannerSnapshot snap = settingsStore.loadPlannerState();
        goalSubject = snap.subject != null && !snap.subject.isEmpty() ? snap.subject : "Physics";
        targetHours = Math.max(1, Math.min(6, Math.round(snap.targetMinutes / 60f)));
        completedMinutes = Math.max(0, snap.completedMinutes);
        blockMinutes = snap.blockMinutes;
        breakMinutes = snap.breakMinutes;

        buildRootLayout();
        if (heroBearView != null) {
            heroBearView.setCostumeById(equippedCostume);
        }
        switchTab(TAB_HOME);
        updateModeButtonsUi();
        updateGoalPlannerUi();
        updateTeddyShopUi();
        updateGameHudUi();
        updateVoiceToggleUi();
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
        GradientDrawable bgGrad = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#1A0B2E"), Color.parseColor("#0D081D")}
        );
        root.setBackground(bgGrad);

        // Top Header: teddy bear icon + "Blinkbonk" + "Pro"
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(14), dp(20), dp(6));

        TeddyBearClockView headerBear = new TeddyBearClockView(this);
        headerBear.setIconMode(true);
        header.addView(headerBear, new LinearLayout.LayoutParams(dp(34), dp(34)));

        TextView logoText = new TextView(this);
        logoText.setText("Blinkbonk");
        logoText.setTextSize(22f);
        logoText.setTextColor(Color.WHITE);
        logoText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        logoText.setPadding(dp(8), 0, 0, 0);
        header.addView(logoText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView proBadge = new TextView(this);
        proBadge.setText("Pro");
        proBadge.setTextSize(12f);
        proBadge.setTextColor(Color.parseColor("#E9D5FF"));
        proBadge.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        proBadge.setPadding(dp(14), dp(5), dp(14), dp(5));
        GradientDrawable proBg = new GradientDrawable();
        proBg.setCornerRadius(dp(999));
        proBg.setColor(Color.parseColor("#3B2870"));
        proBg.setStroke(dp(1), Color.parseColor("#8B5CF6"));
        proBadge.setBackground(proBg);
        header.addView(proBadge);

        root.addView(header);

        // Permanent Green Privacy Badge on Dashboard Top
        LinearLayout privacyWrap = new LinearLayout(this);
        privacyWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        privacyWrap.setPadding(dp(20), dp(2), dp(20), dp(6));

        TextView privacyBadge = new TextView(this);
        privacyBadge.setText("100% Offline • No Video Saved • Local Processing");
        privacyBadge.setTextSize(11f);
        privacyBadge.setTextColor(Color.parseColor("#6EE7B7"));
        privacyBadge.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        privacyBadge.setPadding(dp(12), dp(5), dp(12), dp(5));
        GradientDrawable pBg = new GradientDrawable();
        pBg.setCornerRadius(dp(999));
        pBg.setColor(Color.parseColor("#064E3B"));
        pBg.setStroke(dp(1), Color.parseColor("#10B981"));
        privacyBadge.setBackground(pBg);
        privacyWrap.addView(privacyBadge);
        root.addView(privacyWrap);

        contentContainer = new FrameLayout(this);
        homeView = buildHomeTab();
        statsView = buildStatsTab();
        settingsView = buildSettingsTab();
        contentContainer.addView(homeView);
        contentContainer.addView(statsView);
        contentContainer.addView(settingsView);
        root.addView(contentContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(buildBottomNav());

        FrameLayout outer = new FrameLayout(this);
        outer.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        confettiView = new ConfettiOverlayView(this);
        confettiView.setVisibility(View.GONE);
        outer.addView(confettiView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(outer);
    }

    private View buildHomeTab() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(4), dp(18), dp(20));

        // Multi-Face RED Privacy Alert Banner
        intruderBanner = new LinearLayout(this);
        intruderBanner.setOrientation(LinearLayout.VERTICAL);
        intruderBanner.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable redBg = new GradientDrawable();
        redBg.setCornerRadius(dp(18));
        redBg.setColor(Color.parseColor("#7F1D1D"));
        redBg.setStroke(dp(1), Color.parseColor("#EF4444"));
        intruderBanner.setBackground(redBg);
        TextView redTv = new TextView(this);
        redTv.setText("Someone behind you! Privacy Alert");
        redTv.setTextColor(Color.WHITE);
        redTv.setTextSize(13f);
        redTv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        redTv.setGravity(Gravity.CENTER);
        intruderBanner.addView(redTv);
        intruderBanner.setVisibility(View.GONE);
        LinearLayout.LayoutParams intLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        intLp.bottomMargin = dp(10);
        col.addView(intruderBanner, intLp);

        // Fatigue Warning Banner
        fatigueBanner = new LinearLayout(this);
        fatigueBanner.setOrientation(LinearLayout.VERTICAL);
        fatigueBanner.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable warnBg = new GradientDrawable();
        warnBg.setCornerRadius(dp(18));
        warnBg.setColor(Color.parseColor("#78350F"));
        warnBg.setStroke(dp(1), Color.parseColor("#F59E0B"));
        fatigueBanner.setBackground(warnBg);
        TextView warnTv = new TextView(this);
        warnTv.setText("Your eyes look tired! Drink some water!");
        warnTv.setTextColor(Color.parseColor("#FEF3C7"));
        warnTv.setTextSize(12f);
        warnTv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        warnTv.setGravity(Gravity.CENTER);
        fatigueBanner.addView(warnTv);
        fatigueBanner.setVisibility(View.GONE);
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fLp.bottomMargin = dp(10);
        col.addView(fatigueBanner, fLp);

        // Game HUD Bar (Level, XP, Focus Combo)
        LinearLayout hudRow = new LinearLayout(this);
        hudRow.setOrientation(LinearLayout.HORIZONTAL);
        hudRow.setGravity(Gravity.CENTER_VERTICAL);
        hudRow.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable hudBg = new GradientDrawable();
        hudBg.setCornerRadius(dp(18));
        hudBg.setColor(Color.parseColor("#241747"));
        hudBg.setStroke(dp(1), Color.parseColor("#4C3592"));
        hudRow.setBackground(hudBg);

        gameLevelText = new TextView(this);
        gameLevelText.setText("Lv 1 · 0 XP");
        gameLevelText.setTextColor(Color.parseColor("#FDE68A"));
        gameLevelText.setTextSize(12f);
        gameLevelText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        hudRow.addView(gameLevelText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        gameComboText = new TextView(this);
        gameComboText.setText("Combo 1x");
        gameComboText.setTextColor(Color.parseColor("#C4B5FD"));
        gameComboText.setTextSize(12f);
        gameComboText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        hudRow.addView(gameComboText);

        LinearLayout.LayoutParams hudLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hudLp.bottomMargin = dp(10);
        col.addView(hudRow, hudLp);

        // 3 Mode Pills: Study, Screen, Break
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable modeWrapBg = new GradientDrawable();
        modeWrapBg.setCornerRadius(dp(999));
        modeWrapBg.setColor(Color.parseColor("#1B1236"));
        modeWrapBg.setStroke(dp(1), Color.parseColor("#33245E"));
        modeRow.setBackground(modeWrapBg);

        modeStudyBtn = createModePill("Study Mode", () -> selectMode("STUDY"));
        modeScreenBtn = createModePill("Screen Mode", () -> selectMode("SCREEN"));
        modeBreakBtn = createModePill("Break Mode", () -> selectMode("BREAK"));
        modeRow.addView(modeStudyBtn);
        modeRow.addView(modeScreenBtn);
        modeRow.addView(modeBreakBtn);

        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        modeLp.bottomMargin = dp(12);
        col.addView(modeRow, modeLp);

        // Center Big Dark Purple Card with Glowing Ring & Cute Live Teddy Bear
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCard.setPadding(dp(18), dp(14), dp(18), dp(18));
        heroCard.setElevation(dp(8));
        GradientDrawable heroBg = new GradientDrawable();
        heroBg.setCornerRadius(dp(28));
        heroBg.setColor(Color.parseColor("#1B1236"));
        heroBg.setStroke(dp(1), Color.parseColor("#33245E"));
        heroCard.setBackground(heroBg);

        // Cute Teddy Speech Bubble
        teddyBubbleText = new TextView(this);
        teddyBubbleText.setText(liveTeddyQuote);
        teddyBubbleText.setTextSize(13f);
        teddyBubbleText.setTextColor(Color.WHITE);
        teddyBubbleText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        teddyBubbleText.setGravity(Gravity.CENTER);
        teddyBubbleText.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable bubBg = new GradientDrawable();
        bubBg.setCornerRadius(dp(18));
        bubBg.setColor(Color.parseColor("#3B2870"));
        bubBg.setStroke(dp(1), Color.parseColor("#A855F7"));
        teddyBubbleText.setBackground(bubBg);
        LinearLayout.LayoutParams bubLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bubLp.bottomMargin = dp(8);
        heroCard.addView(teddyBubbleText, bubLp);

        heroStatusPill = new TextView(this);
        heroStatusPill.setText("Looking at screen...");
        heroStatusPill.setTextSize(11f);
        heroStatusPill.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroStatusPill.setPadding(dp(12), dp(4), dp(12), dp(4));
        heroStatusPill.setTextColor(Color.parseColor("#C4B5FD"));
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setCornerRadius(dp(999));
        statusBg.setColor(Color.parseColor("#2E2057"));
        heroStatusPill.setBackground(statusBg);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.bottomMargin = dp(8);
        heroCard.addView(heroStatusPill, stLp);

        FrameLayout ringWrap = new FrameLayout(this);
        LinearLayout.LayoutParams ringWrapLp = new LinearLayout.LayoutParams(dp(184), dp(184));
        ringWrapLp.bottomMargin = dp(6);

        heroRingView = new RingScoreView(this);
        heroRingView.setRingOnly(true);
        heroRingView.setScore(92, false);
        ringWrap.addView(heroRingView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        heroBearView = new TeddyBearClockView(this);
        heroBearView.setWinking(true);
        heroBearView.setOnClickListener(v -> {
            heroBearView.triggerTapReaction();
            dbExecutor.execute(() -> {
                int prevLevel = Math.max(1, (gameXp / 100) + 1);
                gameXp = settingsStore.addGameXp(5);
                coins = settingsStore.addCoins(2);
                int nextLevel = Math.max(1, (gameXp / 100) + 1);
                runOnUiThread(() -> {
                    if (nextLevel > prevLevel) {
                        liveTeddyQuote = "Level Up! Welcome to Level " + nextLevel + "!";
                        if (confettiView != null) confettiView.burst();
                    } else {
                        liveTeddyQuote = "Hehe! High-five! +5 XP & +2 Coins!";
                    }
                    updateGameHudUi();
                    if (teddyBubbleText != null) teddyBubbleText.setText(liveTeddyQuote);
                });
            });
        });
        FrameLayout.LayoutParams bearLp = new FrameLayout.LayoutParams(dp(134), dp(134));
        bearLp.gravity = Gravity.CENTER;
        ringWrap.addView(heroBearView, bearLp);

        heroCard.addView(ringWrap, ringWrapLp);

        heroHeadline = new TextView(this);
        heroHeadline.setText("Great focus!");
        heroHeadline.setTextSize(16f);
        heroHeadline.setTextColor(Color.parseColor("#C4B5FD"));
        heroHeadline.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroHeadline.setGravity(Gravity.CENTER);
        heroCard.addView(heroHeadline);

        heroScoreText = new TextView(this);
        heroScoreText.setText("92%");
        heroScoreText.setTextSize(42f);
        heroScoreText.setTextColor(Color.WHITE);
        heroScoreText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroScoreText.setGravity(Gravity.CENTER);
        heroCard.addView(heroScoreText);

        heroSubtitle = new TextView(this);
        heroSubtitle.setText("You're doing amazing!");
        heroSubtitle.setTextSize(12f);
        heroSubtitle.setTextColor(Color.parseColor("#94A3B8"));
        heroSubtitle.setGravity(Gravity.CENTER);
        heroCard.addView(heroSubtitle);

        // Eye Strain & Cognitive Load Meters Row
        LinearLayout metersRow = new LinearLayout(this);
        metersRow.setOrientation(LinearLayout.HORIZONTAL);
        metersRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(10);

        heroStrainBadge = new TextView(this);
        heroStrainBadge.setText("Eye Strain: Low");
        heroStrainBadge.setTextSize(11f);
        heroStrainBadge.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroStrainBadge.setPadding(dp(11), dp(5), dp(11), dp(5));

        heroCogBadge = new TextView(this);
        heroCogBadge.setText("Cognitive Load: Low");
        heroCogBadge.setTextSize(11f);
        heroCogBadge.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        heroCogBadge.setPadding(dp(11), dp(5), dp(11), dp(5));

        metersRow.addView(heroStrainBadge);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.leftMargin = dp(8);
        metersRow.addView(heroCogBadge, cLp);
        heroCard.addView(metersRow, mLp);

        col.addView(heroCard);

        // 3 Stat Cards
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(12);

        statFocusVal = addSmallStatCard(statsRow, "Focus", "92%", 0);
        statSessionsVal = addSmallStatCard(statsRow, "Sessions", "0", dp(10));
        statBlinkVal = addSmallStatCard(statsRow, "Blink Rate", "0/min", dp(10));
        col.addView(statsRow, rowLp);

        // AI Adaptive Study Goal Planner Card
        col.addView(buildGoalPlannerCard());

        // Teddy Shop Card (Sunglasses / Crown / Hoodie costumes with coins)
        col.addView(buildTeddyShopCard());

        // Dual Action CTA Row: Start Session + Start Floating
        LinearLayout ctaRow = new LinearLayout(this);
        ctaRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ctaLp.topMargin = dp(12);

        startSessionBtn = new TextView(this);
        startSessionBtn.setText("Start Session");
        startSessionBtn.setTextSize(15f);
        startSessionBtn.setTextColor(Color.WHITE);
        startSessionBtn.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        startSessionBtn.setGravity(Gravity.CENTER);
        GradientDrawable btnBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#6D28D9")}
        );
        btnBg.setCornerRadius(dp(999));
        startSessionBtn.setBackground(btnBg);
        startSessionBtn.setOnClickListener(v -> toggleSessionInternal(false));

        startFloatingBtn = new TextView(this);
        startFloatingBtn.setText("Start Floating");
        startFloatingBtn.setTextSize(14f);
        startFloatingBtn.setTextColor(Color.parseColor("#E9D5FF"));
        startFloatingBtn.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        startFloatingBtn.setGravity(Gravity.CENTER);
        GradientDrawable flBg = new GradientDrawable();
        flBg.setCornerRadius(dp(999));
        flBg.setColor(Color.parseColor("#251948"));
        flBg.setStroke(dp(1), Color.parseColor("#8B5CF6"));
        startFloatingBtn.setBackground(flBg);
        startFloatingBtn.setOnClickListener(v -> launchStealthFloatingMode());

        ctaRow.addView(startSessionBtn, new LinearLayout.LayoutParams(0, dp(52), 1.1f));
        LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        flLp.leftMargin = dp(10);
        ctaRow.addView(startFloatingBtn, flLp);
        col.addView(ctaRow, ctaLp);

        scroll.addView(col);
        return scroll;
    }

    private View buildGoalPlannerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setColor(Color.parseColor("#1B1236"));
        bg.setStroke(dp(1), Color.parseColor("#33245E"));
        card.setBackground(bg);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        goalHeaderText = new TextView(this);
        goalHeaderText.setText("Study Goal: Physics - 3 Hours");
        goalHeaderText.setTextColor(Color.WHITE);
        goalHeaderText.setTextSize(14f);
        goalHeaderText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        topRow.addView(goalHeaderText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        goalProgressLabel = new TextView(this);
        goalProgressLabel.setText("0.0 / 3.0 Hours done");
        goalProgressLabel.setTextColor(Color.parseColor("#C4B5FD"));
        goalProgressLabel.setTextSize(12f);
        goalProgressLabel.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        topRow.addView(goalProgressLabel);
        card.addView(topRow);

        goalProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        goalProgressBar.setMax(100);
        goalProgressBar.setProgress(0);
        goalProgressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#8B5CF6")));
        goalProgressBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#2E2057")));
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(8));
        pbLp.topMargin = dp(8);
        pbLp.bottomMargin = dp(8);
        card.addView(goalProgressBar, pbLp);

        goalBlockBadge = new TextView(this);
        goalBlockBadge.setText("Adaptive Block: 25m focus / 5m rest");
        goalBlockBadge.setTextColor(Color.parseColor("#A78BFA"));
        goalBlockBadge.setTextSize(11f);
        card.addView(goalBlockBadge);

        // Subject selector chips
        subjectChipsRow = new LinearLayout(this);
        subjectChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(8);
        String[] subjects = {"Physics", "Maths", "Coding", "Reading"};
        for (int i = 0; i < subjects.length; i++) {
            final String sub = subjects[i];
            TextView chip = createPlannerChip(sub, () -> {
                goalSubject = sub;
                saveGoalPlanner();
                updateGoalPlannerUi();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(6);
            subjectChipsRow.addView(chip, lp);
        }
        card.addView(subjectChipsRow, sLp);

        // Target hours chips
        hoursChipsRow = new LinearLayout(this);
        hoursChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(6);
        int[] hours = {1, 2, 3, 4};
        for (int i = 0; i < hours.length; i++) {
            final int hrs = hours[i];
            TextView chip = createPlannerChip(hrs + "h", () -> {
                targetHours = hrs;
                saveGoalPlanner();
                updateGoalPlannerUi();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(6);
            hoursChipsRow.addView(chip, lp);
        }
        card.addView(hoursChipsRow, hLp);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(12);
        card.setLayoutParams(cardLp);
        return card;
    }

    private View buildTeddyShopCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setColor(Color.parseColor("#1B1236"));
        bg.setStroke(dp(1), Color.parseColor("#33245E"));
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("Teddy Shop · Dress Up Blinkbonk");
        title.setTextColor(Color.WHITE);
        title.setTextSize(13f);
        title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        card.addView(title);

        shopChipsRow = new LinearLayout(this);
        shopChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(8);

        String[][] catalog = {
                {"SUNGLASSES", "Sunglasses", "30"},
                {"CROWN", "Crown", "50"},
                {"HOODIE", "Hoodie", "40"}
        };

        for (int i = 0; i < catalog.length; i++) {
            final String id = catalog[i][0];
            final String name = catalog[i][1];
            final int price = Integer.parseInt(catalog[i][2]);
            TextView chip = createPlannerChip(name + " · " + price + "c", () -> handleShopClick(id, name, price));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(6);
            shopChipsRow.addView(chip, lp);
        }
        card.addView(shopChipsRow, rowLp);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(12);
        card.setLayoutParams(cardLp);
        return card;
    }

    private void handleShopClick(String id, String name, int price) {
        if (ownedCostumes != null && ownedCostumes.contains(id)) {
            equippedCostume = id.equals(equippedCostume) ? "NONE" : id;
            dbExecutor.execute(() -> settingsStore.setEquippedCostume(equippedCostume));
            if (heroBearView != null) heroBearView.setCostumeById(equippedCostume);
            updateTeddyShopUi();
            return;
        }
        if (coins < price) {
            Toast.makeText(this, "Need " + price + " coins! Earn coins by focusing.", Toast.LENGTH_SHORT).show();
            return;
        }
        dbExecutor.execute(() -> {
            coins = settingsStore.addCoins(-price);
            settingsStore.unlockCostume(id);
            settingsStore.setEquippedCostume(id);
            ownedCostumes = settingsStore.getOwnedCostumes();
            equippedCostume = id;
            runOnUiThread(() -> {
                if (heroBearView != null) heroBearView.setCostumeById(equippedCostume);
                updateTeddyShopUi();
                updateGameHudUi();
                Toast.makeText(this, "Unlocked " + name + "!", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void updateTeddyShopUi() {
        if (shopChipsRow == null) return;
        String[][] catalog = {
                {"SUNGLASSES", "Sunglasses", "30"},
                {"CROWN", "Crown", "50"},
                {"HOODIE", "Hoodie", "40"}
        };
        for (int i = 0; i < shopChipsRow.getChildCount() && i < catalog.length; i++) {
            String id = catalog[i][0];
            String name = catalog[i][1];
            String price = catalog[i][2];
            TextView tv = (TextView) shopChipsRow.getChildAt(i);
            boolean owned = ownedCostumes != null && ownedCostumes.contains(id);
            boolean equipped = id.equals(equippedCostume);
            if (equipped) {
                tv.setText(name + " ✓");
            } else if (owned) {
                tv.setText("Wear " + name);
            } else {
                tv.setText(name + " · " + price + "c");
            }
            stylePlannerChip(tv, equipped);
        }
    }

    private TextView createPlannerChip(String text, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(4), dp(6), dp(4), dp(6));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private void saveGoalPlanner() {
        settingsStore.savePlannerState(goalSubject, targetHours * 60, completedMinutes, blockMinutes, breakMinutes);
    }

    private void updateGoalPlannerUi() {
        if (goalHeaderText == null) return;
        goalHeaderText.setText("Goal: " + goalSubject + " - " + targetHours + (targetHours == 1 ? " Hour" : " Hours"));
        float doneHrs = (completedMinutes + (sessionActive ? liveElapsedSec / 60f : 0f)) / 60f;
        goalProgressLabel.setText(String.format(Locale.US, "%.1f / %.1f Hours done", doneHrs, (float) targetHours));
        int pct = Math.min(100, Math.round((doneHrs / Math.max(1f, targetHours)) * 100f));
        goalProgressBar.setProgress(pct);

        if (blockAdapted) {
            goalBlockBadge.setText("AI adapted: " + blockMinutes + "m focus / " + breakMinutes + "m rest (eyes tired)");
            goalBlockBadge.setTextColor(Color.parseColor("#FBBF24"));
        } else {
            goalBlockBadge.setText("Adaptive Block: " + blockMinutes + "m focus / " + breakMinutes + "m rest");
            goalBlockBadge.setTextColor(Color.parseColor("#A78BFA"));
        }

        String[] subjects = {"Physics", "Maths", "Coding", "Reading"};
        for (int i = 0; i < subjectChipsRow.getChildCount(); i++) {
            TextView tv = (TextView) subjectChipsRow.getChildAt(i);
            stylePlannerChip(tv, subjects[i].equals(goalSubject));
        }
        int[] hours = {1, 2, 3, 4};
        for (int i = 0; i < hoursChipsRow.getChildCount(); i++) {
            TextView tv = (TextView) hoursChipsRow.getChildAt(i);
            stylePlannerChip(tv, hours[i] == targetHours);
        }
    }

    private void stylePlannerChip(TextView tv, boolean active) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        bg.setColor(Color.parseColor(active ? "#7C3AED" : "#251948"));
        tv.setBackground(bg);
        tv.setTextColor(Color.parseColor(active ? "#FFFFFF" : "#C4B5FD"));
    }

    private TextView createModePill(String label, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(6), dp(9), dp(6), dp(9));
        tv.setOnClickListener(v -> onClick.run());
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    private void selectMode(String mode) {
        selectedMode = mode;
        settingsStore.setFocusMode(mode);
        updateModeButtonsUi();

        if (sessionActive) {
            Intent m = new Intent(this, SessionService.class);
            m.setAction(SessionService.ACTION_SET_MODE);
            m.putExtra(SessionService.EXTRA_MODE, mode);
            startService(m);
        } else {
            liveStatusText = "BREAK".equals(mode) ? "Taking a break..." : "Looking at screen...";
            updateHomeUi();
        }
    }

    private void updateModeButtonsUi() {
        applyModeStyle(modeStudyBtn, "STUDY".equals(selectedMode));
        applyModeStyle(modeScreenBtn, "SCREEN".equals(selectedMode));
        applyModeStyle(modeBreakBtn, "BREAK".equals(selectedMode));
    }

    private void applyModeStyle(TextView btn, boolean active) {
        if (btn == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        bg.setColor(active ? Color.parseColor("#7C3AED") : Color.TRANSPARENT);
        btn.setBackground(bg);
        btn.setTextColor(Color.parseColor(active ? "#FFFFFF" : "#A78BFA"));
    }

    private TextView addSmallStatCard(LinearLayout row, String label, String initialValue, int leftMarginPx) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(Color.parseColor("#1B1236"));
        bg.setStroke(dp(1), Color.parseColor("#33245E"));
        card.setBackground(bg);

        TextView valView = new TextView(this);
        valView.setText(initialValue);
        valView.setTextSize(17f);
        valView.setTextColor(Color.WHITE);
        valView.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        valView.setGravity(Gravity.CENTER);
        card.addView(valView);

        TextView lblView = new TextView(this);
        lblView.setText(label);
        lblView.setTextSize(11f);
        lblView.setTextColor(Color.parseColor("#C4B5FD"));
        lblView.setGravity(Gravity.CENTER);
        lblView.setPadding(0, dp(2), 0, 0);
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
        col.setPadding(dp(18), dp(6), dp(18), dp(24));

        // 1. Streak & Badges Card
        LinearLayout streakCard = new LinearLayout(this);
        streakCard.setOrientation(LinearLayout.HORIZONTAL);
        streakCard.setGravity(Gravity.CENTER_VERTICAL);
        streakCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable sBg = new GradientDrawable();
        sBg.setCornerRadius(dp(24));
        sBg.setColor(Color.parseColor("#1B1236"));
        sBg.setStroke(dp(1), Color.parseColor("#33245E"));
        streakCard.setBackground(sBg);

        LinearLayout streakLeft = new LinearLayout(this);
        streakLeft.setOrientation(LinearLayout.VERTICAL);
        streakLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView streakLbl = new TextView(this);
        streakLbl.setText("Daily Streak");
        streakLbl.setTextSize(12f);
        streakLbl.setTextColor(Color.parseColor("#C4B5FD"));
        streakLeft.addView(streakLbl);

        streakValueText = new TextView(this);
        streakValueText.setText("0 Days");
        streakValueText.setTextSize(20f);
        streakValueText.setTextColor(Color.WHITE);
        streakValueText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        streakLeft.addView(streakValueText);
        streakCard.addView(streakLeft);

        badgePillText = new TextView(this);
        badgePillText.setText("Starter");
        badgePillText.setTextSize(13f);
        badgePillText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        badgePillText.setPadding(dp(14), dp(8), dp(14), dp(8));
        badgePillText.setTextColor(Color.WHITE);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(dp(999));
        badgeBg.setColor(Color.parseColor("#6D28D9"));
        badgePillText.setBackground(badgeBg);
        streakCard.addView(badgePillText);

        LinearLayout.LayoutParams streakLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        streakLp.bottomMargin = dp(12);
        col.addView(streakCard, streakLp);

        // 2. Daily Report Card
        LinearLayout reportCard = new LinearLayout(this);
        reportCard.setOrientation(LinearLayout.VERTICAL);
        reportCard.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(28));
        cardBg.setColor(Color.parseColor("#1B1236"));
        cardBg.setStroke(dp(1), Color.parseColor("#33245E"));
        reportCard.setBackground(cardBg);

        TextView title = new TextView(this);
        title.setText("Daily Report Card");
        title.setTextSize(19f);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        reportCard.addView(title);

        LinearLayout dailyMetricsRow = new LinearLayout(this);
        dailyMetricsRow.setOrientation(LinearLayout.HORIZONTAL);
        dailyMetricsRow.setPadding(0, dp(10), 0, dp(10));

        dailyTotalFocusTimeText = addReportMetricTile(dailyMetricsRow, "Total Focus Time", "0m", 0);
        dailyBestSessionText = addReportMetricTile(dailyMetricsRow, "Best Session", "--", dp(10));
        reportCard.addView(dailyMetricsRow);

        statsBarChart = new BarChartView(this);
        reportCard.addView(statsBarChart, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(185)));

        goldenHoursText = new TextView(this);
        goldenHoursText.setText("Focus DNA Golden Hour: Complete a session to unlock");
        goldenHoursText.setTextSize(12f);
        goldenHoursText.setTextColor(Color.parseColor("#FDE68A"));
        goldenHoursText.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        goldenHoursText.setPadding(0, dp(10), 0, dp(2));
        reportCard.addView(goldenHoursText);

        TextView shareBtn = createRoundedButton("Share Card (Instagram / WhatsApp)", "#7C3AED", Color.WHITE);
        shareBtn.setOnClickListener(v -> shareSummaryCard());
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        bLp.topMargin = dp(10);
        reportCard.addView(shareBtn, bLp);

        TextView seedBtn = createRoundedButton("Load Sample Week (7-Day Streak)", "#2E2057", Color.parseColor("#E9D5FF"));
        seedBtn.setOnClickListener(v -> dbExecutor.execute(() -> {
            AppDatabase.getInstance(this).seedSevenDayDemoData();
            refreshDatabaseStats();
        }));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        sLp.topMargin = dp(10);
        reportCard.addView(seedBtn, sLp);

        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(12);
        col.addView(reportCard, rLp);

        // 3. Session History Card
        LinearLayout historyCard = new LinearLayout(this);
        historyCard.setOrientation(LinearLayout.VERTICAL);
        historyCard.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable hBg = new GradientDrawable();
        hBg.setCornerRadius(dp(28));
        hBg.setColor(Color.parseColor("#1B1236"));
        hBg.setStroke(dp(1), Color.parseColor("#33245E"));
        historyCard.setBackground(hBg);

        TextView historyTitle = new TextView(this);
        historyTitle.setText("Session History");
        historyTitle.setTextSize(18f);
        historyTitle.setTextColor(Color.WHITE);
        historyTitle.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        historyTitle.setPadding(0, 0, 0, dp(10));
        historyCard.addView(historyTitle);

        historyListContainer = new LinearLayout(this);
        historyListContainer.setOrientation(LinearLayout.VERTICAL);
        historyCard.addView(historyListContainer);

        col.addView(historyCard);
        scroll.addView(col);
        return scroll;
    }

    private TextView addReportMetricTile(LinearLayout row, String label, String val, int leftMarginPx) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(Color.parseColor("#251948"));
        box.setBackground(bg);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextSize(11f);
        lbl.setTextColor(Color.parseColor("#C4B5FD"));
        box.addView(lbl);

        TextView valueTv = new TextView(this);
        valueTv.setText(val);
        valueTv.setTextSize(16f);
        valueTv.setTextColor(Color.WHITE);
        valueTv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        valueTv.setPadding(0, dp(2), 0, 0);
        box.addView(valueTv);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = leftMarginPx;
        row.addView(box, lp);
        return valueTv;
    }

    private View buildSettingsTab() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(10), dp(18), dp(20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(22), dp(20), dp(22));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(28));
        cardBg.setColor(Color.parseColor("#1B1236"));
        cardBg.setStroke(dp(1), Color.parseColor("#33245E"));
        card.setBackground(cardBg);

        TextView title = new TextView(this);
        title.setText("Voice AI & Privacy");
        title.setTextSize(20f);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText("100% Offline • No Video Saved • Local Processing. Stealth Floating Pill runs silently over YouTube, PDF, and Chrome.");
        desc.setTextSize(14f);
        desc.setTextColor(Color.parseColor("#C4B5FD"));
        desc.setPadding(0, dp(8), 0, dp(16));
        card.addView(desc);

        voiceToggleBtn = createRoundedButton("AI Voice: On (Friendly Girl Voice)", "#7C3AED", Color.WHITE);
        voiceToggleBtn.setOnClickListener(v -> toggleVoiceMute());
        card.addView(voiceToggleBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        TextView yogaBtn = createRoundedButton("20-Second Eye Break", "#2E2057", Color.parseColor("#E9D5FF"));
        yogaBtn.setOnClickListener(v -> startActivity(new Intent(this, EyeYogaActivity.class)));
        LinearLayout.LayoutParams yLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        yLp.topMargin = dp(12);
        card.addView(yogaBtn, yLp);

        TextView deleteBtn = createRoundedButton("Delete All Data", "#450A0A", Color.parseColor("#FCA5A5"));
        deleteBtn.setOnClickListener(v -> dbExecutor.execute(() -> {
            AppDatabase.getInstance(this).wipeAllData();
            settingsStore.clearAllPreferences();
            completedMinutes = 0;
            gameXp = 0;
            coins = 50;
            ownedCostumes = "NONE";
            equippedCostume = "NONE";
            saveGoalPlanner();
            refreshDatabaseStats();
            runOnUiThread(() -> {
                if (heroBearView != null) heroBearView.setCostumeById("NONE");
                updateTeddyShopUi();
                updateGameHudUi();
                Toast.makeText(this, "All local data deleted.", Toast.LENGTH_SHORT).show();
            });
        }));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        dLp.topMargin = dp(12);
        card.addView(deleteBtn, dLp);

        col.addView(card);
        scroll.addView(col);
        return scroll;
    }

    private void toggleVoiceMute() {
        voiceMuted = !voiceMuted;
        settingsStore.setVoiceMuted(voiceMuted);
        updateVoiceToggleUi();

        Intent i = new Intent(this, SessionService.class);
        i.setAction(SessionService.ACTION_SET_VOICE_MUTED);
        i.putExtra(SessionService.EXTRA_VOICE_MUTED, voiceMuted);
        startService(i);
    }

    private void updateVoiceToggleUi() {
        if (voiceToggleBtn == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        if (voiceMuted) {
            voiceToggleBtn.setText("AI Voice: Muted (Tap to Unmute)");
            bg.setColor(Color.parseColor("#251948"));
            voiceToggleBtn.setTextColor(Color.parseColor("#94A3B8"));
        } else {
            voiceToggleBtn.setText("AI Voice: On (Friendly Girl Voice)");
            bg.setColor(Color.parseColor("#7C3AED"));
            voiceToggleBtn.setTextColor(Color.WHITE);
        }
        voiceToggleBtn.setBackground(bg);
    }

    private TextView createRoundedButton(String label, String bgHex, int textColor) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextSize(14f);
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
        navWrap.setBackgroundColor(Color.parseColor("#140D2A"));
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
        item.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        tv.setPadding(0, dp(3), 0, 0);
        item.addView(tv);

        item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return item;
    }

    private void switchTab(int tab) {
        activeTab = tab;
        homeView.setVisibility(tab == TAB_HOME ? View.VISIBLE : View.GONE);
        statsView.setVisibility(tab == TAB_STATS ? View.VISIBLE : View.GONE);
        settingsView.setVisibility(tab == TAB_SETTINGS ? View.VISIBLE : View.GONE);

        int activeColor = Color.parseColor("#A855F7");
        int idleColor = Color.parseColor("#64748B");

        navHomeIcon.setColorFilter(tab == TAB_HOME ? activeColor : idleColor);
        navHomeLabel.setTextColor(tab == TAB_HOME ? activeColor : idleColor);

        navStatsIcon.setColorFilter(tab == TAB_STATS ? activeColor : idleColor);
        navStatsLabel.setTextColor(tab == TAB_STATS ? activeColor : idleColor);

        navSettingsIcon.setColorFilter(tab == TAB_SETTINGS ? activeColor : idleColor);
        navSettingsLabel.setTextColor(tab == TAB_SETTINGS ? activeColor : idleColor);
    }

    private void launchStealthFloatingMode() {
        if (!Settings.canDrawOverlays(this)) {
            Intent perm = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            overlayPermissionLauncher.launch(perm);
            return;
        }
        if (sessionActive) {
            moveTaskToBack(true);
            return;
        }
        toggleSessionInternal(true);
    }

    private void toggleSessionInternal(boolean floatingAfterStart) {
        if (sessionActive) {
            Intent stop = new Intent(this, SessionService.class);
            stop.setAction(SessionService.ACTION_STOP_SESSION);
            startService(stop);
            sessionActive = false;
            pendingFloatingLaunch = false;
            updateHomeUi();
            return;
        }

        pendingFloatingLaunch = floatingAfterStart;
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
            pendingFloatingLaunch = false;
            Toast.makeText(this, "No front camera found on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }
        launchBackgroundSessionService(pendingFloatingLaunch);
    }

    private void launchBackgroundSessionService(boolean goFloatingBackground) {
        Intent svc = new Intent(this, SessionService.class);
        svc.setAction(SessionService.ACTION_START_SESSION);
        svc.putExtra(SessionService.EXTRA_MODE, selectedMode);
        svc.putExtra(SessionService.EXTRA_SUBJECT, goalSubject);
        svc.putExtra(SessionService.EXTRA_TARGET_MINUTES, targetHours * 60);
        ContextCompat.startForegroundService(this, svc);
        sessionActive = true;
        liveStatusText = "BREAK".equals(selectedMode) ? "Taking a break..." : "Show your face to start";
        liveEyeStrain = "Low";
        liveCogLoad = "Low";
        updateHomeUi();

        if (goFloatingBackground) {
            pendingFloatingLaunch = false;
            moveTaskToBack(true);
        }
    }

    private void updateGameHudUi() {
        if (gameLevelText == null) return;
        int level = Math.max(1, (gameXp / 100) + 1);
        String rank = level >= 5 ? "Focus Legend" : level >= 3 ? "Superstar" : "Study Buddy";
        gameLevelText.setText("Lv " + level + " " + rank + " · " + gameXp + " XP · " + coins + " Coins");
        gameComboText.setText("Combo " + focusCombo + "x");
    }

    private void updateHomeUi() {
        if (heroRingView == null) return;

        intruderBanner.setVisibility(liveIntruderAlert ? View.VISIBLE : View.GONE);
        fatigueBanner.setVisibility(liveFatigueWarning && !liveIntruderAlert ? View.VISIBLE : View.GONE);

        boolean waiting = sessionActive && "Show your face to start".equals(liveStatusText);
        boolean notes = "Writing Notes...".equals(liveStatusText) || "Reading...".equals(liveStatusText);
        boolean distracted = "Distracted...".equals(liveStatusText) || "Hey! Come back!".equals(liveStatusText);
        boolean inBreak = "Taking a break...".equals(liveStatusText) || "BREAK".equals(selectedMode);

        heroStatusPill.setText(sessionActive ? liveStatusText : ("BREAK".equals(selectedMode) ? "Taking a break..." : "Looking at screen..."));

        TeddyBearClockView.Mood mood = TeddyBearClockView.Mood.HAPPY;
        if ("PARTY".equals(liveTeddyMood)) {
            mood = TeddyBearClockView.Mood.PARTY;
        } else if (liveIntruderAlert || distracted || "ANGRY".equals(liveTeddyMood)) {
            mood = TeddyBearClockView.Mood.ANGRY;
        } else if (liveFatigueWarning || "High".equalsIgnoreCase(liveEyeStrain) || "TIRED".equals(liveTeddyMood)) {
            mood = TeddyBearClockView.Mood.TIRED;
        } else if (inBreak || "YAWNING".equals(liveTeddyMood)) {
            mood = TeddyBearClockView.Mood.YAWNING;
        } else if (liveFocusPct > 85 || "DANCING".equals(liveTeddyMood)) {
            mood = TeddyBearClockView.Mood.DANCING;
        }
        heroBearView.setMood(mood);

        if (teddyBubbleText != null) {
            teddyBubbleText.setText(liveTeddyQuote);
        }

        if (waiting) {
            heroHeadline.setText("Show your face to start");
            heroSubtitle.setText("Tap Teddy for +5 XP while starting!");
            heroBearView.setWinking(false);
        } else if (liveIntruderAlert) {
            heroHeadline.setText("Someone behind you!");
            heroSubtitle.setText("Multi-face privacy guard active");
            heroBearView.setWinking(false);
        } else if (notes) {
            heroHeadline.setText("Writing Notes - Still focused!");
            heroSubtitle.setText("Wow! You're a Superstar!");
            heroBearView.setWinking(true);
        } else if (inBreak) {
            heroHeadline.setText("Relax & recharge");
            heroSubtitle.setText("Rest your eyes and sip water.");
            heroBearView.setWinking(true);
        } else if (distracted) {
            heroHeadline.setText("Hey! Where are you looking?");
            heroSubtitle.setText("Come back! Teddy is watching!");
            heroBearView.setWinking(false);
        } else if ("PARTY".equals(liveTeddyMood)) {
            heroHeadline.setText("Party time! You did it!");
            heroSubtitle.setText("+50 XP & +25 Coins earned!");
            heroBearView.setWinking(true);
        } else {
            heroHeadline.setText(liveFocusPct > 85 ? "Wow! You're a Superstar!" : "Stay steady & blink!");
            heroSubtitle.setText(liveFocusPct > 85 ? "Teddy is dancing for you!" : "Tap Teddy anytime to boost mood");
            heroBearView.setWinking(true);
        }

        heroScoreText.setText(liveFocusPct + "%");
        heroRingView.setScore(liveFocusPct, waiting || distracted);

        styleLevelBadge(heroStrainBadge, "Eye Strain: " + liveEyeStrain, liveEyeStrain);
        styleLevelBadge(heroCogBadge, "Cognitive Load: " + liveCogLoad, liveCogLoad);

        statFocusVal.setText(liveFocusPct + "%");
        statSessionsVal.setText(String.valueOf(totalSessions));
        statBlinkVal.setText(liveBlinkRate + "/min");

        startSessionBtn.setText(sessionActive ? "Stop Session" : "Start Session");
        startFloatingBtn.setText(sessionActive ? "Float Pill" : "Start Floating");
        updateGameHudUi();
        updateGoalPlannerUi();
    }

    private void styleLevelBadge(TextView tv, String text, String level) {
        tv.setText(text);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(999));
        if ("High".equalsIgnoreCase(level)) {
            bg.setColor(Color.parseColor("#7F1D1D"));
            tv.setTextColor(Color.parseColor("#FCA5A5"));
        } else if ("Medium".equalsIgnoreCase(level)) {
            bg.setColor(Color.parseColor("#78350F"));
            tv.setTextColor(Color.parseColor("#FDE68A"));
        } else {
            bg.setColor(Color.parseColor("#064E3B"));
            tv.setTextColor(Color.parseColor("#6EE7B7"));
        }
        tv.setBackground(bg);
    }

    private void refreshDatabaseStats() {
        dbExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            List<SessionEntity> sessions = db.sessionDao().getAllSessions();
            totalSessions = sessions.size();

            int streakDays = AppDatabase.computeStreakDays(sessions);
            String badge = AppDatabase.badgeForStreak(streakDays);

            Calendar cal = Calendar.getInstance();
            int todayDay = cal.get(Calendar.DAY_OF_YEAR);
            int todayYear = cal.get(Calendar.YEAR);

            long todayFocusMs = 0L;
            SessionEntity bestSession = null;
            float totalF = 0f;

            float[] hourSum = new float[24];
            int[] hourCount = new int[24];

            for (SessionEntity s : sessions) {
                totalF += s.avgFocus;
                cal.setTimeInMillis(s.startedAt);
                int h = cal.get(Calendar.HOUR_OF_DAY);
                hourSum[h] += s.avgFocus;
                hourCount[h]++;

                if (cal.get(Calendar.YEAR) == todayYear && cal.get(Calendar.DAY_OF_YEAR) == todayDay) {
                    todayFocusMs += Math.max(60_000L, s.endedAt - s.startedAt);
                }
                if (bestSession == null || s.avgFocus > bestSession.avgFocus) {
                    bestSession = s;
                }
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

            final int todayMinutes = (int) (todayFocusMs / 60_000L);
            completedMinutes = settingsStore.loadPlannerState().completedMinutes;
            final String bestLabel = bestSession == null
                    ? "--"
                    : Math.round(bestSession.avgFocus) + "% · " + (bestSession.mode != null ? bestSession.mode : "Study");

            final String goldenLabel = bestHour >= 0
                    ? String.format(Locale.US, "Focus DNA Golden Hour: %02d:00 - %02d:00 (Peak %d%%)",
                    bestHour, (bestHour + 1) % 24, Math.round(bestVal))
                    : "Focus DNA Golden Hour: Complete a session to unlock";

            runOnUiThread(() -> {
                updateHomeUi();
                streakValueText.setText(streakDays + (streakDays == 1 ? " Day" : " Days"));
                if ("Super Star".equals(badge)) {
                    badgePillText.setText("Super Star (7d+)");
                } else if ("Star Badge".equals(badge)) {
                    badgePillText.setText("Star Badge (3d+)");
                } else {
                    badgePillText.setText("Starter");
                }
                dailyTotalFocusTimeText.setText(todayMinutes + " mins");
                dailyBestSessionText.setText(bestLabel);
                if (goldenHoursText != null) goldenHoursText.setText(goldenLabel);
                statsBarChart.setData(bars);
                renderSessionHistoryList(sessions);
            });
        });
    }

    private void renderSessionHistoryList(List<SessionEntity> sessions) {
        historyListContainer.removeAllViews();
        if (sessions == null || sessions.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No saved sessions yet. Start your first session!");
            empty.setTextSize(13f);
            empty.setTextColor(Color.parseColor("#C4B5FD"));
            historyListContainer.addView(empty);
            return;
        }

        SimpleDateFormat fmt = new SimpleDateFormat("MMM d · h:mm a", Locale.US);
        int limit = Math.min(12, sessions.size());
        for (int i = 0; i < limit; i++) {
            SessionEntity s = sessions.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setCornerRadius(dp(16));
            rowBg.setColor(Color.parseColor("#251948"));
            row.setBackground(rowBg);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView modeTv = new TextView(this);
            String modeStr = s.mode != null ? s.mode : "Study";
            String sub = s.subject != null && !s.subject.isEmpty() ? s.subject : modeStr;
            modeTv.setText(sub + " · " + modeStr + " Mode");
            modeTv.setTextSize(13f);
            modeTv.setTextColor(Color.WHITE);
            modeTv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
            left.addView(modeTv);

            long mins = Math.max(1L, (s.endedAt - s.startedAt) / 60_000L);
            TextView metaTv = new TextView(this);
            metaTv.setText(fmt.format(new Date(s.startedAt)) + " · " + mins + "m · " + s.totalBlinks + " blinks");
            metaTv.setTextSize(11f);
            metaTv.setTextColor(Color.parseColor("#C4B5FD"));
            left.addView(metaTv);

            row.addView(left);

            TextView scoreTv = new TextView(this);
            scoreTv.setText(Math.round(s.avgFocus) + "%");
            scoreTv.setTextSize(16f);
            scoreTv.setTextColor(Color.parseColor("#A855F7"));
            scoreTv.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
            row.addView(scoreTv);

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            historyListContainer.addView(row, rLp);
        }
    }

    private void shareSummaryCard() {
        try {
            Intent share = ShareCardRenderer.createShareIntent(
                    this, goalSubject + " · " + selectedMode, liveFocusPct, 25, "Daily Report", Math.max(1, totalSessions));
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
