package com.neurofocus.ai.engine;

/**
 * Java-side smoothing, Activity vs Distraction Guard, alert cooldown (3 min),
 * adaptive 25/5 block pacing, and zero-touch gesture decision logic.
 */
public final class FocusScoreEngine {

    public enum ActivityState {
        FOCUSED,
        NOTES_MAKING,
        DISTRACTED,
        INTRUDER,
        PAUSED
    }

    public enum AlertType {
        NONE,
        FATIGUE_DROP,
        BROW_LOAD,
        DISTRACTION,
        INTRUDER
    }

    public enum GestureAction {
        NONE,
        START_EYE_YOGA_BREAK,
        SNOOZE_5_MIN
    }

    public static final class Decision {
        public final int focusPercent;
        public final int fatiguePercent;
        public final ActivityState state;
        public final AlertType alertType;
        public final String alertMessage;
        public final GestureAction gestureAction;
        public final int blockMinutes;
        public final int breakMinutes;

        public Decision(int focusPercent,
                        int fatiguePercent,
                        ActivityState state,
                        AlertType alertType,
                        String alertMessage,
                        GestureAction gestureAction,
                        int blockMinutes,
                        int breakMinutes) {
            this.focusPercent = focusPercent;
            this.fatiguePercent = fatiguePercent;
            this.state = state;
            this.alertType = alertType;
            this.alertMessage = alertMessage;
            this.gestureAction = gestureAction;
            this.blockMinutes = blockMinutes;
            this.breakMinutes = breakMinutes;
        }
    }

    private static final long ALERT_COOLDOWN_MS = 180_000L; // 3-minute cooldown prevents spam
    private static final long SNOOZE_DURATION_MS = 300_000L; // 5-minute snooze via double-blink
    private static final long BROW_HIGH_SUSTAIN_MS = 90_000L; // 90s sustained brow tension
    private static final long MISSING_FACE_LIMIT_MS = 3_000L; // 3s missing face -> distraction

    private float smoothedFocus = 0.88f;
    private float smoothedFatigue = 0.12f;
    private float baselineFocus = 0.90f;
    private boolean baselineLocked = false;

    private long lastAlertFiredMs = -ALERT_COOLDOWN_MS;
    private long snoozeUntilMs = 0L;
    private long highBrowStartMs = -1L;
    private long missingFaceStartMs = -1L;
    private boolean alertCardActive = false;

    // Adaptive planner state (25/5 -> 20/7 -> 15/10 on early fatigue)
    private int currentBlockMinutes = 25;
    private int currentBreakMinutes = 5;
    private long lastAdaptationMs = 0L;

    private float sensitivity = 1.0f;

    public void setSensitivity(float sensitivity) {
        this.sensitivity = Math.max(0.6f, Math.min(1.5f, sensitivity));
    }

    public void setPlannerBlock(int blockMinutes, int breakMinutes) {
        this.currentBlockMinutes = blockMinutes;
        this.currentBreakMinutes = breakMinutes;
    }

    public void setAlertCardActive(boolean active) {
        this.alertCardActive = active;
    }

    public void reset() {
        smoothedFocus = 0.88f;
        smoothedFatigue = 0.12f;
        baselineFocus = 0.90f;
        baselineLocked = false;
        lastAlertFiredMs = -ALERT_COOLDOWN_MS;
        snoozeUntilMs = 0L;
        highBrowStartMs = -1L;
        missingFaceStartMs = -1L;
        alertCardActive = false;
        currentBlockMinutes = 25;
        currentBreakMinutes = 5;
        lastAdaptationMs = 0L;
    }

    /**
     * Evaluates raw C++ metrics[10] and emits smoothed UI scores, state guards,
     * single-shot alerts, adaptive block pacing, and gesture actions.
     */
    public Decision evaluate(float[] metrics, long nowMs) {
        if (metrics == null || metrics.length < 10) {
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    ActivityState.PAUSED, AlertType.NONE, "", GestureAction.NONE,
                    currentBlockMinutes, currentBreakMinutes);
        }

        float browTension = metrics[3];
        float yawDeg = metrics[4];
        float pitchDeg = metrics[5];
        int faceCount = Math.round(metrics[6]);
        float rawFatigue = metrics[7];
        float rawFocus = metrics[8];
        int gestureCode = Math.round(metrics[9]);

        // Exponential smoothing (alpha = 0.15 at ~30fps)
        smoothedFocus = 0.85f * smoothedFocus + 0.15f * rawFocus;
        smoothedFatigue = 0.85f * smoothedFatigue + 0.15f * rawFatigue;

        if (!baselineLocked && faceCount == 1 && smoothedFocus > 0.65f) {
            baselineFocus = smoothedFocus;
            baselineLocked = true;
        }

