package com.neurofocus.ai.engine;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying Notes Making (>5s pitch down), >30s Distracted grace period,
 * simple blink+focus Cognitive Load, Multi-Face Intruder Guard, Zero-Touch gestures,
 * and English Teddy reactions.
 */
public class FocusScoreEngineTest {

    private float[] metrics(float yaw, float pitch, int faces, float fatigue, float focus, int gesture, float blinkRate, int totalBlinks) {
        return new float[]{0.30f, blinkRate, 160f, 0f, yaw, pitch, (float) faces, fatigue, focus, (float) gesture, (float) totalBlinks};
    }

    @Test
    public void notesMakingHeadDownOverFiveSecondsKeepsFocusHigh() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.SCREEN);
        long t = 1_000_000L;
        FocusScoreEngine.Decision last = null;
        for (int i = 0; i < 70; i++) {
            last = engine.evaluate(
                    metrics(3f, 24f, 1, 0.25f, 0.65f, 0, 15f, i / 15),
                    t + i * 100L
            );
        }
        assertNotNull(last);
        assertEquals(FocusScoreEngine.ActivityState.NOTES_MAKING, last.state);
        assertEquals("Writing Notes...", last.statusText);
        assertTrue(last.focusPercent >= 90);
        assertEquals(FocusScoreEngine.AlertType.NONE, last.alertType);
    }

    @Test
    public void lowBlinkAndDroppedFocusTriggersSimpleCognitiveLoad() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.STUDY);
        long base = 1_500_000L;

        FocusScoreEngine.Decision d = null;
        for (int s = 0; s <= 30; s++) {
            d = engine.evaluate(
                    metrics(0f, 0f, 1, 0.35f, 0.60f, 0, 5f, 1),
                    base + s * 1000L
            );
        }
        assertNotNull(d);
        assertEquals(FocusScoreEngine.CognitiveLoadLevel.HIGH, d.cognitiveLoad);
        assertEquals(FocusScoreEngine.VoicePrompt.BROW_LOAD_20S, d.voicePrompt);
        assertEquals("This topic looks tough! Take a small break", d.statusText);
    }

    @Test
    public void lookingSideOverThirtySecondsTriggersDistractedAndVoice() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.SCREEN);
        long base = 2_000_000L;

        engine.evaluate(metrics(0f, 0f, 1, 0.1f, 0.92f, 0, 16f, 1), base);
        engine.evaluate(metrics(45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 1), base + 100L);

        // At +15s (within 30s grace) -> focus stays steady
        FocusScoreEngine.Decision insideGrace = engine.evaluate(
                metrics(45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 1),
                base + 15_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.FOCUSED, insideGrace.state);
        assertTrue(insideGrace.focusPercent >= 90);

        // Past 30s -> Distracted + Voice prompt (gradual drop, never instant zero)
        FocusScoreEngine.Decision pastGrace = engine.evaluate(
                metrics(45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 1),
                base + 32_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.DISTRACTED, pastGrace.state);
        assertEquals("Distracted...", pastGrace.statusText);
        assertEquals(FocusScoreEngine.VoicePrompt.DISTRACTED_30S, pastGrace.voicePrompt);
        assertTrue(pastGrace.focusPercent >= 80);
    }

    @Test
    public void intruderAlertAndZeroTouchGesturesWorkCorrectly() {
        FocusScoreEngine engine = new FocusScoreEngine();
        FocusScoreEngine.Decision intruder = engine.evaluate(
                metrics(0f, 0f, 2, 0.1f, 0.9f, 0, 15f, 1),
                50_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.INTRUDER, intruder.state);
        assertEquals(FocusScoreEngine.AlertType.INTRUDER, intruder.alertType);
        assertEquals(FocusScoreEngine.VoicePrompt.INTRUDER_ALERT, intruder.voicePrompt);

        // Head Nod (1) -> Snooze 5m
        FocusScoreEngine.Decision nod = engine.evaluate(
                metrics(0f, 0f, 1, 0.1f, 0.9f, 1, 15f, 2),
                51_000L
        );
        assertEquals(FocusScoreEngine.GestureAction.SNOOZE_5_MIN, nod.gestureAction);

        // Reactivate alert card and verify Double Blink (2) -> Start Break
        engine.setAlertCardActive(true);
        FocusScoreEngine.Decision dbl = engine.evaluate(
                metrics(0f, 0f, 1, 0.1f, 0.9f, 2, 15f, 4),
                52_000L
        );
        assertEquals(FocusScoreEngine.GestureAction.START_EYE_YOGA_BREAK, dbl.gestureAction);
    }

    @Test
    public void lookingAwayTenSecondsTriggersAngryTeddyAndHighFocusDances() {
        FocusScoreEngine engine = new FocusScoreEngine();
        long base = 3_000_000L;

        FocusScoreEngine.Decision high = engine.evaluate(
                metrics(0f, 0f, 1, 0.1f, 0.96f, 0, 16f, 4),
                base
        );
        assertEquals(FocusScoreEngine.TeddyMood.DANCING, high.teddyMood);
        assertEquals("Wow! You're a Superstar!", high.teddyQuote);

        engine.evaluate(metrics(45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 4), base + 100L);
        FocusScoreEngine.Decision angry = engine.evaluate(
                metrics(45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 4),
                base + 11_000L
        );
        assertEquals(FocusScoreEngine.TeddyMood.ANGRY, angry.teddyMood);
        assertEquals("Hey! Where are you looking? Come back!", angry.teddyQuote);
        assertEquals(FocusScoreEngine.VoicePrompt.LOOKING_AWAY_10S, angry.voicePrompt);
    }
}
