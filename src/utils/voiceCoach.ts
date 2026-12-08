// Friendly offline Web Speech AI Coach mirroring Android TextToSpeech VoiceCoach

class WebVoiceCoach {
  private muted = false;
  private lastSpokenAt = 0;
  private listener: ((text: string) => void) | null = null;

  setMuted(muted: boolean) {
    this.muted = muted;
    if (muted && typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
  }

  isMuted(): boolean {
    return this.muted;
  }

  onSpeak(cb: ((text: string) => void) | null) {
    this.listener = cb;
  }

  speakSessionStart() {
    this.speak("Let's start! Show me your beautiful eyes!", true);
  }

  speakTopperPraise() {
    this.speak('Wah! Tu to Topper hai!', false);
  }

  speakBlinkReminder() {
    this.speak('Aankhein dukh rahi hai? Thoda paani pi le!', false);
  }

  speakWaterEyeReminder() {
    this.speak('Aankhein dukh rahi hai? Thoda paani pi le!', false);
  }

  speakGoodFocus() {
    this.speak('Wah! Tu to Topper hai! Keep going!', false);
  }

  speakSmartBreak() {
    this.speak('Time for a 20 second eye break, look far away', true);
  }

  speakBrowLoadPrompt() {
    this.speak('This topic looks tough! Take a small break', false);
  }

  speakFatigueDrop(dropPercent: number) {
    const pct = Math.max(15, dropPercent);
    this.speak(`Aankhein dukh rahi hai? Thoda paani pi le! Focus dropped ${pct} percent.`, false);
  }

  speakLookAwayAngry10s() {
    this.speak('Oye! Kaha dekh rahi hai? Wapas aa!', true);
  }

  speakLookingAway() {
    this.speak('Oye! Kaha dekh rahi hai? Wapas aa!', false);
  }

  speakIntruderAlert() {
    this.speak('Someone is behind you', true);
  }

  speakSessionSummary(avgFocusPercent: number, totalBlinks: number) {
    this.speak(
      `Party time! Great job! Your focus was ${avgFocusPercent} percent, you blinked ${totalBlinks} times`,
      true
    );
  }

  speak(text: string, priority = false) {
    if (!text.trim()) return;
    const now = Date.now();
    if (!priority && now - this.lastSpokenAt < 3500) return;

    this.lastSpokenAt = now;
    if (this.listener) {
      this.listener(text);
    }

    if (this.muted) return;
    if (typeof window === 'undefined' || !('speechSynthesis' in window)) return;

    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text);
      utter.pitch = 1.18;
      utter.rate = 0.98;
      utter.volume = 1.0;

      const voices = window.speechSynthesis.getVoices();
      const friendly =
        voices.find(
          (v) =>
            v.lang.toLowerCase().startsWith('en') &&
            /(samantha|karen|victoria|zira|female|google us english|aria|jenny)/i.test(v.name)
        ) || voices.find((v) => v.lang.toLowerCase().startsWith('en'));

      if (friendly) {
        utter.voice = friendly;
      }
      window.speechSynthesis.speak(utter);
    } catch {
      // Speech synthesis may be blocked before user gesture on some browsers
    }
  }
}

export const voiceCoach = new WebVoiceCoach();
