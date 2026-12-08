export type ActivityGuardState =
  | 'FOCUSED'
  | 'NOTES_MAKING'
  | 'DISTRACTED'
  | 'INTRUDER'
  | 'PAUSED';

export type AlertType =
  | 'NONE'
  | 'FATIGUE_DROP'
  | 'BROW_LOAD'
  | 'DISTRACTION'
  | 'INTRUDER';

export interface SignalInputs {
  ear: number; // 0.14 - 0.36
  blinkRatePerMin: number; // 8 - 34
  blinkDurationMs: number; // 110 - 380
  browTension: number; // 0.0 - 1.0
  headYawDeg: number; // -55 to 55
  headPitchDeg: number; // -30 to 50 (+ = looking down)
  faceCount: number; // 0 to 4
  cameraPaused: boolean;
  sensitivity: number; // 0.6 to 1.4
  browSustainedSec: number; // simulated seconds of high brow load
  missingFaceSec: number; // simulated seconds face absent
}

export interface EngineSnapshot {
  ear: number;
  blinkRatePerMin: number;
  blinkDurationMs: number;
  browTension: number;
  headYawDeg: number;
  headPitchDeg: number;
  faceCount: number;
  fatigueIndex: number; // 0..1
  focusScore: number; // 0..1
  gestureCode: 0 | 1 | 2;
  guardState: ActivityGuardState;
  alertType: AlertType;
  alertMessage: string;
  blockMinutes: number;
  breakMinutes: number;
}

export function evaluateSignalModel(
  input: SignalInputs,
  gestureCode: 0 | 1 | 2 = 0
): EngineSnapshot {
  if (input.cameraPaused) {
    return {
      ear: input.ear,
      blinkRatePerMin: input.blinkRatePerMin,
      blinkDurationMs: input.blinkDurationMs,
      browTension: input.browTension,
      headYawDeg: input.headYawDeg,
      headPitchDeg: input.headPitchDeg,
      faceCount: input.faceCount,
      fatigueIndex: 0.15,
      focusScore: 0.85,
      gestureCode: 0,
      guardState: 'PAUSED',
      alertType: 'NONE',
      alertMessage: '',
      blockMinutes: 25,
      breakMinutes: 5,
    };
  }

  // Matches C++ SignalEngine fatigue & focus math
  const perclosProxy = Math.max(0, Math.min(1, (0.28 - input.ear) / 0.12));
  const blinkDurFatigue = Math.max(0, Math.min(1, (input.blinkDurationMs - 180) / 220));
  const blinkRateFatigue = Math.max(0, Math.min(1, (input.blinkRatePerMin - 20) / 18));

  const fatigueIndex = Math.max(
    0,
    Math.min(
      1,
      0.4 * perclosProxy +
        0.25 * blinkDurFatigue +
        0.15 * blinkRateFatigue +
        0.2 * input.browTension
    )
  );

  const yawPenalty =
    Math.max(0, Math.min(1, (Math.abs(input.headYawDeg) - 22) / 25)) * 0.45;
  const focusScore =
    input.faceCount === 0
      ? 0.2
      : Math.max(0, Math.min(1, 1 - (0.75 * fatigueIndex + yawPenalty)));

  let guardState: ActivityGuardState = 'FOCUSED';
  let alertType: AlertType = 'NONE';
  let alertMessage = '';

  const fatigueTrigger = 0.58 / input.sensitivity;
  const browTrigger = 0.62 / input.sensitivity;

  if (input.faceCount > 1) {
    guardState = 'INTRUDER';
    alertType = 'INTRUDER';
    alertMessage = `Intruder Alert: Screen ke paas ${input.faceCount} faces dikhe!`;
  } else if (input.faceCount === 0) {
    guardState = input.missingFaceSec >= 3 ? 'DISTRACTED' : 'FOCUSED';
    if (input.missingFaceSec >= 3) {
      alertType = 'DISTRACTION';
      alertMessage = 'Face 3s se missing hai — wapas lecture par dhyaan dein.';
    }
  } else if (
    input.headPitchDeg >= 15 &&
    input.headPitchDeg <= 45 &&
    Math.abs(input.headYawDeg) <= 30
  ) {
    // F4: Notes making suppresses all distraction & fatigue alerts
    guardState = 'NOTES_MAKING';
  } else if (Math.abs(input.headYawDeg) > 30) {
    guardState = 'DISTRACTED';
    alertType = 'DISTRACTION';
    alertMessage = 'Head distraction detected — screen par wapas aayein.';
  } else if (fatigueIndex >= fatigueTrigger || focusScore <= 0.62) {
    const dropPct = Math.max(22, Math.round((1 - focusScore) * 100));
    alertType = 'FATIGUE_DROP';
    const brk = fatigueIndex >= 0.7 ? 10 : 7;
    alertMessage = `Aapka focus ${dropPct}% kam ho gaya hai, ${brk} min break lein.`;
  } else if (input.browTension >= browTrigger && input.browSustainedSec >= 90) {
    alertType = 'BROW_LOAD';
    alertMessage = 'Topic bhari lag raha hai, chhota break?';
  }

  // F5: Adaptive block length shrinking under high fatigue
  let blockMinutes = 25;
  let breakMinutes = 5;
  if (fatigueIndex >= 0.7) {
    blockMinutes = 15;
    breakMinutes = 10;
  } else if (fatigueIndex >= 0.55) {
    blockMinutes = 20;
    breakMinutes = 7;
  }

  return {
    ear: input.ear,
    blinkRatePerMin: input.blinkRatePerMin,
    blinkDurationMs: input.blinkDurationMs,
    browTension: input.browTension,
    headYawDeg: input.headYawDeg,
    headPitchDeg: input.headPitchDeg,
    faceCount: input.faceCount,
    fatigueIndex,
    focusScore,
    gestureCode,
    guardState,
    alertType,
    alertMessage,
    blockMinutes,
    breakMinutes,
  };
}