        // Zero-touch gestures act when an alert card is currently displayed
        GestureAction gestureAction = GestureAction.NONE;
        if (alertCardActive) {
            if (gestureCode == 1) {
                gestureAction = GestureAction.START_EYE_YOGA_BREAK;
                alertCardActive = false;
            } else if (gestureCode == 2) {
                gestureAction = GestureAction.SNOOZE_5_MIN;
                snoozeUntilMs = nowMs + SNOOZE_DURATION_MS;
                alertCardActive = false;
            }
        }

        // F4: Intruder guard (> 1 face) -> immediate red overlay card
        if (faceCount > 1) {
            AlertType type = AlertType.NONE;
            String msg = "";
            if ((nowMs - lastAlertFiredMs) >= 15_000L) {
                type = AlertType.INTRUDER;
                msg = "Multiple faces detected near your screen (" + faceCount + " faces).";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    ActivityState.INTRUDER, type, msg, gestureAction,
                    currentBlockMinutes, currentBreakMinutes);
        }

        // F4: Missing face tracking
        if (faceCount == 0) {
            if (missingFaceStartMs < 0) {
                missingFaceStartMs = nowMs;
            }
            boolean missingTooLong = (nowMs - missingFaceStartMs) >= MISSING_FACE_LIMIT_MS;
            AlertType type = AlertType.NONE;
            String msg = "";
            if (missingTooLong && canFireAlert(nowMs)) {
                type = AlertType.DISTRACTION;
                msg = "No face detected for 3 seconds. Please return to your study session.";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    missingTooLong ? ActivityState.DISTRACTED : ActivityState.FOCUSED,
                    type, msg, gestureAction, currentBlockMinutes, currentBreakMinutes);
        }
        missingFaceStartMs = -1L;

        // F4: Notes-making mode (pitch down 15..45 deg, centered yaw) -> ZERO false alerts
        boolean notesMode = (pitchDeg >= 15.0f && pitchDeg <= 45.0f && Math.abs(yawDeg) <= 30.0f);
        if (notesMode) {
            highBrowStartMs = -1L;
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    ActivityState.NOTES_MAKING, AlertType.NONE, "", gestureAction,
                    currentBlockMinutes, currentBreakMinutes);
        }

        // F4: Head yaw > 30 deg -> Distraction
        if (Math.abs(yawDeg) > 30.0f) {
            AlertType type = AlertType.NONE;
            String msg = "";
            if (canFireAlert(nowMs)) {
                type = AlertType.DISTRACTION;
                msg = "Distraction detected. Please look back at your screen.";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    ActivityState.DISTRACTED, type, msg, gestureAction,
                    currentBlockMinutes, currentBreakMinutes);
        }

        // F5: Adaptive pacing block shrink when fatigue rises early
        float fatigueTrigger = 0.58f / sensitivity;
        if (smoothedFatigue >= fatigueTrigger && (nowMs - lastAdaptationMs) > 120_000L) {
            if (currentBlockMinutes > 15) {
                currentBlockMinutes = Math.max(15, currentBlockMinutes - 5);
                currentBreakMinutes = Math.min(10, currentBreakMinutes + 2);
                lastAdaptationMs = nowMs;
            }
        }

        // F3: Brow tension sustained 90s+
        float browThreshold = 0.62f / sensitivity;
        if (browTension >= browThreshold) {
            if (highBrowStartMs < 0) {
                highBrowStartMs = nowMs;
            }
        } else {
            highBrowStartMs = -1L;
        }

        AlertType alertType = AlertType.NONE;
        String alertMsg = "";

        float focusDropRatio = (baselineFocus - smoothedFocus) / Math.max(0.25f, baselineFocus);
        float dropThreshold = 0.25f / sensitivity;

        if (canFireAlert(nowMs)) {
            if (focusDropRatio >= dropThreshold || smoothedFatigue >= fatigueTrigger) {
                int dropPct = Math.max(20, Math.round(focusDropRatio * 100f));
                alertType = AlertType.FATIGUE_DROP;
                alertMsg = "Your focus dropped by " + dropPct + "%. Take a " + currentBreakMinutes + "-minute break.";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            } else if (highBrowStartMs > 0 && (nowMs - highBrowStartMs) >= BROW_HIGH_SUSTAIN_MS) {
                alertType = AlertType.BROW_LOAD;
                alertMsg = "High mental strain detected. Would you like a short break?";
                lastAlertFiredMs = nowMs;
                highBrowStartMs = -1L;
                alertCardActive = true;
            }
        }

        return new Decision(
                Math.round(smoothedFocus * 100f),
                Math.round(smoothedFatigue * 100f),
                ActivityState.FOCUSED,
                alertType,
                alertMsg,
                gestureAction,
                currentBlockMinutes,
                currentBreakMinutes
        );
    }

    private boolean canFireAlert(long nowMs) {
        return nowMs >= snoozeUntilMs && (nowMs - lastAlertFiredMs) >= ALERT_COOLDOWN_MS;
    }
}
