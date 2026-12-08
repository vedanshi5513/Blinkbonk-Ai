package com.neurofocus.ai.util;

import android.content.Context;

import androidx.datastore.preferences.core.MutablePreferences;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
import androidx.datastore.rxjava3.RxDataStore;

import io.reactivex.rxjava3.core.Single;

/**
 * DataStore Preferences wrapper for Java using RxJava3 bridge.
 * Persists onboarding, voice mute, focus mode, XP, Coins, Teddy Shop costumes, and planner progress.
 */
public final class SettingsStore {

    private static final Preferences.Key<Boolean> KEY_ONBOARDING_DONE = PreferencesKeys.booleanKey("onboarding_done");
    private static final Preferences.Key<Boolean> KEY_CALIBRATED = PreferencesKeys.booleanKey("calibrated");
    private static final Preferences.Key<Boolean> KEY_VOICE_MUTED = PreferencesKeys.booleanKey("voice_muted");
    private static final Preferences.Key<String> KEY_FOCUS_MODE = PreferencesKeys.stringKey("focus_mode");
    private static final Preferences.Key<Float> KEY_SENSITIVITY = PreferencesKeys.floatKey("alert_sensitivity");

    // Adaptive planner persistence across process death
    private static final Preferences.Key<String> KEY_ACTIVE_SUBJECT = PreferencesKeys.stringKey("active_subject");
    private static final Preferences.Key<Integer> KEY_TARGET_MIN = PreferencesKeys.intKey("active_target_min");
    private static final Preferences.Key<Integer> KEY_COMPLETED_MIN = PreferencesKeys.intKey("active_completed_min");
    private static final Preferences.Key<Integer> KEY_BLOCK_MIN = PreferencesKeys.intKey("active_block_min");
    private static final Preferences.Key<Integer> KEY_BREAK_MIN = PreferencesKeys.intKey("active_break_min");

    // Game & Teddy Shop persistence across restarts
    private static final Preferences.Key<Integer> KEY_GAME_XP = PreferencesKeys.intKey("game_xp");
    private static final Preferences.Key<Integer> KEY_COINS = PreferencesKeys.intKey("game_coins");
    private static final Preferences.Key<String> KEY_OWNED_COSTUMES = PreferencesKeys.stringKey("owned_costumes");
    private static final Preferences.Key<String> KEY_EQUIPPED_COSTUME = PreferencesKeys.stringKey("equipped_costume");

    private static volatile SettingsStore INSTANCE;
    private final RxDataStore<Preferences> dataStore;

    private SettingsStore(Context context) {
        dataStore = new RxPreferenceDataStoreBuilder(context.getApplicationContext(), "neurofocus_prefs").build();
    }

