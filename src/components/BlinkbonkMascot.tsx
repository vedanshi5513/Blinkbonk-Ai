import React, { useEffect, useState } from 'react';

interface BlinkbonkMascotProps {
  iconOnly?: boolean;
  winking?: boolean;
  sizeClass?: string;
}

/**
 * Cute Blinkbonk teddy bear holding a purple-rimmed clock, winking with one eye closed.
 * Matches Android's TeddyBearClockView 1:1.
 */
export const BlinkbonkMascot: React.FC<BlinkbonkMascotProps> = ({
  iconOnly = false,
  winking = true,
  sizeClass = 'w-36 h-36',
}) => {
  const [extraBlink, setExtraBlink] = useState(false);

  useEffect(() => {
    const timer = window.setInterval(() => {
      setExtraBlink(true);
      window.setTimeout(() => setExtraBlink(false), 160);
    }, 3600);
    return () => window.clearInterval(timer);
  }, []);

  const leftClosed = extraBlink;
  const rightClosed = winking || extraBlink;

  return (
    <svg
      viewBox="0 0 120 120"
      className={`${sizeClass} select-none drop-shadow-[0_6px_14px_rgba(109,40,217,0.18)]`}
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
          {/* Ears */}
          <circle cx="31" cy="31" r="15" fill="url(#teddyFur)" />
          <circle cx="31" cy="31" r="8.5" fill="#F5C2D7" />
          <circle cx="89" cy="31" r="15" fill="url(#teddyFur)" />
          <circle cx="89" cy="31" r="8.5" fill="#F5C2D7" />
          {/* Head */}
          <circle cx="60" cy="60" r="36" fill="url(#teddyFur)" />
          {/* Cheeks */}
          <ellipse cx="36" cy="67" rx="6" ry="3.6" fill="#F48FB1" fillOpacity="0.48" />
          <ellipse cx="84" cy="67" rx="6" ry="3.6" fill="#F48FB1" fillOpacity="0.48" />
          {/* Snout */}
          <ellipse cx="60" cy="70" rx="16" ry="12.5" fill="#FDEBD8" />
          {/* Left eye open */}
          <circle cx="46" cy="54" r="4.8" fill="#2B1E3E" />
          <circle cx="44.5" cy="52.4" r="1.7" fill="#FFFFFF" />
          {/* Right eye winking */}
          <path
            d="M68 55 Q74 49.5 80 55"
            fill="none"
            stroke="#2B1E3E"
            strokeWidth="3.2"
            strokeLinecap="round"
          />
          {/* Nose & smile */}
          <ellipse cx="60" cy="65" rx="4.6" ry="3.3" fill="#2B1E3E" />
          <path
            d="M53.5 72.5 Q60 77.5 66.5 72.5"
            fill="none"
            stroke="#2B1E3E"
            strokeWidth="2.5"
            strokeLinecap="round"
          />
        </>
      ) : (
        <>
          {/* Body */}
          <ellipse cx="60" cy="89" rx="27" ry="23" fill="url(#teddyFur)" />
          <ellipse cx="60" cy="91" rx="16.5" ry="15.5" fill="#FDEBD8" />

          {/* Ears */}
          <circle cx="34" cy="22" r="13.5" fill="url(#teddyFur)" />
          <circle cx="34" cy="22" r="7.5" fill="#F5C2D7" />
          <circle cx="86" cy="22" r="13.5" fill="url(#teddyFur)" />
          <circle cx="86" cy="22" r="7.5" fill="#F5C2D7" />

          {/* Head */}
          <circle cx="60" cy="44" r="31" fill="url(#teddyFur)" />

          {/* Cheeks */}
          <ellipse cx="40" cy="51" rx="5.2" ry="3.2" fill="#F48FB1" fillOpacity="0.48" />
          <ellipse cx="80" cy="51" rx="5.2" ry="3.2" fill="#F48FB1" fillOpacity="0.48" />

          {/* Snout */}
          <ellipse cx="60" cy="53.5" rx="14" ry="10.5" fill="#FDEBD8" />

          {/* Left eye */}
          {leftClosed ? (
            <path
              d="M43 40 Q48 35 53 40"
              fill="none"
              stroke="#2B1E3E"
              strokeWidth="3"
              strokeLinecap="round"
            />
          ) : (
            <>
              <circle cx="48" cy="39.5" r="4.2" fill="#2B1E3E" />
              <circle cx="46.8" cy="38.2" r="1.5" fill="#FFFFFF" />
            </>
          )}

          {/* Right eye (winking!) */}
          {rightClosed ? (
            <path
              d="M67 40 Q72 34.5 77 40"
              fill="none"
              stroke="#2B1E3E"
              strokeWidth="3"
              strokeLinecap="round"
            />
          ) : (
            <>
              <circle cx="72" cy="39.5" r="4.2" fill="#2B1E3E" />
              <circle cx="70.8" cy="38.2" r="1.5" fill="#FFFFFF" />
            </>
          )}

          {/* Nose & happy smile */}
          <ellipse cx="60" cy="49" rx="4.2" ry="3" fill="#2B1E3E" />
          <path
            d="M54 55.5 Q60 60 66 55.5"
            fill="none"
            stroke="#2B1E3E"
            strokeWidth="2.4"
            strokeLinecap="round"
          />

          {/* Cute Purple-Rimmed Clock held in front */}
          <circle cx="60" cy="89" r="17" fill="#7C3AED" />
          <circle cx="60" cy="89" r="13.2" fill="#FAF5FF" />
          <line
            x1="60"
            y1="89"
            x2="60"
            y2="80"
            stroke="#6D28D9"
            strokeWidth="2.6"
            strokeLinecap="round"
          />
          <line
            x1="60"
            y1="89"
            x2="67"
            y2="92"
            stroke="#6D28D9"
            strokeWidth="2.6"
            strokeLinecap="round"
          />
          <circle cx="60" cy="89" r="2.2" fill="#7C3AED" />

          {/* Teddy Paws hugging the clock */}
          <ellipse cx="38.5" cy="88" rx="8.5" ry="7.5" fill="url(#teddyFur)" />
          <ellipse cx="81.5" cy="88" rx="8.5" ry="7.5" fill="url(#teddyFur)" />
        </>
      )}
    </svg>
  );
};
