package com.neurofocus.ai.engine;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Blinkbonk AI Smart Focus Engine (100% English):
 * - 3 Modes: STUDY, SCREEN, BREAK
 * - Simple Cognitive Load (Low / Medium / High) from blink rate + focus score (no brow tension API)
 * - 30-second moving average for focus so score never drops instantaneously
 * - Head Down (>5s pitch down) = Notes/Reading -> "Writing Notes...", keeps focus steady
 * - Smart 30-second Grace Period (Head side/away >10s -> Angry Teddy; >30s -> Distracted + gentle drop)
 * - Multi-Face Guard (2+ faces -> "Someone behind you! Privacy Alert")
 * - Zero-Touch Gestures: Head Nod (code 1) = Snooze 5m, Double Blink (code 2) = Start Break
 */
public final class FocusScoreEngine {

    public enum FocusMode {
        STUDY,
        SCREEN,
        BREAK
    }

    public enum EyeStrainLevel {
        LOW("Low"),
        MEDIUM("Medium"),
        HIGH("High");

        public final String label;

        EyeStrainLevel(String label) {
            this.label = label;
        }
    }

    public enum CognitiveLoadLevel {
        LOW("Low"),
        MEDIUM("Medium"),
        HIGH("High");

        public final String label;

        CognitiveLoadLevel(String label) {
            this.label = label;
        }
    }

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

    public enum VoicePrompt {
        NONE,
        BLINK_REMINDER_10S,
        GOOD_FOCUS_2MIN,
        SMART_BREAK_20MIN,
        BROW_LOAD_20S,
        FATIGUE_WARNING,
        LOOKING_AWAY_10S,
        DISTRACTED_30S,
        INTRUDER_ALERT
    }

    public enum TeddyMood {
        DANCING("Superstar Dance"),
        HAPPY("Happy"),
        YAWNING("Sleepy Yawn"),
        ANGRY("Cute Angry"),
        TIRED("Needs Water"),
        PARTY("Party Mode");

        public final String label;

        TeddyMood(String label) {
            this.label = label;
        }
    }

    public static final class Decision {
        public final int focusPercent;
        public final int fatiguePercent;
        public final int totalBlinks;
        public final int focusDropPercent;
        public final ActivityState state;
        public final AlertType alertType;
        public final String alertMessage;
        public final String statusText;
        public final EyeStrainLevel eyeStrain;
        public final CognitiveLoadLevel cognitiveLoad;
        public final boolean fatigueWarning;
        public final VoicePrompt voicePrompt;
        public final GestureAction gestureAction;
        public final int blockMinutes;
        public final int breakMinutes;
        public final boolean blockAdapted;
        public final TeddyMood teddyMood;
        public final String teddyQuote;

        public Decision(int focusPercent,
                        int fatiguePercent,
                        int totalBlinks,
                        int focusDropPercent,
                        ActivityState state,
                        AlertType alertType,
                        String alertMessage,
                        String statusText,
                        EyeStrainLevel eyeStrain,
                        CognitiveLoadLevel cognitiveLoad,
                        boolean fatigueWarning,
                        VoicePrompt voicePrompt,
                        GestureAction gestureAction,
                        int blockMinutes,
                        int breakMinutes,
                        boolean blockAdapted,
                        TeddyMood teddyMood,
                        String teddyQuote) {
            this.focusPercent = focusPercent;
            this.fatiguePercent = fatiguePercent;
            this.totalBlinks = totalBlinks;
            this.focusDropPercent = focusDropPercent;
            this.state = state;
            this.alertType = alertType;
            this.alertMessage = alertMessage;
            this.statusText = statusText;
            this.eyeStrain = eyeStrain;
            this.cognitiveLoad = cognitiveLoad;
            this.fatigueWarning = fatigueWarning;
            this.voicePrompt = voicePrompt;
            this.gestureAction = gestureAction;
            this.blockMinutes = blockMinutes;
            this.breakMinutes = breakMinutes;
            this.blockAdapted = blockAdapted;
            this.teddyMood = teddyMood;
            this.teddyQuote = teddyQuote;
        }
    }

