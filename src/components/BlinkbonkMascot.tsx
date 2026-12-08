import React, { useEffect, useState } from 'react';

export type BlinkbonkMood = 'ready' | 'focused' | 'tired' | 'paused' | 'eyebreak';
export type BlinkbonkGaze = 'center' | 'left' | 'right' | 'near' | 'far';

interface BlinkbonkMascotProps {
  mood: BlinkbonkMood;
  gazeDirection?: BlinkbonkGaze;
  size?: 'sm' | 'md' | 'lg';
  showMessage?: boolean;
}

const QUICK_MESSAGES: Record<BlinkbonkMood, string[]> = {
  ready: [
    "Hi! I'm Blinkbonk. Press Start whenever you're ready.",
    'Tap me anytime! Ready for a calm focus session.',
  ],
  focused: [
    'Nice steady focus! Keep going.',
    "I'm watching over your focus with you.",
  ],
  tired: [
    'Your focus dipped a little. Try a 20s Eye Break!',
    'Remember to blink gently and relax your shoulders.',
  ],
  paused: [
    'Session paused. Take a deep breath.',
    'Resting with you — press Start when ready.',
  ],
  eyebreak: [
    'Follow the glowing circle with your eyes!',
    'Soft blinks help refresh tired eyes.',
  ],
};

