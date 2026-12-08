import React, { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  Coins,
  Droplets,
  Eye,
  Flame,
  Layers,
  Minimize2,
  PartyPopper,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { BlinkbonkMascot, type TeddyMood } from './BlinkbonkMascot';
import { ConfettiBurst } from './ConfettiBurst';
import {
  TEDDY_COSTUMES,
  type CognitiveLoadLevel,
  type EyeStrainLevel,
  type FocusMode,
  type FocusSessionRecord,
  type GoalPlannerState,
  type TeddyCostume,
} from '../utils/signalMath';
import { soundFx } from '../utils/soundFx';
import { voiceCoach } from '../utils/voiceCoach';

interface FocusTrackerViewProps {
  sessionCount: number;
  selectedMode: FocusMode;
  voiceMuted: boolean;
  gameXp: number;
  coins: number;
  ownedCostumes: TeddyCostume[];
  equippedCostume: TeddyCostume;
  onAddXp: (delta: number) => void;
  onAddCoins: (delta: number) => void;
  onSelectCostume: (costumeId: Exclude<TeddyCostume, 'none'>, price: number) => boolean;
  goalPlanner: GoalPlannerState;
  onUpdateGoalPlanner: (next: GoalPlannerState) => void;
  onSelectMode: (mode: FocusMode) => void;
  onSaveSession: (record: FocusSessionRecord) => void;
  onTriggerEyeBreak: () => void;
}

const MODE_LABELS: Record<FocusMode, 'Study' | 'Screen' | 'Break'> = {
  STUDY: 'Study',
  SCREEN: 'Screen',
  BREAK: 'Break',
};

export const FocusTrackerView: React.FC<FocusTrackerViewProps> = ({
  sessionCount,
  selectedMode,
  voiceMuted,
  gameXp,
  coins,
  ownedCostumes,
  equippedCostume,
  onAddXp,
  onAddCoins,
  onSelectCostume,
  goalPlanner,
  onUpdateGoalPlanner,
  onSelectMode,
  onSaveSession,
  onTriggerEyeBreak,
}) => {
  const [sessionActive, setSessionActive] = useState(false);
  const [floatingStealth, setFloatingStealth] = useState(false);
  const [floatingExpanded, setFloatingExpanded] = useState(false);
  const [partySummary, setPartySummary] = useState<{ avgFocus: number; blinks: number; xp: number; coins: number } | null>(null);
  const [confettiActive, setConfettiActive] = useState(false);
  const [shopNotice, setShopNotice] = useState<string | null>(null);

  const [focusPercent, setFocusPercent] = useState(92);
  const [blinkRate, setBlinkRate] = useState(0);
  const [totalBlinks, setTotalBlinks] = useState(0);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [comboMultiplier, setComboMultiplier] = useState(1);

  const [teddyMood, setTeddyMood] = useState<TeddyMood>('happy');
  const [teddyQuote, setTeddyQuote] = useState<string>('Tap me for a High-Five! +5 XP');
  const [statusText, setStatusText] = useState<string>('Looking at screen...');
  const [headlineText, setHeadlineText] = useState<string>("Wow! You're a Superstar!");
  const [eyeStrain, setEyeStrain] = useState<EyeStrainLevel>('Low');
  const [cognitiveLoad, setCognitiveLoad] = useState<CognitiveLoadLevel>('Low');
  const [fatigueWarning, setFatigueWarning] = useState(false);
  const [intruderAlert, setIntruderAlert] = useState(false);
  const [blockMinutes, setBlockMinutes] = useState(25);
  const [breakMinutes, setBreakMinutes] = useState(5);
  const [blockAdapted, setBlockAdapted] = useState(false);
  const [coachBubble, setCoachBubble] = useState<string | null>(null);
  const [cameraReady, setCameraReady] = useState(false);
  const [demoOverride, setDemoOverride] = useState<TeddyMood | null>(null);

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const sampleCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const prevLumaRef = useRef<number[] | null>(null);

  const modeRef = useRef<FocusMode>(selectedMode);
  modeRef.current = selectedMode;
  const demoOverrideRef = useRef<TeddyMood | null>(null);
  demoOverrideRef.current = demoOverride;

  const blinkCountRef = useRef<number>(0);
  const lastBlinkSecRef = useRef<number>(0);
  const lastBlinkSpokenSecRef = useRef<number>(-999);
  const goodFocusStreakSecRef = useRef<number>(0);
  const lastPraiseSecRef = useRef<number>(-999);
  const pitchDownSecRef = useRef<number>(0);
  const lastLoadSpokenSecRef = useRef<number>(-999);
  const lastFatigueSpokenSecRef = useRef<number>(-999);
  const lastAngry10sSpokenSecRef = useRef<number>(-999);
  const lastDistractedSpokenSecRef = useRef<number>(-999);
  const distractionStartSecRef = useRef<number | null>(null);
  const elapsedSecRef = useRef<number>(0);
  const focusSumRef = useRef<number>(0);
  const focusSamplesRef = useRef<number>(0);
  const focusWindow30sRef = useRef<number[]>([]);
  const hasSeenFaceRef = useRef<boolean>(false);
  const focusRef = useRef<number>(92);
  focusRef.current = focusPercent;

  const level = Math.max(1, Math.floor(gameXp / 100) + 1);
  const xpIntoLevel = gameXp % 100;
  const levelRank = level >= 5 ? 'Focus Legend' : level >= 3 ? 'Superstar' : 'Study Buddy';
  const prevLevelRef = useRef<number>(level);

  useEffect(() => {
    if (level > prevLevelRef.current) {
      setConfettiActive(true);
      soundFx.playPartyFanfare();
      setTeddyMood('party');
      setTeddyQuote(`Level Up! Welcome to Level ${level}!`);
      window.setTimeout(() => setConfettiActive(false), 3200);
    }
    prevLevelRef.current = level;
  }, [level]);

  useEffect(() => {
    voiceCoach.setMuted(voiceMuted);
    soundFx.setMuted(voiceMuted);
  }, [voiceMuted]);

  useEffect(() => {
    voiceCoach.onSpeak((text) => setCoachBubble(text));
    return () => {
      voiceCoach.onSpeak(null);
      stopCamera();
    };
  }, []);

  useEffect(() => {
    if (!coachBubble) return;
    const t = window.setTimeout(() => setCoachBubble(null), 5000);
    return () => window.clearTimeout(t);
  }, [coachBubble]);

  const stopCamera = () => {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    setCameraReady(false);
    prevLumaRef.current = null;
  };

  const smoothFocus30s = (instantSample: number): number => {
    const buf = focusWindow30sRef.current;
    buf.push(Math.max(20, Math.min(100, instantSample)));
    if (buf.length > 30) {
      buf.shift();
    }
    const avg = buf.reduce((acc, v) => acc + v, 0) / buf.length;
    return Math.max(20, Math.min(100, Math.round(avg)));
  };

  useEffect(() => {
    if (!sessionActive) {
      if (demoOverride) return;
      if (selectedMode === 'BREAK') {
        setStatusText('Taking a break...');
        setHeadlineText('Sleepy stretch time!');
        setTeddyMood('yawning');
        setTeddyQuote('Break time! Stretch and sip some water!');
      } else if (!partySummary) {
        setStatusText(selectedMode === 'STUDY' ? 'Ready in Study Mode' : 'Looking at screen...');
        setHeadlineText("Wow! You're a Superstar!");
        setTeddyMood('happy');
        setTeddyQuote('Tap me for a High-Five! +5 XP');
      }
      return;
    }

    const timer = window.setInterval(() => {
      elapsedSecRef.current += 1;
      const elapsed = elapsedSecRef.current;
      setElapsedSec(elapsed);
      const mode = modeRef.current;

      // Award +2 XP every 10s of active session scaled by combo
      if (elapsed > 0 && elapsed % 10 === 0 && mode !== 'BREAK') {
        onAddXp(2 * (focusRef.current > 85 ? 2 : 1));
      }
      // Award +5 Coins every 60s of active study/screen focus
      if (elapsed > 0 && elapsed % 60 === 0 && mode !== 'BREAK') {
        onAddCoins(5);
      }

      if (demoOverrideRef.current) {
        return;
      }

      // 20-minute (1200s) Smart Break reminder
      if (mode !== 'BREAK' && elapsed > 0 && elapsed % 1200 === 0) {
        voiceCoach.speakSmartBreak();
        onTriggerEyeBreak();
      }

      if (mode === 'BREAK') {
        distractionStartSecRef.current = null;
        pitchDownSecRef.current = 0;
        setStatusText('Taking a break...');
        setHeadlineText('Yawn... relax & recharge');
        setTeddyMood('yawning');
        setTeddyQuote('Break time! Stretch and sip some water!');
        setEyeStrain('Low');
        setCognitiveLoad('Low');
        setFatigueWarning(false);
        focusSumRef.current += focusRef.current;
        focusSamplesRef.current += 1;
        return;
      }

      let facePresent = true;
      let headPitchDown = false;

      if (cameraReady && videoRef.current && videoRef.current.readyState >= 2) {
        if (!sampleCanvasRef.current) {
          const c = document.createElement('canvas');
          c.width = 32;
          c.height = 24;
          sampleCanvasRef.current = c;
        }
        const ctx = sampleCanvasRef.current.getContext('2d', { willReadFrequently: true });
        if (ctx) {
          ctx.drawImage(videoRef.current, 0, 0, 32, 24);
          const data = ctx.getImageData(0, 0, 32, 24).data;
          const luma: number[] = [];
          let brightSum = 0;
          let topBright = 0;
          let bottomBright = 0;

          for (let y = 0; y < 24; y++) {
            for (let x = 0; x < 32; x++) {
              const i = (y * 32 + x) * 4;
              const lum = 0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2];
              luma.push(lum);
              brightSum += lum;
              if (y < 10) topBright += lum;
              else if (y > 13) bottomBright += lum;
            }
          }

          const avgBright = brightSum / luma.length;
          if (avgBright < 14) {
            facePresent = false;
          } else {
            hasSeenFaceRef.current = true;
            let motion = 0;
            if (prevLumaRef.current && prevLumaRef.current.length === luma.length) {
              for (let i = 0; i < luma.length; i++) {
                motion += Math.abs(luma[i] - prevLumaRef.current[i]);
              }
              motion /= luma.length;
            }
            if (motion >= 2.6 && motion <= 15) {
              blinkCountRef.current += 1;
              lastBlinkSecRef.current = elapsed;
            }
            headPitchDown = mode === 'STUDY' && motion >= 0.8 && motion <= 5.5 && bottomBright >= topBright * 0.92;
          }
          prevLumaRef.current = luma;
        }
      } else {
        hasSeenFaceRef.current = true;
        if (elapsed % 4 === 0) {
          blinkCountRef.current += 1;
          lastBlinkSecRef.current = elapsed;
        }
      }

      const totalB = blinkCountRef.current;
      setTotalBlinks(totalB);

      const noBlinkSec = Math.max(0, elapsed - lastBlinkSecRef.current);
      const mins = Math.max(0.25, elapsed / 60);
      const rate = Math.round(totalB / mins);
      setBlinkRate(rate);

      let nextStrain: EyeStrainLevel = 'Low';
      if (noBlinkSec >= 10 || (elapsed >= 20 && rate < 7)) {
        nextStrain = 'High';
      } else if (noBlinkSec >= 7 || (elapsed >= 20 && rate < 12)) {
        nextStrain = 'Medium';
      }
      setEyeStrain(nextStrain);

      // Simple Cognitive Load derived from blink rate + smoothed focus (no brow tension)
      let nextCog: CognitiveLoadLevel = 'Low';
      if (nextStrain === 'High' || (elapsed >= 20 && (rate < 8 || focusRef.current < 65))) {
        nextCog = 'High';
      } else if (nextStrain === 'Medium' || (elapsed >= 15 && (rate < 12 || focusRef.current < 78))) {
        nextCog = 'Medium';
      }
      setCognitiveLoad(nextCog);

      if (nextCog === 'High' && elapsed >= 25 && elapsed - lastLoadSpokenSecRef.current >= 120) {
        lastLoadSpokenSecRef.current = elapsed;
        voiceCoach.speakCognitiveLoadPrompt();
      }

      if (nextStrain === 'High' && blockMinutes > 15) {
        setBlockMinutes((b) => Math.max(15, b - 5));
        setBreakMinutes((r) => Math.min(10, r + 2));
        setBlockAdapted(true);
      }

      const lowBlinkWarn = (elapsed >= 25 && rate < 8) || nextStrain === 'High';
      setFatigueWarning(lowBlinkWarn);
      if (lowBlinkWarn && elapsed - lastFatigueSpokenSecRef.current >= 180) {
        lastFatigueSpokenSecRef.current = elapsed;
        voiceCoach.speakFatigueDrop(28);
      }

      if (noBlinkSec >= 10 && elapsed - lastBlinkSpokenSecRef.current >= 24) {
        lastBlinkSpokenSecRef.current = elapsed;
        voiceCoach.speakBlinkReminder();
      }

      if (!hasSeenFaceRef.current && !facePresent) {
        setStatusText('Show your face to start');
        setHeadlineText('Show your face to start');
        setTeddyMood('happy');
        setTeddyQuote('Show me your face so we can play!');
        return;
      }

      // Notes Making (> 5s pitch down) -> Always counts as FOCUSED
      if (headPitchDown && facePresent) {
        pitchDownSecRef.current += 1;
        distractionStartSecRef.current = null;
        const smoothed = smoothFocus30s(94);
        setFocusPercent(smoothed);
        setComboMultiplier((c) => Math.min(5, c + (elapsed % 15 === 0 ? 1 : 0)));
        setStatusText(pitchDownSecRef.current > 5 ? 'Writing Notes...' : 'Reading...');
        setHeadlineText("Wow! You're a Superstar!");
        setTeddyMood('dancing');
        setTeddyQuote("Wow! You're a Superstar!");
        focusSumRef.current += smoothed;
        focusSamplesRef.current += 1;
        goodFocusStreakSecRef.current += 1;
        if (goodFocusStreakSecRef.current >= 120 && elapsed - lastPraiseSecRef.current >= 300) {
          lastPraiseSecRef.current = elapsed;
          voiceCoach.speakGoodFocus();
        }
        return;
      } else {
        pitchDownSecRef.current = 0;
      }

      // Looking Away: 10s Cute Angry Teddy + Voice AI; >30s Focus drop via 30s moving average
      if (!facePresent) {
        if (distractionStartSecRef.current === null) {
          distractionStartSecRef.current = elapsed;
        }
        const awaySec = elapsed - distractionStartSecRef.current;
        if (awaySec < 10) {
          const smoothed = smoothFocus30s(focusRef.current);
          setFocusPercent(smoothed);
          setStatusText('Looking away (grace)...');
          setHeadlineText('Stay with Teddy!');
          setTeddyMood('happy');
          setTeddyQuote('Where did you go? Look back!');
          focusSumRef.current += smoothed;
          focusSamplesRef.current += 1;
        } else if (awaySec < 30) {
          setComboMultiplier(1);
          const smoothed = smoothFocus30s(Math.max(70, focusRef.current - 1));
          setFocusPercent(smoothed);
          setStatusText('Hey! Come back!');
          setHeadlineText('Hey! Where are you looking?');
          setTeddyMood('angry');
          setTeddyQuote('Hey! Where are you looking? Come back!');
          focusSumRef.current += smoothed;
          focusSamplesRef.current += 1;
          if (elapsed - lastAngry10sSpokenSecRef.current >= 35) {
            lastAngry10sSpokenSecRef.current = elapsed;
            soundFx.playAlertBoop();
            voiceCoach.speakLookAwayAngry10s();
          }
        } else {
          goodFocusStreakSecRef.current = 0;
          setComboMultiplier(1);
          const smoothed = smoothFocus30s(42);
          setFocusPercent(smoothed);
          setStatusText('Distracted...');
          setHeadlineText('Hey! Where are you looking?');
          setTeddyMood('angry');
          setTeddyQuote('Hey! Where are you looking? Come back!');
          focusSumRef.current += smoothed;
          focusSamplesRef.current += 1;
          if (elapsed - lastDistractedSpokenSecRef.current >= 60) {
            lastDistractedSpokenSecRef.current = elapsed;
            voiceCoach.speakLookingAway();
          }
        }
        return;
      }

      distractionStartSecRef.current = null;
      const instantFocus = lowBlinkWarn ? 76 : 94;
      const nextScore = smoothFocus30s(instantFocus);
      setFocusPercent(nextScore);
      setComboMultiplier(nextScore > 85 ? Math.min(5, Math.max(2, Math.floor(elapsed / 20) + 1)) : 1);

      if (lowBlinkWarn) {
        setStatusText('Blinks low · Eyes tired');
        setHeadlineText('Your eyes look tired!');
        setTeddyMood('tired');
        setTeddyQuote('Your eyes look tired! Drink some water!');
      } else if (nextScore > 85) {
        setStatusText(
          nextCog === 'High' ? 'This topic looks tough! Take a small break' : 'Looking at screen...'
        );
        setHeadlineText("Wow! You're a Superstar!");
        setTeddyMood('dancing');
        setTeddyQuote("Wow! You're a Superstar!");
      } else {
        setStatusText('Looking at screen...');
        setHeadlineText('Sleepy focus vibes...');
        setTeddyMood('yawning');
        setTeddyQuote("Yawn... let's stretch and blink!");
      }

      focusSumRef.current += nextScore;
      focusSamplesRef.current += 1;

      if (nextScore >= 80) {
        goodFocusStreakSecRef.current += 1;
        if (goodFocusStreakSecRef.current >= 120 && elapsed - lastPraiseSecRef.current >= 300) {
          lastPraiseSecRef.current = elapsed;
          voiceCoach.speakGoodFocus();
        }
      } else {
        goodFocusStreakSecRef.current = 0;
      }
    }, 1000);

    return () => window.clearInterval(timer);
  }, [sessionActive, cameraReady, selectedMode, blockMinutes, onTriggerEyeBreak, onAddXp, onAddCoins, demoOverride, partySummary]);

  const startSessionFlow = async (goFloating: boolean) => {
    elapsedSecRef.current = 0;
    blinkCountRef.current = 0;
    lastBlinkSecRef.current = 0;
    lastBlinkSpokenSecRef.current = -999;
    goodFocusStreakSecRef.current = 0;
    lastPraiseSecRef.current = -999;
    pitchDownSecRef.current = 0;
    lastLoadSpokenSecRef.current = -999;
    lastFatigueSpokenSecRef.current = -999;
    lastAngry10sSpokenSecRef.current = -999;
    lastDistractedSpokenSecRef.current = -999;
    distractionStartSecRef.current = null;
    focusSumRef.current = 0;
    focusSamplesRef.current = 0;
    focusWindow30sRef.current = [92, 92, 92];
    hasSeenFaceRef.current = false;

    setDemoOverride(null);
    setPartySummary(null);
    setConfettiActive(false);
    setElapsedSec(0);
    setTotalBlinks(0);
    setComboMultiplier(2);
    setEyeStrain('Low');
    setCognitiveLoad('Low');
    setFatigueWarning(false);
    setIntruderAlert(false);
    setBlockAdapted(false);
    setBlockMinutes(25);
    setBreakMinutes(5);
    setTeddyMood('dancing');
    setTeddyQuote("Wow! You're a Superstar!");
    setHeadlineText("Wow! You're a Superstar!");
    setSessionActive(true);
    if (goFloating) setFloatingStealth(true);

    soundFx.playPop();
    voiceCoach.speakSessionStart();

    if (navigator.mediaDevices?.getUserMedia) {
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: 'user', width: { ideal: 640 }, height: { ideal: 480 } },
          audio: false,
        });
        streamRef.current = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
        }
        setCameraReady(true);
      } catch {
        setCameraReady(false);
      }
    }
  };

  const stopSessionFlow = () => {
    const finalBlinks = blinkCountRef.current;
    const avg =
      focusSamplesRef.current > 0
        ? Math.round(focusSumRef.current / focusSamplesRef.current)
        : focusPercent;

    const earnedXp = 50 + Math.round(avg * 0.25);
    const earnedCoins = 25;
    onAddXp(earnedXp);
    onAddCoins(earnedCoins);
    soundFx.playPartyFanfare();
    voiceCoach.speakSessionSummary(avg, finalBlinks);

    const addMins = Math.max(1, Math.round(elapsedSecRef.current / 60));
    onUpdateGoalPlanner({
      ...goalPlanner,
      completedMinutes: goalPlanner.completedMinutes + (elapsedSecRef.current >= 2 ? addMins : 0),
    });

    if (elapsedSecRef.current >= 2) {
      const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
      const now = new Date();
      onSaveSession({
        id: `session-${Date.now()}`,
        timestamp: now.getTime(),
        dateLabel: days[now.getDay()],
        hour: now.getHours(),
        mode: MODE_LABELS[selectedMode],
        subject: goalPlanner.subject,
        durationSeconds: elapsedSecRef.current,
        avgFocus: avg,
        totalBlinks: finalBlinks,
        eyeStrain,
      });
    }

    stopCamera();
    setDemoOverride(null);
    setSessionActive(false);
    setFloatingStealth(false);
    setFloatingExpanded(false);
    setComboMultiplier(1);
    setTeddyMood('party');
    setTeddyQuote('Party time! You did it!');
    setHeadlineText('Party time! You did it!');
    setStatusText('Session complete!');
    setPartySummary({ avgFocus: avg, blinks: finalBlinks, xp: earnedXp, coins: earnedCoins });
    setConfettiActive(true);
    window.setTimeout(() => setConfettiActive(false), 3200);
  };

  // Interactive demo triggers so users can play with every Teddy reaction immediately
  const triggerDemoReaction = (kind: 'superstar' | 'sleepy' | 'angry' | 'tired' | 'party') => {
    setPartySummary(null);
    if (kind === 'superstar') {
      setDemoOverride('dancing');
      setFocusPercent(95);
      setComboMultiplier(4);
      setEyeStrain('Low');
      setFatigueWarning(false);
      setTeddyMood('dancing');
      setTeddyQuote("Wow! You're a Superstar!");
      setHeadlineText("Wow! You're a Superstar!");
      setStatusText('High Focus >85% · Dancing!');
      soundFx.playPop();
      voiceCoach.speakSuperstarPraise();
    } else if (kind === 'sleepy') {
      setDemoOverride('yawning');
      setFocusPercent(74);
      setComboMultiplier(1);
      setEyeStrain('Medium');
      setFatigueWarning(false);
      setTeddyMood('yawning');
      setTeddyQuote("Yawn... let's stretch and blink!");
      setHeadlineText('Sleepy focus vibes...');
      setStatusText('Focus Medium · Yawning');
    } else if (kind === 'angry') {
      setDemoOverride('angry');
      setFocusPercent(79);
      setComboMultiplier(1);
      setTeddyMood('angry');
      setTeddyQuote('Hey! Where are you looking? Come back!');
      setHeadlineText('Hey! Where are you looking?');
      setStatusText('Looked away >10s!');
      soundFx.playAlertBoop();
      voiceCoach.speakLookAwayAngry10s();
    } else if (kind === 'tired') {
      setDemoOverride('tired');
      setEyeStrain('High');
      setFatigueWarning(true);
      setTeddyMood('tired');
      setTeddyQuote('Your eyes look tired! Drink some water!');
      setHeadlineText('Your eyes look tired!');
      setStatusText('Low blink rate · Hydrate!');
      soundFx.playAlertBoop();
      voiceCoach.speakWaterEyeReminder();
    } else {
      setDemoOverride('party');
      setTeddyMood('party');
      setTeddyQuote('Party time! You did it!');
      setHeadlineText('Party time! You did it!');
      setStatusText('Confetti Celebration!');
      setPartySummary({ avgFocus: focusPercent, blinks: Math.max(totalBlinks, 24), xp: 50, coins: 25 });
      onAddXp(50);
      onAddCoins(25);
      soundFx.playPartyFanfare();
      voiceCoach.speakSessionSummary(focusPercent, Math.max(totalBlinks, 24));
      setConfettiActive(true);
      window.setTimeout(() => setConfettiActive(false), 3200);
    }
  };

  const handleTapTeddy = () => {
    soundFx.playPop();
    onAddXp(5);
    onAddCoins(2);
    setTeddyQuote('Hehe! High-five! +5 XP & +2 Coins!');
    if (!sessionActive && demoOverride) {
      setDemoOverride(null);
    }
  };

  const handleDrinkWaterBoost = () => {
    soundFx.playPop();
    onAddXp(15);
    onAddCoins(5);
    setDemoOverride(null);
    setFatigueWarning(false);
    setEyeStrain('Low');
    setTeddyMood('dancing');
    setTeddyQuote("Yay! Fresh eyes! You're a Superstar!");
    setHeadlineText("Wow! You're a Superstar!");
  };

  const triggerIntruderDemo = () => {
    setIntruderAlert((prev) => {
      const next = !prev;
      if (next) {
        setTeddyMood('angry');
        setTeddyQuote('Hey! Someone is peeking behind you!');
        soundFx.playAlertBoop();
        voiceCoach.speakIntruderAlert();
      } else {
        setTeddyMood('happy');
      }
      return next;
    });
  };

  const handleShopPurchase = (id: Exclude<TeddyCostume, 'none'>, name: string, price: number) => {
    const owned = ownedCostumes.includes(id);
    const ok = onSelectCostume(id, price);
    if (!ok) {
      setShopNotice(`Need ${price} Coins! Keep studying to earn more.`);
    } else if (!owned) {
      soundFx.playPop();
      setShopNotice(`Unlocked & equipped ${name}!`);
    } else {
      soundFx.playPop();
      setShopNotice(equippedCostume === id ? `Took off ${name}.` : `Wearing ${name}!`);
    }
    window.setTimeout(() => setShopNotice(null), 2400);
  };

  const radius = 88;
  const circumference = 2 * Math.PI * radius;
  const strokeOffset = circumference - (circumference * focusPercent) / 100;
  const waitingForFace = statusText === 'Show your face to start';
  const distracted = statusText === 'Distracted...' || teddyMood === 'angry';

  const doneHours = (goalPlanner.completedMinutes + (sessionActive ? elapsedSec / 60 : 0)) / 60;
  const goalPct = Math.min(100, Math.round((doneHours / Math.max(1, goalPlanner.targetHours)) * 100));

  const badgeTone = (levelStr: 'Low' | 'Medium' | 'High') => {
    if (levelStr === 'High') return 'text-rose-300';
    if (levelStr === 'Medium') return 'text-amber-300';
    return 'text-emerald-300';
  };

  // Stealth Floating Bubble View
  if (floatingStealth) {
    return (
      <div className="max-w-md mx-auto w-full flex flex-col gap-3">
        <ConfettiBurst active={confettiActive} />
        <video ref={videoRef} autoPlay playsInline muted className="hidden" />

        <div className="relative rounded-[28px] bg-[#140D2A] border border-[#33245E] p-5 min-h-[460px] flex flex-col justify-between overflow-hidden shadow-2xl">
          <div className="self-end flex flex-col items-end gap-2 z-20">
            <button
              type="button"
              onClick={() => setFloatingExpanded((e) => !e)}
              onDoubleClick={() => setFloatingStealth(false)}
              className="px-4 py-2 rounded-full bg-[#1A0B2E]/95 border border-[#8B5CF6] shadow-[0_8px_24px_rgba(139,92,246,0.4)] flex items-center gap-2 cursor-pointer"
            >
              <span
                className={`w-2.5 h-2.5 rounded-full ${
                  intruderAlert ? 'bg-rose-500 animate-ping' : 'bg-emerald-400'
                }`}
              />
              <span className="text-xs font-extrabold text-white font-display whitespace-nowrap tabular-nums">
                Focus {focusPercent}% • Blinks {blinkRate}/min
              </span>
            </button>

            {floatingExpanded && (
              <div className="w-64 rounded-2xl bg-[#1B1236]/95 border border-[#8B5CF6]/60 p-3.5 shadow-xl space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-white font-display">
                    Blinkbonk Stealth Overlay
                  </span>
                  <span className="text-[10px] font-semibold text-purple-300">{teddyMood}</span>
                </div>
                <p className="text-xs text-purple-200 font-semibold">“{teddyQuote}”</p>
                <p className="text-[10px] font-semibold text-purple-300/80">
                  Head Nod = Snooze 5m · Double Blink = Break
                </p>
                <div className="grid grid-cols-3 gap-1.5">
                  <button
                    type="button"
                    onClick={() => setFloatingStealth(false)}
                    className="py-1.5 rounded-full bg-[#7C3AED] text-white text-[11px] font-bold cursor-pointer"
                  >
                    Open App
                  </button>
                  <button
                    type="button"
                    onClick={onTriggerEyeBreak}
                    className="py-1.5 rounded-full bg-[#2E2057] text-purple-200 text-[11px] font-bold cursor-pointer"
                  >
                    Break
                  </button>
                  <button
                    type="button"
                    onClick={stopSessionFlow}
                    className="py-1.5 rounded-full bg-rose-900 text-rose-100 text-[11px] font-bold cursor-pointer"
                  >
                    Stop
                  </button>
                </div>
              </div>
            )}
          </div>

          {intruderAlert && (
            <div className="rounded-2xl bg-rose-950/95 border border-rose-500 px-4 py-2.5 text-center">
              <div className="text-xs font-extrabold text-white">
                Someone behind you! Privacy Alert
              </div>
            </div>
          )}

          <div className="my-auto rounded-2xl bg-[#1E143B] border border-[#33245E] p-5 text-center space-y-2.5">
            <div className="text-xs font-bold text-purple-300">
              YouTube / PDF Reader Active
            </div>
            <p className="text-sm font-bold text-white font-display">
              {goalPlanner.subject} · Stealth Mode ({comboMultiplier}x Combo)
            </p>
            <p className="text-xs text-purple-200/80 leading-relaxed">
              No camera preview on screen. Teddy watches silently in the background and cheers you on.
            </p>
            <p className="text-[11px] font-semibold text-purple-300 pt-1">
              Tap floating pill to expand · Double-tap pill to return
            </p>
          </div>

          <button
            type="button"
            onClick={() => setFloatingStealth(false)}
            className="w-full py-2.5 rounded-full bg-[#2E2057] text-purple-200 text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer"
          >
            <Minimize2 className="w-3.5 h-3.5" />
            <span>Return to Blinkbonk App</span>
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-md mx-auto w-full flex flex-col gap-3">
      <ConfettiBurst active={confettiActive} />
      <video ref={videoRef} autoPlay playsInline muted className="hidden" />

      {/* Privacy Status Line */}
      <div className="flex items-center justify-center gap-1.5 text-emerald-300 text-xs font-bold font-display">
        <ShieldCheck className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
        <span>100% Offline · No Video Saved · Local Processing</span>
      </div>

      {/* Multi-Face RED Privacy Alert Banner */}
      {intruderAlert && (
        <div className="rounded-2xl bg-rose-950/95 border border-rose-500 px-4 py-2.5 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 text-xs font-extrabold text-white">
            <AlertTriangle className="w-4 h-4 text-rose-400 shrink-0" />
            <span>Someone behind you! Privacy Alert</span>
          </div>
          <button
            type="button"
            onClick={() => setIntruderAlert(false)}
            className="text-[11px] font-bold text-rose-200 underline cursor-pointer"
          >
            Dismiss
          </button>
        </div>
      )}

      {/* Fatigue / Drink Water Banner */}
      {(fatigueWarning || teddyMood === 'tired') && !intruderAlert && (
        <div className="rounded-2xl bg-amber-950/90 border border-amber-500/70 px-4 py-2 flex items-center justify-between gap-2">
          <span className="text-xs font-bold text-amber-200">
            Your eyes look tired! Drink some water!
          </span>
          <button
            type="button"
            onClick={handleDrinkWaterBoost}
            className="px-3 py-1 rounded-full bg-sky-500 hover:bg-sky-400 text-slate-950 text-[11px] font-extrabold flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Droplets className="w-3 h-3" />
            <span>Sip Water +15 XP</span>
          </button>
        </div>
      )}

      {/* Party Celebration Card on Session Complete */}
      {partySummary && (
        <div className="rounded-[24px] bg-gradient-to-br from-[#3B1E75] to-[#1E123D] border border-[#A855F7] p-4 space-y-2.5 shadow-xl">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-amber-300 font-extrabold text-sm font-display">
              <PartyPopper className="w-4 h-4 shrink-0" />
              <span>Party time! You did it!</span>
            </div>
            <span className="text-xs font-extrabold text-emerald-300 tabular-nums">
              +{partySummary.xp} XP · +{partySummary.coins} Coins
            </span>
          </div>
          <div className="text-xs text-purple-100 tabular-nums">
            Avg Focus: {partySummary.avgFocus}% · Blinks: {partySummary.blinks} · Teddy is dancing!
          </div>
          <button
            type="button"
            onClick={() => {
              setPartySummary(null);
              setTeddyMood('happy');
              setTeddyQuote('Ready for next round! Tap Start!');
            }}
            className="w-full py-2 rounded-full bg-[#8B5CF6] hover:bg-[#7C3AED] text-white text-xs font-bold cursor-pointer"
          >
            Play Next Round
          </button>
        </div>
      )}

      {/* Game HUD Strip (Level, XP bar, Coins, Combo Multiplier) */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-2xl px-4 py-2.5 flex items-center justify-between gap-3">
        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between text-xs font-bold font-display">
            <span className="text-amber-300 truncate">
              Lv {level} · {levelRank}
            </span>
            <span className="text-purple-200 tabular-nums">{gameXp} XP</span>
          </div>
          <div className="mt-1 h-1.5 w-full rounded-full bg-[#2E2057] overflow-hidden">
            <div
              className="h-full rounded-full bg-gradient-to-r from-amber-400 to-[#A855F7] transition-all duration-300"
              style={{ width: `${xpIntoLevel}%` }}
            />
          </div>
        </div>
        <div className="flex items-center gap-2.5 text-xs font-extrabold font-display whitespace-nowrap shrink-0 tabular-nums">
          <span className="flex items-center gap-1 text-amber-300">
            <Coins className="w-3.5 h-3.5" />
            <span>{coins}</span>
          </span>
          <span className="flex items-center gap-1 text-pink-300">
            <Flame className="w-3.5 h-3.5 text-amber-400" />
            <span>{comboMultiplier}x</span>
          </span>
        </div>
      </div>

      {/* 3 Modes Selector */}
      <div className="grid grid-cols-3 gap-1.5 bg-[#1B1236] border border-[#33245E] p-1 rounded-full">
        {(
          [
            ['STUDY', 'Study Mode'],
            ['SCREEN', 'Screen Mode'],
            ['BREAK', 'Break Mode'],
          ] as const
        ).map(([modeId, label]) => {
          const active = selectedMode === modeId;
          return (
            <button
              key={modeId}
              type="button"
              onClick={() => onSelectMode(modeId)}
              className={`py-2 px-2 rounded-full text-xs font-bold font-display transition-all cursor-pointer ${
                active
                  ? 'bg-[#7C3AED] text-white shadow-md'
                  : 'text-purple-300 hover:text-white'
              }`}
            >
              {label}
            </button>
          );
        })}
      </div>

      {/* Voice AI Live Speech Toast */}
      {coachBubble && (
        <div className="bg-[#241747] border border-[#8B5CF6]/70 rounded-2xl px-4 py-2 flex items-center gap-2.5">
          {voiceMuted ? (
            <VolumeX className="w-4 h-4 text-slate-400 shrink-0" />
          ) : (
            <Volume2 className="w-4 h-4 text-[#C084FC] shrink-0" />
          )}
          <p className="text-xs font-bold text-purple-100 leading-snug">
            “{coachBubble}”
          </p>
        </div>
      )}

      {/* Main Game Stage: Alive Teddy + Speech Bubble + Focus Ring */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[30px] px-5 py-4 shadow-[0_18px_42px_-12px_rgba(124,58,237,0.38)] flex flex-col items-center text-center">
        {/* Teddy's Live Speech Bubble */}
        <div className="relative bg-[#3B2870] border border-[#A855F7] rounded-2xl px-4 py-2 mb-2 max-w-[290px]">
          <p className="text-xs font-extrabold text-white font-display leading-snug">
            “{teddyQuote}”
          </p>
        </div>

        <div className="text-[11px] font-bold text-purple-300 mb-1.5">
          {statusText} · Mood: {teddyMood}
        </div>

        <div className="relative w-44 h-44 flex items-center justify-center mb-1">
          <svg className="w-44 h-44 -rotate-90" viewBox="0 0 210 210">
            <defs>
              <linearGradient id="ringPurpleDark" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stopColor="#C084FC" />
                <stop offset="100%" stopColor="#7C3AED" />
              </linearGradient>
            </defs>
            <circle cx="105" cy="105" r={radius} fill="none" stroke="#2E2057" strokeWidth="12" />
            <circle
              cx="105"
              cy="105"
              r={radius}
              fill="none"
              stroke={
                teddyMood === 'angry'
                  ? '#F43F5E'
                  : waitingForFace || distracted
                  ? '#475569'
                  : 'url(#ringPurpleDark)'
              }
              strokeWidth="12"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={strokeOffset}
              className="transition-all duration-500"
            />
          </svg>

          <div className="absolute inset-0 flex items-center justify-center">
            <BlinkbonkMascot
              mood={teddyMood}
              costume={equippedCostume}
              winking={!waitingForFace && !distracted && !intruderAlert}
              sizeClass="w-32 h-32"
              onTap={handleTapTeddy}
            />
          </div>
        </div>

        <h2 className="text-base font-bold text-purple-200 font-display">{headlineText}</h2>

        <div className="text-5xl font-extrabold text-white font-display tabular-nums tracking-tight my-0.5">
          {focusPercent}%
        </div>

        <p className="text-xs text-slate-400 font-medium tabular-nums">
          Blinks: {totalBlinks} · Tap Teddy to High-Five (+5 XP · +2 Coins)
        </p>

        {/* Unboxed Eye Strain & Cognitive Load Metadata */}
        <div className="mt-2.5 flex items-center justify-center gap-2 text-xs font-bold font-display">
          <span className={badgeTone(eyeStrain)}>Eye Strain: {eyeStrain}</span>
          <span className="text-purple-400" aria-hidden="true">·</span>
          <span className={badgeTone(cognitiveLoad)}>Cognitive Load: {cognitiveLoad}</span>
        </div>

        {/* Interactive Teddy Mood & Reaction Playground */}
        <div className="mt-3 pt-2.5 border-t border-[#33245E] w-full space-y-1.5">
          <div className="text-[11px] font-bold text-purple-300 flex items-center justify-center gap-1">
            <Sparkles className="w-3 h-3 text-amber-300" />
            <span>Play &amp; Test Teddy Reactions</span>
          </div>
          <div className="flex flex-wrap items-center justify-center gap-1.5">
            {(
              [
                ['superstar', 'Superstar >85%'],
                ['sleepy', 'Sleepy'],
                ['angry', '10s Away'],
                ['tired', 'Low Blink'],
                ['party', 'Party!'],
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                onClick={() => triggerDemoReaction(id)}
                className="px-2.5 py-1 rounded-full bg-[#251948] hover:bg-[#3B2870] border border-[#4C3592] text-purple-100 text-[11px] font-bold cursor-pointer"
              >
                {label}
              </button>
            ))}
          </div>
          {sessionActive && (
            <button
              type="button"
              onClick={triggerIntruderDemo}
              className="mt-1 text-[11px] font-semibold text-purple-300/80 hover:text-purple-100 underline cursor-pointer"
            >
              {intruderAlert ? 'Clear Multi-Face Guard' : 'Test Multi-Face Privacy Alert'}
            </button>
          )}
        </div>
      </div>

      {/* 3 Stat Cards */}
      <div className="grid grid-cols-3 gap-2.5">
        <div className="bg-[#1B1236] border border-[#33245E] rounded-[20px] py-3 px-2 text-center">
          <div className="text-lg font-extrabold text-white tabular-nums font-display">
            {focusPercent}%
          </div>
          <div className="text-[11px] font-semibold text-purple-300">Focus</div>
        </div>

        <div className="bg-[#1B1236] border border-[#33245E] rounded-[20px] py-3 px-2 text-center">
          <div className="text-lg font-extrabold text-white tabular-nums font-display">
            {sessionCount}
          </div>
          <div className="text-[11px] font-semibold text-purple-300">Sessions</div>
        </div>

        <div className="bg-[#1B1236] border border-[#33245E] rounded-[20px] py-3 px-2 text-center">
          <div className="text-lg font-extrabold text-white tabular-nums font-display">
            {blinkRate}/min
          </div>
          <div className="text-[11px] font-semibold text-purple-300">Blink Rate</div>
        </div>
      </div>

      {/* AI Adaptive Study Goal Planner */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[24px] p-4 space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <div className="text-xs font-extrabold text-white font-display">
            Goal: {goalPlanner.subject} - {goalPlanner.targetHours}{' '}
            {goalPlanner.targetHours === 1 ? 'Hour' : 'Hours'}
          </div>
          <div className="text-xs font-bold text-purple-300 tabular-nums">
            {doneHours.toFixed(1)} / {goalPlanner.targetHours.toFixed(1)} Hours done
          </div>
        </div>

        <div className="h-2 w-full rounded-full bg-[#2E2057] overflow-hidden">
          <div
            className="h-full rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#C084FC] transition-all duration-500"
            style={{ width: `${goalPct}%` }}
          />
        </div>

        <div className={`text-[11px] font-semibold ${blockAdapted ? 'text-amber-300' : 'text-purple-300'}`}>
          {blockAdapted
            ? `AI adapted: ${blockMinutes}m focus / ${breakMinutes}m rest (eyes tired)`
            : `Adaptive Block: ${blockMinutes}m focus / ${breakMinutes}m rest`}
        </div>

        <div className="grid grid-cols-4 gap-1.5 pt-0.5">
          {['Physics', 'Maths', 'Coding', 'Reading'].map((sub) => (
            <button
              key={sub}
              type="button"
              onClick={() => onUpdateGoalPlanner({ ...goalPlanner, subject: sub })}
              className={`py-1.5 rounded-full text-[11px] font-bold cursor-pointer ${
                goalPlanner.subject === sub
                  ? 'bg-[#7C3AED] text-white'
                  : 'bg-[#251948] text-purple-300'
              }`}
            >
              {sub}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-4 gap-1.5">
          {[1, 2, 3, 4].map((hrs) => (
            <button
              key={hrs}
              type="button"
              onClick={() => onUpdateGoalPlanner({ ...goalPlanner, targetHours: hrs })}
              className={`py-1 rounded-full text-[11px] font-bold cursor-pointer ${
                goalPlanner.targetHours === hrs
                  ? 'bg-[#7C3AED] text-white'
                  : 'bg-[#251948] text-purple-300'
              }`}
            >
              {hrs}h
            </button>
          ))}
        </div>
      </div>

      {/* Teddy Shop Card */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[24px] p-4 space-y-2">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 text-xs font-extrabold text-white font-display">
            <ShoppingBag className="w-3.5 h-3.5 text-[#C084FC]" />
            <span>Teddy Shop · Dress Up Blinkbonk</span>
          </div>
          <span className="text-xs font-bold text-amber-300 tabular-nums">{coins} Coins</span>
        </div>

        {shopNotice && (
          <div className="text-[11px] font-bold text-emerald-300">{shopNotice}</div>
        )}

        <div className="grid grid-cols-3 gap-1.5">
          {TEDDY_COSTUMES.map((item) => {
            const owned = ownedCostumes.includes(item.id);
            const equipped = equippedCostume === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => handleShopPurchase(item.id, item.name, item.price)}
                className={`py-2 px-2 rounded-full text-[11px] font-bold cursor-pointer transition-colors ${
                  equipped
                    ? 'bg-[#7C3AED] text-white shadow-md'
                    : owned
                    ? 'bg-[#2E2057] text-purple-100'
                    : 'bg-[#251948] text-purple-300 hover:bg-[#33245E]'
                }`}
              >
                {equipped ? `${item.name} ✓` : owned ? `Wear ${item.name}` : `${item.name} · ${item.price}c`}
              </button>
            );
          })}
        </div>
      </div>

      {/* Dual Action CTA Buttons: Start Session & Start Floating */}
      <div className="grid grid-cols-2 gap-2.5">
        <button
          type="button"
          onClick={() => (sessionActive ? stopSessionFlow() : startSessionFlow(false))}
          className="min-h-[52px] rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#6D28D9] hover:from-[#7C3AED] hover:to-[#5B21B6] text-white text-sm font-bold font-display shadow-[0_12px_28px_-6px_rgba(139,92,246,0.45)] transition-all active:scale-[0.98] cursor-pointer flex items-center justify-center gap-1.5"
        >
          <Eye className="w-4 h-4" />
          <span>{sessionActive ? 'Complete & Party' : 'Start Session'}</span>
        </button>

        <button
          type="button"
          onClick={() => (sessionActive ? setFloatingStealth(true) : startSessionFlow(true))}
          className="min-h-[52px] rounded-full bg-[#251948] hover:bg-[#2E2057] border border-[#8B5CF6] text-purple-100 text-sm font-bold font-display transition-all active:scale-[0.98] cursor-pointer flex items-center justify-center gap-1.5"
        >
          <Layers className="w-4 h-4 text-[#A855F7]" />
          <span>{sessionActive ? 'Float Pill' : 'Start Floating'}</span>
        </button>
      </div>
    </div>
  );
};
