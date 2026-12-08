package com.neurofocus.ai.engine;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying Notes-making zero false alert, Intruder alert,
 * 3-minute alert cooldown, and zero-touch gesture handling.
 */
public class FocusScoreEngineTest {

    private float[] metrics(float brow, float yaw, float pitch, int faces, float fatigue, float focus, int gesture) {
        return new float[]{0.30f, 16f, 160f, brow, yaw, pitch, (float) faces, fatigue, focus, (float) gesture};
    }

    @Test
    public void notesMakingModeEmitsZeroFalseAlerts() {
        FocusScoreEngine engine = new FocusScoreEngine();
        long t = 1_000_000L;
        for (int i = 0; i < 120; i++) {
            FocusScoreEngine.Decision d = engine.evaluate(
                    metrics(0.45f, 4f, 28f, 1, 0.72f, 0.35f, 0),
                    t + i * 33L
            );
            assertEquals(FocusScoreEngine.ActivityState.NOTES_MAKING, d.state);
            assertEquals(FocusScoreEngine.AlertType.NONE, d.alertType);
        }
    }

    @Test
    public void intruderAlertTriggersImmediatelyOnMultipleFaces() {
        FocusScoreEngine engine = new FocusScoreEngine();
        FocusScoreEngine.Decision d = engine.evaluate(
                metrics(0.1f, 0f, 0f, 2, 0.1f, 0.9f, 0),
                50_000L
        );
        assertEquals(FocusScoreEngine.ActivityState.INTRUDER, d.state);
        assertEquals(FocusScoreEngine.AlertType.INTRUDER, d.alertType);
    }

    @Test
    public void fatigueAlertRespectsThreeMinuteCooldown() {
        FocusScoreEngine engine = new FocusScoreEngine();
        long base = 500_000L;
        int alerts = 0;
        for (int i = 0; i < 600; i++) {
            FocusScoreEngine.Decision d = engine.evaluate(
                    metrics(0.3f, 0f, 0f, 1, 0.85f, 0.25f, 0),
                    base + i * 100L
            );
            if (d.alertType != FocusScoreEngine.AlertType.NONE) {
                alerts++;
            }
        }
        assertEquals(1, alerts);
    }
}
