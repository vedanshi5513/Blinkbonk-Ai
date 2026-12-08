package com.neurofocus.ai.engine;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying Notes Making (>5s pitch down), >30s Distracted grace period,
 * Cognitive Load (>20s tight brows), Multi-Face Intruder Guard, and 10s no-blink prompt.
 */
public class FocusScoreEngineTest {

    private float[] metrics(float brow, float yaw, float pitch, int faces, float fatigue, float focus, int gesture, float blinkRate, int totalBlinks) {
        return new float[]{0.30f, blinkRate, 160f, brow, yaw, pitch, (float) faces, fatigue, focus, (float) gesture, (float) totalBlinks};
    }

    @Test
    public void notesMakingHeadDownOverFiveSecondsKeepsFocusHigh() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.SCREEN);
        long t = 1_000_000L;
        FocusScoreEngine.Decision last = null;
        for (int i = 0; i < 70; i++) {
            last = engine.evaluate(
                    metrics(0.25f, 3f, 24f, 1, 0.25f, 0.65f, 0, 15f, i / 15),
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
    public void tightBrowsOverTwentySecondsTriggersCognitiveLoadVoicePrompt() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.STUDY);
        long base = 1_500_000L;

        engine.evaluate(metrics(0.75f, 0f, 0f, 1, 0.25f, 0.88f, 0, 16f, 2), base);
        FocusScoreEngine.Decision d = engine.evaluate(
                metrics(0.75f, 0f, 0f, 1, 0.25f, 0.88f, 0, 16f, 3),
                base + 21_500L
        );
        assertEquals(FocusScoreEngine.CognitiveLoadLevel.HIGH, d.cognitiveLoad);
        assertEquals(FocusScoreEngine.VoicePrompt.BROW_LOAD_20S, d.voicePrompt);
        assertEquals("This topic looks tough! Take a small break", d.statusText);
    }

    @Test
    public void lookingSideOverThirtySecondsTriggersDistractedAndVoice() {
        FocusScoreEngine engine = new FocusScoreEngine();
        engine.setMode(FocusScoreEngine.FocusMode.SCREEN);
        long base = 2_000_000L;

        engine.evaluate(metrics(0.1f, 0f, 0f, 1, 0.1f, 0.92f, 0, 16f, 1), base);

        // At +15s (within 30s grace) -> focus still steady
        FocusScoreEngine.Decision insideGrace = engine.evaluate(
                metrics(0.2f, 45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 1),
                base + 15_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.FOCUSED, insideGrace.state);
        assertTrue(insideGrace.focusPercent >= 90);

        // Past 30s -> Distracted + Voice prompt
        FocusScoreEngine.Decision pastGrace = engine.evaluate(
                metrics(0.2f, 45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 1),
                base + 32_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.DISTRACTED, pastGrace.state);
        assertEquals("Distracted...", pastGrace.statusText);
        assertEquals(FocusScoreEngine.VoicePrompt.DISTRACTED_30S, pastGrace.voicePrompt);
    }

    @Test
    public void intruderAlertTriggersImmediatelyOnMultipleFaces() {
        FocusScoreEngine engine = new FocusScoreEngine();
        FocusScoreEngine.Decision d = engine.evaluate(
                metrics(0.1f, 0f, 0f, 2, 0.1f, 0.9f, 0, 15f, 1),
                50_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.INTRUDER, d.state);
        assertEquals(FocusScoreEngine.AlertType.INTRUDER, d.alertType);
        assertEquals(FocusScoreEngine.VoicePrompt.INTRUDER_ALERT, d.voicePrompt);
    }

    @Test
    public void lookingAwayTenSecondsTriggersAngryTeddyAndHighFocusDances() {
        FocusScoreEngine engine = new FocusScoreEngine();
        long base = 3_000_000L;

        FocusScoreEngine.Decision high = engine.evaluate(
                metrics(0.15f, 0f, 0f, 1, 0.1f, 0.96f, 0, 16f, 4),
                base
        );
        assertEquals(FocusScoreEngine.TeddyMood.DANCING, high.teddyMood);
        assertEquals("Wah! Tu to Topper hai!", high.teddyQuote);

        engine.evaluate(metrics(0.2f, 45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 4), base + 100L);
        FocusScoreEngine.Decision angry = engine.evaluate(
                metrics(0.2f, 45f, 0f, 1, 0.1f, 0.50f, 0, 16f, 4),
                base + 11_000L
        );
        assertEquals(FocusScoreEngine.TeddyMood.ANGRY, angry.teddyMood);
        assertEquals("Oye! Kaha dekh rahi hai? Wapas aa!", angry.teddyQuote);
        assertEquals(FocusScoreEngine.VoicePrompt.LOOKING_AWAY_10S, angry.voicePrompt);
    }
}