export const BlinkbonkMascot: React.FC<BlinkbonkMascotProps> = ({
  mood,
  gazeDirection = 'center',
  size = 'md',
  showMessage = true,
}) => {
  const [isBlinking, setIsBlinking] = useState(false);
  const [tipIndex, setTipIndex] = useState(0);
  const [bouncing, setBouncing] = useState(false);

  // Natural automatic blink loop
  useEffect(() => {
    const interval = window.setInterval(() => {
      setIsBlinking(true);
      window.setTimeout(() => setIsBlinking(false), 150);
    }, 3400);
    return () => window.clearInterval(interval);
  }, []);

  const handleTap = () => {
    setBouncing(true);
    setIsBlinking(true);
    window.setTimeout(() => setIsBlinking(false), 130);
    window.setTimeout(() => setIsBlinking(true), 230);
    window.setTimeout(() => {
      setIsBlinking(false);
      setBouncing(false);
    }, 370);
    setTipIndex((prev) => prev + 1);
  };

  const pupilOffset =
    gazeDirection === 'left'
      ? -3.5
      : gazeDirection === 'right'
        ? 3.5
        : 0;

  const pupilScale =
    gazeDirection === 'near' ? 1.15 : gazeDirection === 'far' ? 0.85 : 1;

  const dimClasses =
    size === 'sm'
      ? 'w-14 h-14'
      : size === 'lg'
        ? 'w-32 h-32'
        : 'w-24 h-24';

  const messages = QUICK_MESSAGES[mood];
  const activeMessage = messages[tipIndex % messages.length];

  const eyesClosed = isBlinking || mood === 'paused';

  return (
    <div className="flex flex-col items-center text-center select-none">
      <button
        type="button"
        onClick={handleTap}
        aria-label="Blinkbonk AI Teddy Bear"
        className={`relative rounded-full p-1 transition-transform duration-200 hover:scale-105 active:scale-95 cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-purple-500 ${
          bouncing ? '-translate-y-1.5' : ''
        }`}
      >
        {/* Subtle purple-blue ambient aura */}
        <div className="absolute inset-1 rounded-full bg-gradient-to-tr from-purple-600/30 to-blue-500/30 blur-lg pointer-events-none" />

        <svg
          viewBox="0 0 120 120"
          className={`relative ${dimClasses} drop-shadow-[0_10px_24px_rgba(15,23,42,0.75)]`}
        >
          <defs>
            <linearGradient id="bbPlush" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#B8845F" />
              <stop offset="100%" stopColor="#855539" />
            </linearGradient>
            <linearGradient id="bbSnout" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#F5DEC9" />
              <stop offset="100%" stopColor="#DFBA98" />
            </linearGradient>
            <linearGradient id="bbHeart" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#A855F7" />
              <stop offset="100%" stopColor="#3B82F6" />
            </linearGradient>
          </defs>

          {/* Left & Right Teddy Ears */}
          <circle cx="29" cy="30" r="15" fill="url(#bbPlush)" />
          <circle cx="29" cy="30" r="8.5" fill="#C084FC" fillOpacity="0.45" />
          <circle cx="91" cy="30" r="15" fill="url(#bbPlush)" />
          <circle cx="91" cy="30" r="8.5" fill="#60A5FA" fillOpacity="0.45" />

          {/* Cozy Body */}
          <ellipse cx="60" cy="96" rx="28" ry="20" fill="url(#bbPlush)" />
          <ellipse cx="60" cy="98" rx="17" ry="13" fill="url(#bbSnout)" fillOpacity="0.9" />

          {/* Glowing Purple-Blue AI Heart Badge on Chest */}
          <path
            d="M60 104 C54 99, 51 95, 51 92 C51 89.5, 53 88, 55.5 88 C57.3 88, 59 89, 60 90.5 C61 89, 62.7 88, 64.5 88 C67 88, 69 89.5, 69 92 C69 95, 66 99, 60 104 Z"
            fill="url(#bbHeart)"
          />

          {/* Cute Little Arms */}
          <ellipse cx="33" cy="91" rx="9" ry="12" transform="rotate(24 33 91)" fill="url(#bbPlush)" />
          <ellipse cx="87" cy="91" rx="9" ry="12" transform="rotate(-24 87 91)" fill="url(#bbPlush)" />

          {/* Round Teddy Head */}
          <circle cx="60" cy="54" r="34" fill="url(#bbPlush)" />

          {/* Rosy Cheeks */}
          <ellipse cx="37" cy="61" rx="5.5" ry="3.2" fill="#F472B6" fillOpacity="0.32" />
          <ellipse cx="83" cy="61" rx="5.5" ry="3.2" fill="#F472B6" fillOpacity="0.32" />

          {/* Cream Snout Patch */}
          <ellipse cx="60" cy="64" rx="15.5" ry="12.5" fill="url(#bbSnout)" />

          {/* Button Nose & Gentle Smile */}
          <ellipse cx="60" cy="59.5" rx="4.6" ry="3.4" fill="#1E1B2E" />
          <ellipse cx="58.6" cy="58.5" rx="1.4" ry="0.9" fill="#FFFFFF" fillOpacity="0.55" />
          <path
            d={
              mood === 'tired'
                ? 'M55 68 Q60 66 65 68'
                : 'M54 66.5 Q60 71.5 66 66.5'
            }
            fill="none"
            stroke="#3B2316"
            strokeWidth="2.2"
            strokeLinecap="round"
          />

          {/* Expressive Eyes (Blink + Gaze + Mood) */}
          {eyesClosed ? (
            <>
              <path
                d="M40 50 Q45 54 50 50"
                fill="none"
                stroke="#1E1B2E"
                strokeWidth="2.8"
                strokeLinecap="round"
              />
              <path
                d="M70 50 Q75 54 80 50"
                fill="none"
                stroke="#1E1B2E"
                strokeWidth="2.8"
                strokeLinecap="round"
              />
            </>
          ) : (
            <>
              <circle cx="45" cy="49" r="5.2" fill="#181826" />
              <circle cx="75" cy="49" r="5.2" fill="#181826" />
              <circle
                cx={45 + pupilOffset}
                cy={48.5}
                r={2.1 * pupilScale}
                fill="#FFFFFF"
              />
              <circle
                cx={75 + pupilOffset}
                cy={48.5}
                r={2.1 * pupilScale}
                fill="#FFFFFF"
              />
              <circle cx={43 + pupilOffset} cy={51} r={0.9} fill="#C4B5FD" />
              <circle cx={73 + pupilOffset} cy={51} r={0.9} fill="#93C5FD" />

              {mood === 'tired' && (
                <>
                  <path d="M39 45.5 L51 47" stroke="#855539" strokeWidth="2.5" strokeLinecap="round" />
                  <path d="M81 45.5 L69 47" stroke="#855539" strokeWidth="2.5" strokeLinecap="round" />
                </>
              )}
            </>
          )}
        </svg>
      </button>

      {showMessage && (
        <div className="mt-2 space-y-0.5 max-w-[230px]">
          <div className="text-xs font-semibold text-purple-300">Blinkbonk</div>
          <p className="text-xs text-slate-300 leading-snug">{activeMessage}</p>
        </div>
      )}
    </div>
  );
};