    public static SettingsStore getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (SettingsStore.class) {
                if (INSTANCE == null) {
                    INSTANCE = new SettingsStore(context);
                }
            }
        }
        return INSTANCE;
    }

    public boolean isOnboardingDone() {
        Boolean val = dataStore.data().firstOrError()
                .map(p -> Boolean.TRUE.equals(p.get(KEY_ONBOARDING_DONE)))
                .onErrorReturnItem(false).blockingGet();
        return Boolean.TRUE.equals(val);
    }

    public void setOnboardingDone(boolean done) {
        updateBoolean(KEY_ONBOARDING_DONE, done);
    }

    public boolean isVoiceMuted() {
        Boolean val = dataStore.data().firstOrError()
                .map(p -> Boolean.TRUE.equals(p.get(KEY_VOICE_MUTED)))
                .onErrorReturnItem(false).blockingGet();
        return Boolean.TRUE.equals(val);
    }

    public void setVoiceMuted(boolean muted) {
        updateBoolean(KEY_VOICE_MUTED, muted);
    }

    public String getFocusMode() {
        String val = dataStore.data().firstOrError()
                .map(p -> {
                    String s = p.get(KEY_FOCUS_MODE);
                    return s != null ? s : "STUDY";
                })
                .onErrorReturnItem("STUDY").blockingGet();
        return val != null ? val : "STUDY";
    }

    public void setFocusMode(String mode) {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_FOCUS_MODE, mode != null ? mode : "STUDY");
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public boolean isCalibrated() {
        Boolean val = dataStore.data().firstOrError()
                .map(p -> Boolean.TRUE.equals(p.get(KEY_CALIBRATED)))
                .onErrorReturnItem(false).blockingGet();
        return Boolean.TRUE.equals(val);
    }

    public void setCalibrated(boolean calibrated) {
        updateBoolean(KEY_CALIBRATED, calibrated);
    }

    public float getAlertSensitivity() {
        Float val = dataStore.data().firstOrError()
                .map(p -> {
                    Float f = p.get(KEY_SENSITIVITY);
                    return f != null ? f : 1.0f;
                })
                .onErrorReturnItem(1.0f).blockingGet();
        return val != null ? val : 1.0f;
    }

    public void setAlertSensitivity(float sensitivity) {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_SENSITIVITY, sensitivity);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public void savePlannerState(String subject, int targetMin, int completedMin, int blockMin, int breakMin) {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_ACTIVE_SUBJECT, subject != null ? subject : "Physics");
            mutable.set(KEY_TARGET_MIN, targetMin);
            mutable.set(KEY_COMPLETED_MIN, completedMin);
            mutable.set(KEY_BLOCK_MIN, blockMin);
            mutable.set(KEY_BREAK_MIN, breakMin);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public PlannerSnapshot loadPlannerState() {
        return dataStore.data().firstOrError().map(p -> {
            String subject = p.get(KEY_ACTIVE_SUBJECT);
            Integer target = p.get(KEY_TARGET_MIN);
            Integer completed = p.get(KEY_COMPLETED_MIN);
            Integer block = p.get(KEY_BLOCK_MIN);
            Integer brk = p.get(KEY_BREAK_MIN);
            return new PlannerSnapshot(
                    subject != null ? subject : "Physics",
                    target != null ? target : 180,
                    completed != null ? completed : 0,
                    block != null ? block : 25,
                    brk != null ? brk : 5
            );
        }).onErrorReturnItem(new PlannerSnapshot("Physics", 180, 0, 25, 5)).blockingGet();
    }

    public int getGameXp() {
        Integer val = dataStore.data().firstOrError()
                .map(p -> {
                    Integer v = p.get(KEY_GAME_XP);
                    return v != null ? v : 0;
                })
                .onErrorReturnItem(0).blockingGet();
        return val != null ? Math.max(0, val) : 0;
    }

    public int addGameXp(int delta) {
        int next = Math.max(0, getGameXp() + delta);
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_GAME_XP, next);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
        return next;
    }

    public int getCoins() {
        Integer val = dataStore.data().firstOrError()
                .map(p -> {
                    Integer v = p.get(KEY_COINS);
                    return v != null ? v : 50;
                })
                .onErrorReturnItem(50).blockingGet();
        return val != null ? Math.max(0, val) : 50;
    }

    public int addCoins(int delta) {
        int next = Math.max(0, getCoins() + delta);
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_COINS, next);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
        return next;
    }

    public String getOwnedCostumes() {
        String val = dataStore.data().firstOrError()
                .map(p -> {
                    String s = p.get(KEY_OWNED_COSTUMES);
                    return s != null ? s : "NONE";
                })
                .onErrorReturnItem("NONE").blockingGet();
        return val != null ? val : "NONE";
    }

    public void unlockCostume(String costumeId) {
        String current = getOwnedCostumes();
        if (current.contains(costumeId)) return;
        String next = current.isEmpty() ? costumeId : (current + "," + costumeId);
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_OWNED_COSTUMES, next);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public String getEquippedCostume() {
        String val = dataStore.data().firstOrError()
                .map(p -> {
                    String s = p.get(KEY_EQUIPPED_COSTUME);
                    return s != null ? s : "NONE";
                })
                .onErrorReturnItem("NONE").blockingGet();
        return val != null ? val : "NONE";
    }

    public void setEquippedCostume(String costumeId) {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(KEY_EQUIPPED_COSTUME, costumeId != null ? costumeId : "NONE");
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public void clearAllPreferences() {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.clear();
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    private void updateBoolean(Preferences.Key<Boolean> key, boolean value) {
        dataStore.updateDataAsync(prefs -> {
            MutablePreferences mutable = prefs.toMutablePreferences();
            mutable.set(key, value);
            return Single.just(mutable);
        }).ignoreElement().onErrorComplete().blockingAwait();
    }

    public static final class PlannerSnapshot {
        public final String subject;
        public final int targetMinutes;
        public final int completedMinutes;
        public final int blockMinutes;
        public final int breakMinutes;

        public PlannerSnapshot(String subject, int targetMinutes, int completedMinutes, int blockMinutes, int breakMinutes) {
            this.subject = subject;
            this.targetMinutes = targetMinutes;
            this.completedMinutes = completedMinutes;
            this.blockMinutes = blockMinutes;
            this.breakMinutes = breakMinutes;
        }
    }
}
