package com.neurofocus.ai.engine;

/**
 * Full NeuroFocus / Blinkbonk AI Engine:
 * - 3 Modes: STUDY, SCREEN, BREAK
 * - Cognitive Load (Low / Medium / High) from ML Kit brow/forehead tension (>20s -> break nudge + Voice AI)
 * - Fatigue Warning when blink rate drops (<8/min) or focus drops significantly
 * - Notes Making (Head Pitch DOWN >5s -> "Writing Notes...", zero focus drop)
 * - Smart 30-second Grace Period (Head side/away >30s -> slowly drops focus + Voice "Hey, where did you go?")
 * - Multi-Face Guard (2+ faces -> immediate RED Privacy Alert + Voice "Someone is behind you")
 * - Adaptive Study Block Pacing (25/5 -> 20/7 -> 15/10 when eyes fatigue quickly)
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
        DANCING("Topper Dance"),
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

    private static final long ALERT_COOLDOWN_MS = 180_000L;
    private static final long SNOOZE_DURATION_MS = 300_000L;
    private static final long LOOK_AWAY_ANGRY_MS = 10_000L; // >10s away -> Angry Teddy + Voice!
    private static final long DISTRACTION_GRACE_MS = 30_000L; // >30s away/side before focus drop
    private static final long NOTES_PITCH_SUSTAIN_MS = 5_000L; // >5s head pitch down -> Writing Notes...
    private static final long BROW_HIGH_SUSTAIN_MS = 20_000L; // >20s tight brows -> topic tough prompt
    private static final long NO_BLINK_REMINDER_MS = 10_000L;
    private static final long NO_BLINK_COOLDOWN_MS = 24_000L;
    private static final long GOOD_FOCUS_STREAK_MS = 120_000L;
    private static final long GOOD_FOCUS_COOLDOWN_MS = 300_000L;
    private static final long SMART_BREAK_INTERVAL_MS = 1_200_000L;

    private FocusMode mode = FocusMode.STUDY;
    private float smoothedFocus = 0.92f;
    private float smoothedFatigue = 0.08f;
    private float baselineFocus = 0.92f;

    private long sessionActiveStartMs = -1L;
    private long lastBlinkCheckMs = -1L;
    private int lastSeenTotalBlinks = 0;
    private long lastBlinkSpokenMs = -NO_BLINK_COOLDOWN_MS;

    private long pitchDownStartMs = -1L;
    private long highBrowStartMs = -1L;
    private long lastBrowSpokenMs = -120_000L;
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
        sessionActiveStartMs = -1L;
        lastBlinkCheckMs = -1L;
        lastSeenTotalBlinks = 0;
        lastBlinkSpokenMs = -NO_BLINK_COOLDOWN_MS;
        pitchDownStartMs = -1L;
        highBrowStartMs = -1L;
        lastBrowSpokenMs = -120_000L;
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
        float browTension = metrics[3];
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
        CognitiveLoadLevel cogLoad = computeCognitiveLoad(browTension);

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

        // Break Mode
        if (mode == FocusMode.BREAK) {
            distractionStartMs = -1L;
            pitchDownStartMs = -1L;
            highBrowStartMs = -1L;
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
                    "Break time! Stretch and sip water!"
            );
        }

        // 20-minute smart break milestone
        VoicePrompt voicePrompt = VoicePrompt.NONE;
        if (nextBreakAtMs > 0L && nowMs >= nextBreakAtMs) {
            voicePrompt = VoicePrompt.SMART_BREAK_20MIN;
            nextBreakAtMs = nowMs + SMART_BREAK_INTERVAL_MS;
        }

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
                    "Oye! Someone is peeking behind you!"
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

        // Brow tension sustained > 20s -> "This topic looks tough! Take a small break"
        if (faceCount == 1 && browTension >= (0.60f / sensitivity)) {
            if (highBrowStartMs < 0L) {
                highBrowStartMs = nowMs;
            }
        } else {
            highBrowStartMs = -1L;
        }
        boolean browTightOver20s = highBrowStartMs > 0L && (nowMs - highBrowStartMs) >= BROW_HIGH_SUSTAIN_MS;

        // Smart Activity Guard: Head Pitch DOWN for > 5 sec = Notes Making ("Writing Notes...")
        boolean lookingDownCentered = (faceCount >= 1 && pitchDeg >= 12.0f && pitchDeg <= 58.0f && Math.abs(yawDeg) <= 35.0f);
        if (lookingDownCentered) {
            if (pitchDownStartMs < 0L) {
                pitchDownStartMs = nowMs;
            }
            long downElapsed = nowMs - pitchDownStartMs;
            boolean confirmedNotes = downElapsed >= NOTES_PITCH_SUSTAIN_MS;
            if (confirmedNotes || mode == FocusMode.STUDY) {
                smoothedFocus = Math.max(smoothedFocus, 0.90f);
                smoothedFatigue = 0.90f * smoothedFatigue + 0.10f * Math.min(0.25f, rawFatigue);
                distractionStartMs = -1L;

                if (voicePrompt == VoicePrompt.NONE) {
                    if (browTightOver20s && (nowMs - lastBrowSpokenMs) >= 120_000L) {
                        voicePrompt = VoicePrompt.BROW_LOAD_20S;
                        lastBrowSpokenMs = nowMs;
                    } else if (goodFocusStartMs > 0L && (nowMs - goodFocusStartMs) >= GOOD_FOCUS_STREAK_MS
                            && (nowMs - lastPraiseSpokenMs) >= GOOD_FOCUS_COOLDOWN_MS) {
                        voicePrompt = VoicePrompt.GOOD_FOCUS_2MIN;
                        lastPraiseSpokenMs = nowMs;
                    }
                }
                if (goodFocusStartMs < 0L) goodFocusStartMs = nowMs;

                String notesStatus = confirmedNotes ? "Writing Notes..." : "Reading...";
                AlertType browAlert = AlertType.NONE;
                String browMsg = "";
                if (browTightOver20s && canFireAlert(nowMs)) {
                    browAlert = AlertType.BROW_LOAD;
                    browMsg = "This topic looks tough! Take a small break";
                    lastAlertFiredMs = nowMs;
                }
                int notesFocus = Math.round(smoothedFocus * 100f);
                return new Decision(
                        notesFocus,
                        Math.round(smoothedFatigue * 100f),
                        totalBlinks,
                        0,
                        ActivityState.NOTES_MAKING,
                        browAlert,
                        browMsg,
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
                        "Wah! Tu to Topper hai!"
                );
            }
        } else {
            pitchDownStartMs = -1L;
        }

        // Looking side / away (>10s Angry Teddy + Voice AI; >30s slowly drops focus)
        boolean awayOrMissing = (faceCount == 0) || (Math.abs(yawDeg) > 30.0f);
        if (awayOrMissing) {
            if (distractionStartMs < 0L) {
                distractionStartMs = nowMs;
            }
            long graceElapsed = nowMs - distractionStartMs;
            boolean angryAt10s = graceElapsed >= LOOK_AWAY_ANGRY_MS;
            if (graceElapsed < DISTRACTION_GRACE_MS) {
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
                        angryAt10s ? "Oye! Wapas aa!" : (faceCount == 0 ? "Looking away (grace)..." : "Looking side..."),
                        strain,
                        cogLoad,
                        false,
                        voicePrompt,
                        gestureAction,
                        currentBlockMinutes,
                        currentBreakMinutes,
                        blockAdapted,
                        angryAt10s ? TeddyMood.ANGRY : TeddyMood.HAPPY,
                        angryAt10s ? "Oye! Kaha dekh rahi hai? Wapas aa!" : "Where are you going? Eyes on goal!"
                );
            } else {
                // Past >30 sec -> Distracted, slowly drop focus + Voice
                goodFocusStartMs = -1L;
                smoothedFocus = Math.max(0.25f, smoothedFocus - 0.012f);
                smoothedFatigue = Math.min(0.90f, smoothedFatigue + 0.008f);

                if (voicePrompt == VoicePrompt.NONE && (nowMs - lastDistractedSpokenMs) >= 60_000L) {
                    voicePrompt = VoicePrompt.DISTRACTED_30S;
                    lastDistractedSpokenMs = nowMs;
                }
                AlertType type = AlertType.NONE;
                String msg = "";
                if (canFireAlert(nowMs)) {
                    type = AlertType.DISTRACTION;
                    msg = "Oye! Kaha dekh rahi hai? Wapas aa!";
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
                        "Oye! Kaha dekh rahi hai? Wapas aa!"
                );
            }
        }

        // User is centered and looking at screen
        distractionStartMs = -1L;
        smoothedFocus = 0.85f * smoothedFocus + 0.15f * Math.max(0.62f, rawFocus);
        smoothedFatigue = 0.85f * smoothedFatigue + 0.15f * rawFatigue;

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

        if (browTightOver20s) {
            if (voicePrompt == VoicePrompt.NONE && (nowMs - lastBrowSpokenMs) >= 120_000L) {
                voicePrompt = VoicePrompt.BROW_LOAD_20S;
                lastBrowSpokenMs = nowMs;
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
                alertMsg = "Your focus dropped " + spokenDrop + "%, take 5 min break";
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

        String statusOut = browTightOver20s
                ? "This topic looks tough! Take a small break"
                : "Looking at screen...";

        int focusPct = Math.round(smoothedFocus * 100f);
        TeddyMood mood;
        String quote;
        if (fatigueWarning || strain == EyeStrainLevel.HIGH) {
            mood = TeddyMood.TIRED;
            quote = "Aankhein dukh rahi hai? Thoda paani pi le!";
        } else if (focusPct > 85) {
            mood = TeddyMood.DANCING;
            quote = "Wah! Tu to Topper hai!";
        } else {
            mood = TeddyMood.YAWNING;
            quote = "Yawn... sleepy vibes! Focus boost time!";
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

    private CognitiveLoadLevel computeCognitiveLoad(float browTension) {
        if (browTension >= 0.60f) return CognitiveLoadLevel.HIGH;
        if (browTension >= 0.35f) return CognitiveLoadLevel.MEDIUM;
        return CognitiveLoadLevel.LOW;
    }

    private boolean canFireAlert(long nowMs) {
        return nowMs >= snoozeUntilMs && (nowMs - lastAlertFiredMs) >= ALERT_COOLDOWN_MS;
    }
}
