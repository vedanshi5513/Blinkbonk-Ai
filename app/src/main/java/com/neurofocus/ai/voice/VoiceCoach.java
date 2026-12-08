package com.neurofocus.ai.voice;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;
import java.util.Set;

/**
 * Offline Voice AI Coach using Android TextToSpeech configured with a warm,
 * friendly higher-pitched English girl voice. Speaks blink reminders, praise,
 * 20-minute smart break nudges, and full session summaries.
 */
public final class VoiceCoach {

    private TextToSpeech tts;
    private volatile boolean ready = false;
    private volatile boolean muted = false;
    private String pendingSpeech = null;
    private long lastSpokenAtMs = 0L;

    public VoiceCoach(Context context) {
        Context appCtx = context.getApplicationContext();
        tts = new TextToSpeech(appCtx, status -> {
            if (status == TextToSpeech.SUCCESS) {
                configureFriendlyGirlVoice();
                ready = true;
                if (pendingSpeech != null && !muted) {
                    String toSpeak = pendingSpeech;
                    pendingSpeech = null;
                    speakNow(toSpeak);
                }
            }
        });
    }

    private void configureFriendlyGirlVoice() {
        if (tts == null) return;
        tts.setLanguage(Locale.US);
        tts.setPitch(1.20f);
        tts.setSpeechRate(0.98f);

        try {
            Set<Voice> voices = tts.getVoices();
            if (voices != null) {
                Voice best = null;
                for (Voice v : voices) {
                    Locale loc = v.getLocale();
                    if (loc == null || !"en".equalsIgnoreCase(loc.getLanguage())) continue;
                    String name = v.getName().toLowerCase(Locale.US);
                    boolean looksFemale = name.contains("female")
                            || name.contains("sfg")
                            || name.contains("samantha")
                            || name.contains("karen")
                            || name.contains("tpa")
                            || name.contains("iol")
                            || name.contains("-f-");
                    if (looksFemale && !v.isNetworkConnectionRequired()) {
                        best = v;
                        break;
                    }
                }
                if (best != null) {
                    tts.setVoice(best);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted && tts != null && ready) {
            try {
                tts.stop();
            } catch (Exception ignored) {
            }
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public void speakSessionStart() {
        speak("Let's start! Show me your eyes and let's focus!", true);
    }

    public void speakTopperPraise() {
        speak("Wow! You're a Superstar!", false);
    }

    public void speakBlinkReminder() {
        speak("Your eyes look tired! Drink some water and blink gently!", false);
    }

    public void speakWaterEyeReminder() {
        speak("Your eyes look tired! Drink some water!", false);
    }

    public void speakGoodFocus() {
        speak("Wow! You're a Superstar! Amazing focus, keep it up!", false);
    }

    public void speakSmartBreak() {
        speak("Time for a 20 second eye break, look far away", true);
    }

    public void speakBrowLoadPrompt() {
        speak("This topic looks tough! Take a small break", false);
    }

    public void speakFatigueDrop(int dropPercent) {
        int pct = Math.max(15, dropPercent);
        speak("Your eyes look tired! Drink some water! Focus dropped " + pct + " percent.", false);
    }

    public void speakLookAwayAngry10s() {
        speak("Hey! Where are you looking? Come back!", true);
    }

    public void speakLookingAway() {
        speak("Hey! Where are you looking? Come back!", false);
    }

    public void speakIntruderAlert() {
        speak("Someone is behind you", true);
    }

    public void speakSessionSummary(int avgFocusPercent, int totalBlinks) {
        speak("Party time! You did it! Your focus was " + avgFocusPercent + " percent, and you blinked " + totalBlinks + " times", true);
    }

    public void speak(String text, boolean priority) {
        if (muted || text == null || text.trim().isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!priority && (now - lastSpokenAtMs) < 3500L) {
            return;
        }
        if (!ready) {
            pendingSpeech = text;
            return;
        }
        speakNow(text);
    }

    private void speakNow(String text) {
        if (tts == null || muted) return;
        lastSpokenAtMs = System.currentTimeMillis();
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "blinkbonk_" + lastSpokenAtMs);
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        ready = false;
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
        }
    }
}