    private static final class FocusSample {
        final long timestampMs;
        final float focus0to1;

        FocusSample(long timestampMs, float focus0to1) {
            this.timestampMs = timestampMs;
            this.focus0to1 = focus0to1;
        }
    }

    private static final long ALERT_COOLDOWN_MS = 180_000L;
    private static final long SNOOZE_DURATION_MS = 300_000L;
    private static final long MOVING_AVG_WINDOW_MS = 30_000L;
    private static final long LOOK_AWAY_ANGRY_MS = 10_000L;
    private static final long DISTRACTION_GRACE_MS = 30_000L;
    private static final long NOTES_PITCH_SUSTAIN_MS = 5_000L;
    private static final long HIGH_LOAD_SUSTAIN_MS = 20_000L;
    private static final long NO_BLINK_REMINDER_MS = 10_000L;
    private static final long NO_BLINK_COOLDOWN_MS = 24_000L;
    private static final long GOOD_FOCUS_STREAK_MS = 120_000L;
    private static final long GOOD_FOCUS_COOLDOWN_MS = 300_000L;
    private static final long SMART_BREAK_INTERVAL_MS = 1_200_000L;

    private FocusMode mode = FocusMode.STUDY;
    private float smoothedFocus = 0.92f;
    private float smoothedFatigue = 0.08f;
    private float baselineFocus = 0.92f;
    private final Deque<FocusSample> focusWindow30s = new ArrayDeque<>();

    private long sessionActiveStartMs = -1L;
    private long lastBlinkCheckMs = -1L;
    private int lastSeenTotalBlinks = 0;
    private long lastBlinkSpokenMs = -NO_BLINK_COOLDOWN_MS;

    private long pitchDownStartMs = -1L;
    private long highLoadStartMs = -1L;
    private long lastLoadSpokenMs = -120_000L;
    private long lastFatigueSpokenMs = -180_000L;
    private long lastAngry10sSpokenMs = -35_000L;
    private long lastDistractedSpokenMs = -90_000L;
    private long lastIntruderSpokenMs = -20_000L;

    private long goodFocusStartMs = -1L;
    private long lastPraiseSpokenMs = -GOOD_FOCUS_COOLDOWN_MS;
    private long nextBreakAtMs = -1L;

    private long distractionStartMs = -1L;
    private long lastAlertFiredMs = -ALERT_COOLDOWN_MS;
    private long snoozeUntilMs = 0L;
    private boolean alertCardActive = false;

    private int currentBlockMinutes = 25;
    private int currentBreakMinutes = 5;
    private boolean blockAdapted = false;
    private long lastAdaptationMs = -120_000L;
    private float sensitivity = 1.0f;

    public void setMode(FocusMode mode) {
        this.mode = mode != null ? mode : FocusMode.STUDY;
        this.distractionStartMs = -1L;
    }

