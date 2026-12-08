import React, { useEffect, useState } from 'react';
import type { TeddyCostume } from '../utils/signalMath';

export type TeddyMood = 'dancing' | 'happy' | 'yawning' | 'angry' | 'tired' | 'party';

interface BlinkbonkMascotProps {
  iconOnly?: boolean;
  winking?: boolean;
  mood?: TeddyMood;
  costume?: TeddyCostume;
  sizeClass?: string;
  onTap?: () => void;
}

/**
 * Live animated Blinkbonk teddy mascot supporting Dancing, Party Hat,
 * Sleepy Yawning, Cute Angry, Tired Water-Reminder, Happy Winking,
 * and unlockable Teddy Shop costumes (Sunglasses, Crown, Hoodie).
 */
export const BlinkbonkMascot: React.FC<BlinkbonkMascotProps> = ({
  iconOnly = false,
  winking = true,
  mood = 'happy',
  costume = 'none',
  sizeClass = 'w-36 h-36',
  onTap,
}) => {
  const [extraBlink, setExtraBlink] = useState(false);
  const [tapPop, setTapPop] = useState(false);

  useEffect(() => {
    const timer = window.setInterval(() => {
      setExtraBlink(true);
      window.setTimeout(() => setExtraBlink(false), 160);
    }, 3400);
    return () => window.clearInterval(timer);
  }, []);

  const handleTap = () => {
    setTapPop(true);
    window.setTimeout(() => setTapPop(false), 450);
    if (onTap) onTap();
  };

  const animClass = iconOnly
    ? ''
    : mood === 'party'
    ? 'animate-teddy-party'
    : mood === 'dancing'
    ? 'animate-teddy-dance'
    : mood === 'angry'
    ? 'animate-teddy-angry'
    : mood === 'yawning'
    ? 'animate-teddy-yawn'
    : 'animate-teddy-idle';

  const leftClosed = extraBlink;
  const rightClosed = winking || extraBlink;

  const svg = (
    <svg
      viewBox="0 0 120 124"
      className={`${sizeClass} ${animClass} ${
        tapPop ? 'scale-110' : ''
      } select-none transition-transform duration-150 drop-shadow-[0_10px_18px_rgba(124,58,237,0.32)]`}
      aria-label="Blinkbonk Teddy Bear"
    >
      <defs>
        <linearGradient id="teddyFur" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#D49562" />
          <stop offset="100%" stopColor="#AF6F3D" />
        </linearGradient>
      </defs>

      {iconOnly ? (
        <>
          <circle cx="31" cy="33" r="15" fill="url(#teddyFur)" />
          <circle cx="31" cy="33" r="8.5" fill="#F5C2D7" />
          <circle cx="89" cy="33" r="15" fill="url(#teddyFur)" />
          <circle cx="89" cy="33" r="8.5" fill="#F5C2D7" />
          <circle cx="60" cy="62" r="36" fill="url(#teddyFur)" />
          <ellipse cx="36" cy="69" rx="6" ry="3.6" fill="#F48FB1" fillOpacity="0.52" />
          <ellipse cx="84" cy="69" rx="6" ry="3.6" fill="#F48FB1" fillOpacity="0.52" />
          <ellipse cx="60" cy="72" rx="16" ry="12.5" fill="#FDEBD8" />
          <circle cx="46" cy="56" r="4.8" fill="#2B1E3E" />
          <circle cx="44.5" cy="54.4" r="1.7" fill="#FFFFFF" />
          <path d="M68 57 Q74 51.5 80 57" fill="none" stroke="#2B1E3E" strokeWidth="3.2" strokeLinecap="round" />
          <ellipse cx="60" cy="67" rx="4.6" ry="3.3" fill="#2B1E3E" />
          <path d="M53.5 74.5 Q60 79.5 66.5 74.5" fill="none" stroke="#2B1E3E" strokeWidth="2.5" strokeLinecap="round" />
        </>
      ) : (
        <>
          {/* Party Hat */}
          {mood === 'party' && costume !== 'crown' && (
            <g>
              <polygon points="60,2 45,23 75,23" fill="#8B5CF6" stroke="#FBBF24" strokeWidth="1.8" />
              <circle cx="60" cy="3" r="4" fill="#FBBF24" />
            </g>
          )}

          {/* Purple Hoodie Halo behind head */}
          {costume === 'hoodie' && (
            <circle cx="60" cy="48" r="35" fill="#7C3AED" stroke="#C084FC" strokeWidth="1.6" />
          )}

          {/* Body */}
          {costume === 'hoodie' ? (
            <>
              <ellipse cx="60" cy="92" rx="28.5" ry="23.5" fill="#7C3AED" />
              <ellipse cx="60" cy="94" rx="15.5" ry="14.5" fill="#FDEBD8" />
              <line x1="51" y1="73" x2="49" y2="85" stroke="#DDD6FE" strokeWidth="2" strokeLinecap="round" />
              <line x1="69" y1="73" x2="71" y2="85" stroke="#DDD6FE" strokeWidth="2" strokeLinecap="round" />
            </>
          ) : (
            <>
              <ellipse cx="60" cy="92" rx="27" ry="23" fill="url(#teddyFur)" />
              <ellipse cx="60" cy="94" rx="16.5" ry="15.5" fill="#FDEBD8" />
            </>
          )}

          {/* Ears */}
          <circle cx="34" cy="26" r="13.5" fill="url(#teddyFur)" />
          <circle cx="34" cy="26" r="7.5" fill="#F5C2D7" />
          <circle cx="86" cy="26" r="13.5" fill="url(#teddyFur)" />
          <circle cx="86" cy="26" r="7.5" fill="#F5C2D7" />

          {/* Head */}
          <circle cx="60" cy="48" r="30.5" fill="url(#teddyFur)" />

          {/* Golden Crown */}
          {costume === 'crown' && (
            <g>
              <polygon
                points="42,22 45,6 53,15 60,4 67,15 75,6 78,22"
                fill="#FBBF24"
                stroke="#F59E0B"
                strokeWidth="1.6"
                strokeLinejoin="round"
              />
              <circle cx="60" cy="15" r="2.8" fill="#8B5CF6" />
            </g>
          )}

          {/* Cheeks (extra rosy when angry) */}
          <ellipse
            cx="40"
            cy="55"
            rx="5.6"
            ry="3.4"
            fill={mood === 'angry' ? '#FB7185' : '#F48FB1'}
            fillOpacity={mood === 'angry' ? 0.85 : 0.52}
          />
          <ellipse
            cx="80"
            cy="55"
            rx="5.6"
            ry="3.4"
            fill={mood === 'angry' ? '#FB7185' : '#F48FB1'}
            fillOpacity={mood === 'angry' ? 0.85 : 0.52}
          />

          {/* Snout */}
          <ellipse cx="60" cy="57.5" rx="14" ry="10.5" fill="#FDEBD8" />

          {/* Eyes or Sunglasses */}
          {costume === 'sunglasses' ? (
            <g>
              <rect x="38" y="37" width="19" height="12.5" rx="4.5" fill="#1E1B4B" stroke="#A855F7" strokeWidth="2.2" />
              <rect x="63" y="37" width="19" height="12.5" rx="4.5" fill="#1E1B4B" stroke="#A855F7" strokeWidth="2.2" />
              <line x1="57" y1="42" x2="63" y2="42" stroke="#A855F7" strokeWidth="2.4" />
              <line x1="41" y1="40.5" x2="46" y2="40.5" stroke="#E9D5FF" strokeWidth="1.4" strokeLinecap="round" />
              <line x1="66" y1="40.5" x2="71" y2="40.5" stroke="#E9D5FF" strokeWidth="1.4" strokeLinecap="round" />
            </g>
          ) : mood === 'dancing' || mood === 'party' ? (
            <>
              <path d="M42.5 44.5 Q48 37.5 53.5 44.5" fill="none" stroke="#2B1E3E" strokeWidth="3.2" strokeLinecap="round" />
              <path d="M66.5 44.5 Q72 37.5 77.5 44.5" fill="none" stroke="#2B1E3E" strokeWidth="3.2" strokeLinecap="round" />
            </>
          ) : mood === 'yawning' || mood === 'tired' ? (
            <>
              <path d="M43 43 Q48 47.5 53 43" fill="none" stroke="#2B1E3E" strokeWidth="2.8" strokeLinecap="round" />
              <path d="M67 43 Q72 47.5 77 43" fill="none" stroke="#2B1E3E" strokeWidth="2.8" strokeLinecap="round" />
            </>
          ) : (
            <>
              {leftClosed ? (
                <path d="M43 44 Q48 39 53 44" fill="none" stroke="#2B1E3E" strokeWidth="3" strokeLinecap="round" />
              ) : (
                <>
                  <circle cx="48" cy="43.5" r="4.2" fill="#2B1E3E" />
                  <circle cx="46.8" cy="42.2" r="1.5" fill="#FFFFFF" />
                </>
              )}
              {rightClosed && mood !== 'angry' ? (
                <path d="M67 44 Q72 38.5 77 44" fill="none" stroke="#2B1E3E" strokeWidth="3" strokeLinecap="round" />
              ) : (
                <>
                  <circle cx="72" cy="43.5" r="4.2" fill="#2B1E3E" />
                  <circle cx="70.8" cy="42.2" r="1.5" fill="#FFFFFF" />
                </>
              )}
              {mood === 'angry' && (
                <>
                  <line x1="42" y1="36" x2="53" y2="40" stroke="#2B1E3E" strokeWidth="3" strokeLinecap="round" />
                  <line x1="78" y1="36" x2="67" y2="40" stroke="#2B1E3E" strokeWidth="3" strokeLinecap="round" />
                </>
              )}
            </>
          )}

          {/* Cute nose */}
          <ellipse cx="60" cy="53" rx="4.2" ry="3" fill="#2B1E3E" />

          {/* Mouth per mood */}
          {mood === 'yawning' ? (
            <ellipse cx="60" cy="61.5" rx="4.5" ry="5.5" fill="#2B1E3E" />
          ) : mood === 'angry' || mood === 'tired' ? (
            <path d="M54 62.5 Q60 58 66 62.5" fill="none" stroke="#2B1E3E" strokeWidth="2.5" strokeLinecap="round" />
          ) : (
            <path d="M53.5 59 Q60 64.5 66.5 59" fill="none" stroke="#2B1E3E" strokeWidth="2.5" strokeLinecap="round" />
          )}

          {/* Purple-rimmed clock */}
          <circle cx="60" cy="92" r="16.5" fill="#7C3AED" />
          <circle cx="60" cy="92" r="12.8" fill="#FAF5FF" />
          <line x1="60" y1="92" x2="60" y2="83.5" stroke="#6D28D9" strokeWidth="2.6" strokeLinecap="round" />
          <line x1="60" y1="92" x2="66.5" y2="95" stroke="#6D28D9" strokeWidth="2.6" strokeLinecap="round" />
          <circle cx="60" cy="92" r="2.2" fill="#7C3AED" />

          {/* Paws */}
          {mood === 'dancing' || mood === 'party' ? (
            <>
              <ellipse
                cx="26"
                cy="76"
                rx="8.5"
                ry="7.2"
                fill={costume === 'hoodie' ? '#7C3AED' : 'url(#teddyFur)'}
                transform="rotate(-24 26 76)"
              />
              <ellipse
                cx="94"
                cy="76"
                rx="8.5"
                ry="7.2"
                fill={costume === 'hoodie' ? '#7C3AED' : 'url(#teddyFur)'}
                transform="rotate(24 94 76)"
              />
            </>
          ) : (
            <>
              <ellipse cx="38.5" cy="91" rx="8.5" ry="7.5" fill={costume === 'hoodie' ? '#7C3AED' : 'url(#teddyFur)'} />
              <ellipse cx="81.5" cy="91" rx="8.5" ry="7.5" fill={costume === 'hoodie' ? '#7C3AED' : 'url(#teddyFur)'} />
            </>
          )}

          {/* Extra live cues */}
          {(mood === 'dancing' || mood === 'party') && (
            <>
              <circle cx="17" cy="30" r="2.6" fill="#FBBF24" />
              <circle cx="103" cy="27" r="3" fill="#F472B6" />
              <circle cx="101" cy="54" r="2.2" fill="#34D399" />
            </>
          )}
          {mood === 'yawning' && (
            <text x="89" y="25" fill="#C4B5FD" fontSize="12" fontWeight="bold">
              zZ
            </text>
          )}
          {mood === 'tired' && (
            <path d="M35 45 C32 49 32 52.5 35 52.5 C38 52.5 38 49 35 45 Z" fill="#38BDF8" />
          )}
          {tapPop && (
            <path
              d="M93 20 C93 17 97 17 97 20 C97 17 101 17 101 20 C101 24 97 27 97 27 C97 27 93 24 93 20 Z"
              fill="#F472B6"
            />
          )}
        </>
      )}
    </svg>
  );

  if (onTap) {
    return (
      <button
        type="button"
        onClick={handleTap}
        className="cursor-pointer focus:outline-none focus-visible:ring-2 focus-visible:ring-[#A855F7] rounded-full"
        aria-label="High-five Blinkbonk Teddy"
      >
        {svg}
      </button>
    );
  }
  return svg;
};