    public FocusMode getMode() {
        return mode;
    }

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
        smoothedFocus = 0.92f;
        smoothedFatigue = 0.08f;
        baselineFocus = 0.92f;
        focusWindow30s.clear();
        sessionActiveStartMs = -1L;
        lastBlinkCheckMs = -1L;
        lastSeenTotalBlinks = 0;
        lastBlinkSpokenMs = -NO_BLINK_COOLDOWN_MS;
        pitchDownStartMs = -1L;
        highLoadStartMs = -1L;
        lastLoadSpokenMs = -120_000L;
        lastFatigueSpokenMs = -180_000L;
        lastAngry10sSpokenMs = -35_000L;
        lastDistractedSpokenMs = -90_000L;
        lastIntruderSpokenMs = -20_000L;
        goodFocusStartMs = -1L;
        lastPraiseSpokenMs = -GOOD_FOCUS_COOLDOWN_MS;
        nextBreakAtMs = -1L;
        distractionStartMs = -1L;
        lastAlertFiredMs = -ALERT_COOLDOWN_MS;
        snoozeUntilMs = 0L;
        alertCardActive = false;
        currentBlockMinutes = 25;
        currentBreakMinutes = 5;
        blockAdapted = false;
        lastAdaptationMs = -120_000L;
    }

    private float recordMovingAverageFocus(float sample0to1, long nowMs) {
        float clamped = Math.max(0.20f, Math.min(1.0f, sample0to1));
        focusWindow30s.addLast(new FocusSample(nowMs, clamped));
        while (!focusWindow30s.isEmpty() && (nowMs - focusWindow30s.peekFirst().timestampMs) > MOVING_AVG_WINDOW_MS) {
            focusWindow30s.removeFirst();
        }
        float sum = 0f;
        for (FocusSample s : focusWindow30s) {
            sum += s.focus0to1;
        }
        float avg = focusWindow30s.isEmpty() ? clamped : (sum / focusWindow30s.size());
        // Gradual smoothing so focus never drops abruptly on single frames
        if (avg < smoothedFocus) {
            smoothedFocus = Math.max(avg, smoothedFocus - 0.015f);
        } else {
            smoothedFocus = 0.80f * smoothedFocus + 0.20f * avg;
        }
        return smoothedFocus;
    }

    public Decision evaluate(float[] metrics, long nowMs) {
        if (metrics == null || metrics.length < 10) {
            return new Decision(Math.round(smoothedFocus * 100f), Math.round(smoothedFatigue * 100f),
                    lastSeenTotalBlinks, 0, ActivityState.PAUSED, AlertType.NONE, "",
                    "Show your face to start", EyeStrainLevel.LOW, CognitiveLoadLevel.LOW, false,
                    VoicePrompt.NONE, GestureAction.NONE, currentBlockMinutes, currentBreakMinutes, blockAdapted,
                    TeddyMood.HAPPY, "Show me your face so we can play!");
        }

        if (sessionActiveStartMs < 0L) {
            sessionActiveStartMs = nowMs;
            lastBlinkCheckMs = nowMs;
            nextBreakAtMs = nowMs + SMART_BREAK_INTERVAL_MS;
        }

        float blinkRate = metrics[1];
        float yawDeg = metrics[4];
        float pitchDeg = metrics[5];
        int faceCount = Math.round(metrics[6]);
        float rawFatigue = metrics[7];
        float rawFocus = metrics[8];
        int gestureCode = Math.round(metrics[9]);
        int totalBlinks = metrics.length >= 11 ? Math.round(metrics[10]) : lastSeenTotalBlinks;

        if (totalBlinks > lastSeenTotalBlinks) {
            lastSeenTotalBlinks = totalBlinks;
            lastBlinkCheckMs = nowMs;
        } else if (lastBlinkCheckMs < 0L) {
            lastBlinkCheckMs = nowMs;
        }

        long noBlinkDurationMs = Math.max(0L, nowMs - lastBlinkCheckMs);
        long sessionAgeMs = Math.max(0L, nowMs - sessionActiveStartMs);

        EyeStrainLevel strain = computeEyeStrain(blinkRate, noBlinkDurationMs, sessionAgeMs);

        // Zero-Touch Gestures: Head Nod (1) = Snooze 5m, Double Blink (2) = Start Break
        GestureAction gestureAction = GestureAction.NONE;
        if (alertCardActive) {
            if (gestureCode == 1) {
                gestureAction = GestureAction.SNOOZE_5_MIN;
                snoozeUntilMs = nowMs + SNOOZE_DURATION_MS;
                alertCardActive = false;
            } else if (gestureCode == 2) {
                gestureAction = GestureAction.START_EYE_YOGA_BREAK;
                alertCardActive = false;
            }
        }

        // Break Mode
        if (mode == FocusMode.BREAK) {
            distractionStartMs = -1L;
            pitchDownStartMs = -1L;
            highLoadStartMs = -1L;
            return new Decision(
                    Math.round(smoothedFocus * 100f),
                    Math.max(5, Math.round(smoothedFatigue * 100f) - 2),
                    totalBlinks,
                    0,
                    ActivityState.PAUSED,
                    AlertType.NONE,
                    "",
                    "Taking a break...",
                    EyeStrainLevel.LOW,
                    CognitiveLoadLevel.LOW,
                    false,
                    VoicePrompt.NONE,
                    gestureAction,
                    currentBlockMinutes,
                    currentBreakMinutes,
                    blockAdapted,
                    TeddyMood.YAWNING,
                    "Break time! Stretch and sip some water!"
            );
        }

        // 20-minute smart break milestone
        VoicePrompt voicePrompt = VoicePrompt.NONE;
        if (nextBreakAtMs > 0L && nowMs >= nextBreakAtMs) {
            voicePrompt = VoicePrompt.SMART_BREAK_20MIN;
            nextBreakAtMs = nowMs + SMART_BREAK_INTERVAL_MS;
        }

        CognitiveLoadLevel cogLoad = computeSimpleCognitiveLoad(blinkRate, smoothedFocus, noBlinkDurationMs, sessionAgeMs);

        // Multi-face Intruder Guard (2+ faces -> immediate RED alert + Voice)
        if (faceCount >= 2) {
            if (voicePrompt == VoicePrompt.NONE && (nowMs - lastIntruderSpokenMs) >= 15_000L) {
                voicePrompt = VoicePrompt.INTRUDER_ALERT;
                lastIntruderSpokenMs = nowMs;
            }
            AlertType type = AlertType.NONE;
            String msg = "";
            if ((nowMs - lastAlertFiredMs) >= 15_000L) {
                type = AlertType.INTRUDER;
                msg = "Someone behind you! Privacy Alert";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
            return new Decision(
                    Math.round(smoothedFocus * 100f),
                    Math.round(smoothedFatigue * 100f),
                    totalBlinks,
                    0,
                    ActivityState.INTRUDER,
                    type,
                    msg,
                    "Someone behind you! Privacy Alert",
                    strain,
                    cogLoad,
                    false,
                    voicePrompt,
                    gestureAction,
                    currentBlockMinutes,
                    currentBreakMinutes,
                    blockAdapted,
                    TeddyMood.ANGRY,
                    "Hey! Someone is peeking behind you!"
            );
        }

        // Adaptive study block pacing: shorten blocks if eyes tire quickly
        if ((strain == EyeStrainLevel.HIGH || smoothedFatigue >= 0.58f)
                && (nowMs - lastAdaptationMs) >= 90_000L
                && currentBlockMinutes > 15) {
            currentBlockMinutes = Math.max(15, currentBlockMinutes - 5);
            currentBreakMinutes = Math.min(10, currentBreakMinutes + 2);
            blockAdapted = true;
            lastAdaptationMs = nowMs;
        }

        // Simple Cognitive Load tracking (>20s High load from blink + focus)
        if (faceCount == 1 && cogLoad == CognitiveLoadLevel.HIGH) {
            if (highLoadStartMs < 0L) {
                highLoadStartMs = nowMs;
            }
        } else {
            highLoadStartMs = -1L;
        }
        boolean highLoadOver20s = highLoadStartMs > 0L && (nowMs - highLoadStartMs) >= HIGH_LOAD_SUSTAIN_MS;

        // Smart Activity Guard: Head Pitch DOWN for >5s = Notes / Reading ("Writing Notes...") -> Focused!
        boolean lookingDownCentered = (faceCount >= 1 && pitchDeg >= 12.0f && pitchDeg <= 58.0f && Math.abs(yawDeg) <= 35.0f);
        if (lookingDownCentered) {
            if (pitchDownStartMs < 0L) {
                pitchDownStartMs = nowMs;
            }
            long downElapsed = nowMs - pitchDownStartMs;
            boolean confirmedNotes = downElapsed >= NOTES_PITCH_SUSTAIN_MS;
            if (confirmedNotes || mode == FocusMode.STUDY) {
                recordMovingAverageFocus(Math.max(0.92f, rawFocus), nowMs);
                smoothedFocus = Math.max(smoothedFocus, 0.90f);
                smoothedFatigue = 0.90f * smoothedFatigue + 0.10f * Math.min(0.25f, rawFatigue);
                distractionStartMs = -1L;

                if (voicePrompt == VoicePrompt.NONE) {
                    if (highLoadOver20s && (nowMs - lastLoadSpokenMs) >= 120_000L) {
                        voicePrompt = VoicePrompt.BROW_LOAD_20S;
                        lastLoadSpokenMs = nowMs;
                    } else if (goodFocusStartMs > 0L && (nowMs - goodFocusStartMs) >= GOOD_FOCUS_STREAK_MS
                            && (nowMs - lastPraiseSpokenMs) >= GOOD_FOCUS_COOLDOWN_MS) {
                        voicePrompt = VoicePrompt.GOOD_FOCUS_2MIN;
                        lastPraiseSpokenMs = nowMs;
                    }
                }
                if (goodFocusStartMs < 0L) goodFocusStartMs = nowMs;

                String notesStatus = confirmedNotes ? "Writing Notes..." : "Reading...";
                AlertType loadAlert = AlertType.NONE;
                String loadMsg = "";
                if (highLoadOver20s && canFireAlert(nowMs)) {
                    loadAlert = AlertType.BROW_LOAD;
                    loadMsg = "This topic looks tough! Take a small break";
                    lastAlertFiredMs = nowMs;
                }
                int notesFocus = Math.round(smoothedFocus * 100f);
                return new Decision(
                        notesFocus,
                        Math.round(smoothedFatigue * 100f),
                        totalBlinks,
                        0,
                        ActivityState.NOTES_MAKING,
                        loadAlert,
                        loadMsg,
                        notesStatus,
                        strain,
                        cogLoad,
                        false,
                        voicePrompt,
                        gestureAction,
                        currentBlockMinutes,
                        currentBreakMinutes,
                        blockAdapted,
                        notesFocus > 85 ? TeddyMood.DANCING : TeddyMood.HAPPY,
                        "Wow! You're a Superstar!"
                );
            }
        } else {
            pitchDownStartMs = -1L;
        }

        // Looking side / away (>10s Angry Teddy + Voice AI; >30s gentle gradual drop via 30s moving average)
        boolean awayOrMissing = (faceCount == 0) || (Math.abs(yawDeg) > 30.0f);
        if (awayOrMissing) {
            if (distractionStartMs < 0L) {
                distractionStartMs = nowMs;
            }
            long graceElapsed = nowMs - distractionStartMs;
            boolean angryAt10s = graceElapsed >= LOOK_AWAY_ANGRY_MS;
            if (graceElapsed < DISTRACTION_GRACE_MS) {
                recordMovingAverageFocus(smoothedFocus, nowMs);
                if (angryAt10s && voicePrompt == VoicePrompt.NONE
                        && (nowMs - lastAngry10sSpokenMs) >= 35_000L) {
                    voicePrompt = VoicePrompt.LOOKING_AWAY_10S;
                    lastAngry10sSpokenMs = nowMs;
                }
                return new Decision(
                        Math.round(smoothedFocus * 100f),
                        Math.round(smoothedFatigue * 100f),
                        totalBlinks,
                        0,
                        ActivityState.FOCUSED,
                        AlertType.NONE,
                        "",
                        angryAt10s ? "Hey! Come back!" : (faceCount == 0 ? "Looking away (grace)..." : "Looking to the side..."),
                        strain,
                        cogLoad,
                        false,
                        voicePrompt,
                        gestureAction,
                        currentBlockMinutes,
                        currentBreakMinutes,
                        blockAdapted,
                        angryAt10s ? TeddyMood.ANGRY : TeddyMood.HAPPY,
                        angryAt10s ? "Hey! Where are you looking? Come back!" : "Where are you going? Eyes on the goal!"
                );
            } else {
                // Past >30 sec -> Distracted, gradually drop focus using 30s moving average
                goodFocusStartMs = -1L;
                recordMovingAverageFocus(0.35f, nowMs);
                smoothedFatigue = Math.min(0.90f, smoothedFatigue + 0.008f);

                if (voicePrompt == VoicePrompt.NONE && (nowMs - lastDistractedSpokenMs) >= 60_000L) {
                    voicePrompt = VoicePrompt.DISTRACTED_30S;
                    lastDistractedSpokenMs = nowMs;
                }
                AlertType type = AlertType.NONE;
                String msg = "";
                if (canFireAlert(nowMs)) {
                    type = AlertType.DISTRACTION;
                    msg = "Hey! Where are you looking? Come back!";
                    lastAlertFiredMs = nowMs;
                    alertCardActive = true;
                }
                int drop = Math.max(0, Math.round((baselineFocus - smoothedFocus) * 100f));
                return new Decision(
                        Math.round(smoothedFocus * 100f),
                        Math.round(smoothedFatigue * 100f),
                        totalBlinks,
                        drop,
                        ActivityState.DISTRACTED,
                        type,
                        msg,
                        "Distracted...",
                        strain,
                        cogLoad,
                        false,
                        voicePrompt,
                        gestureAction,
                        currentBlockMinutes,
                        currentBreakMinutes,
                        blockAdapted,
                        TeddyMood.ANGRY,
                        "Hey! Where are you looking? Come back!"
                );
            }
        }

        // User is centered and looking at screen
        distractionStartMs = -1L;
        recordMovingAverageFocus(Math.max(0.65f, rawFocus), nowMs);
        smoothedFatigue = 0.85f * smoothedFatigue + 0.15f * rawFatigue;
        cogLoad = computeSimpleCognitiveLoad(blinkRate, smoothedFocus, noBlinkDurationMs, sessionAgeMs);

        int focusDropPct = Math.max(0, Math.round(((baselineFocus - smoothedFocus) / Math.max(0.3f, baselineFocus)) * 100f));
        boolean lowBlinkFatigue = (sessionAgeMs >= 25_000L && blinkRate < 8.0f);
        boolean fatigueWarning = lowBlinkFatigue || focusDropPct >= 24 || smoothedFatigue >= (0.58f / sensitivity);

        if (smoothedFocus >= 0.80f) {
            if (goodFocusStartMs < 0L) goodFocusStartMs = nowMs;
        } else {
            goodFocusStartMs = -1L;
        }

        AlertType alertType = AlertType.NONE;
        String alertMsg = "";

        if (highLoadOver20s) {
            if (voicePrompt == VoicePrompt.NONE && (nowMs - lastLoadSpokenMs) >= 120_000L) {
                voicePrompt = VoicePrompt.BROW_LOAD_20S;
                lastLoadSpokenMs = nowMs;
            }
            if (canFireAlert(nowMs)) {
                alertType = AlertType.BROW_LOAD;
                alertMsg = "This topic looks tough! Take a small break";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
        } else if (fatigueWarning) {
            int spokenDrop = Math.max(28, focusDropPct);
            if (voicePrompt == VoicePrompt.NONE && (nowMs - lastFatigueSpokenMs) >= 180_000L) {
                voicePrompt = VoicePrompt.FATIGUE_WARNING;
                lastFatigueSpokenMs = nowMs;
            }
            if (canFireAlert(nowMs)) {
                alertType = AlertType.FATIGUE_DROP;
                alertMsg = "Your eyes look tired! Drink some water!";
                lastAlertFiredMs = nowMs;
                alertCardActive = true;
            }
        } else if (voicePrompt == VoicePrompt.NONE && noBlinkDurationMs >= NO_BLINK_REMINDER_MS
                && (nowMs - lastBlinkSpokenMs) >= NO_BLINK_COOLDOWN_MS) {
            voicePrompt = VoicePrompt.BLINK_REMINDER_10S;
            lastBlinkSpokenMs = nowMs;
        } else if (voicePrompt == VoicePrompt.NONE && goodFocusStartMs > 0L
                && (nowMs - goodFocusStartMs) >= GOOD_FOCUS_STREAK_MS
                && (nowMs - lastPraiseSpokenMs) >= GOOD_FOCUS_COOLDOWN_MS) {
            voicePrompt = VoicePrompt.GOOD_FOCUS_2MIN;
            lastPraiseSpokenMs = nowMs;
        }

        String statusOut = highLoadOver20s
                ? "This topic looks tough! Take a small break"
                : "Looking at screen...";

        int focusPct = Math.round(smoothedFocus * 100f);
        TeddyMood mood;
        String quote;
        if (fatigueWarning || strain == EyeStrainLevel.HIGH) {
            mood = TeddyMood.TIRED;
            quote = "Your eyes look tired! Drink some water!";
        } else if (focusPct > 85) {
            mood = TeddyMood.DANCING;
            quote = "Wow! You're a Superstar!";
        } else {
            mood = TeddyMood.YAWNING;
            quote = "Yawn... getting sleepy! Time for a stretch!";
        }

        return new Decision(
                focusPct,
                Math.round(smoothedFatigue * 100f),
                totalBlinks,
                Math.max(28, focusDropPct),
                ActivityState.FOCUSED,
                alertType,
                alertMsg,
                statusOut,
                strain,
                cogLoad,
                fatigueWarning,
                voicePrompt,
                gestureAction,
                currentBlockMinutes,
                currentBreakMinutes,
                blockAdapted,
                mood,
                quote
        );
    }

    private EyeStrainLevel computeEyeStrain(float blinkRatePerMin, long noBlinkDurationMs, long sessionAgeMs) {
        if (noBlinkDurationMs >= 10_000L) {
            return EyeStrainLevel.HIGH;
        }
        if (sessionAgeMs >= 20_000L) {
            if (blinkRatePerMin < 7.0f) return EyeStrainLevel.HIGH;
            if (blinkRatePerMin < 12.0f) return EyeStrainLevel.MEDIUM;
        } else if (noBlinkDurationMs >= 7_000L) {
            return EyeStrainLevel.MEDIUM;
        }
        return EyeStrainLevel.LOW;
    }

    /**
     * Simple Cognitive Load computed solely from blink rate and focus score (no brow tension API).
     */
    private CognitiveLoadLevel computeSimpleCognitiveLoad(float blinkRatePerMin,
                                                             float focus0to1,
                                                             long noBlinkDurationMs,
                                                             long sessionAgeMs) {
        boolean lowBlink = (noBlinkDurationMs >= 10_000L) || (sessionAgeMs >= 20_000L && blinkRatePerMin < (8.0f * sensitivity));
        boolean mediumBlink = (noBlinkDurationMs >= 6_000L) || (sessionAgeMs >= 20_000L && blinkRatePerMin < 12.0f);
        if ((lowBlink && focus0to1 < 0.88f) || focus0to1 < 0.65f) {
            return CognitiveLoadLevel.HIGH;
        }
        if (mediumBlink || focus0to1 < 0.80f) {
            return CognitiveLoadLevel.MEDIUM;
        }
        return CognitiveLoadLevel.LOW;
    }

    private boolean canFireAlert(long nowMs) {
        return nowMs >= snoozeUntilMs && (nowMs - lastAlertFiredMs) >= ALERT_COOLDOWN_MS;
    }
}
