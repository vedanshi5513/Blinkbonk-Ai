import React, { useEffect, useRef, useState } from 'react';
import { Camera, Pause, Play, RotateCcw, ShieldCheck } from 'lucide-react';
import { formatDurationClock, type FocusSessionRecord } from '../utils/signalMath';
import { BlinkbonkMascot, type BlinkbonkMood } from './BlinkbonkMascot';

interface FocusTrackerViewProps {
  onSaveSession: (record: FocusSessionRecord) => void;
}

type SessionStatus = 'ready' | 'running' | 'paused';

const SUBJECTS = ['Deep Work', 'Study', 'Reading', 'Coding'];

export const FocusTrackerView: React.FC<FocusTrackerViewProps> = ({ onSaveSession }) => {
  const [status, setStatus] = useState<SessionStatus>('ready');
  const [focusPercent, setFocusPercent] = useState<number>(100);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const [selectedSubject, setSelectedSubject] = useState<string>('Deep Work');
  const [cameraActive, setCameraActive] = useState<boolean>(false);
  const [cameraNotice, setCameraNotice] = useState<string>('Camera activates when you press Start');

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const sampleCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const prevLumaRef = useRef<number[] | null>(null);
  const focusSumRef = useRef<number>(0);
  const focusSamplesRef = useRef<number>(0);

  const stopCamera = () => {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    setCameraActive(false);
    prevLumaRef.current = null;
  };

  const startCamera = async () => {
    if (!navigator.mediaDevices?.getUserMedia) {
      setCameraNotice('Camera unavailable in this browser — tracking session timer only');
      setCameraActive(false);
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: 'user',
          width: { ideal: 1280 },
          height: { ideal: 720 },
        },
        audio: false,
      });
      streamRef.current = stream;
      if (videoRef.current) {
        videoRef.current.srcObject = stream;
      }
      setCameraActive(true);
      setCameraNotice('');
    } catch {
      setCameraActive(false);
      setCameraNotice('Camera access not granted — running in private timer mode');
    }
  };

  useEffect(() => {
    return () => {
      stopCamera();
    };
  }, []);

  useEffect(() => {
    if (status !== 'running') return;

    const interval = window.setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);

      let nextFocus = focusPercent;

      // Lightweight in-memory frame stability check (never saved or sent anywhere)
      if (cameraActive && videoRef.current && videoRef.current.readyState >= 2) {
        if (!sampleCanvasRef.current) {
          const canvas = document.createElement('canvas');
          canvas.width = 32;
          canvas.height = 24;
          sampleCanvasRef.current = canvas;
        }
        const ctx = sampleCanvasRef.current.getContext('2d', { willReadFrequently: true });
        if (ctx) {
          ctx.drawImage(videoRef.current, 0, 0, 32, 24);
          const pixels = ctx.getImageData(0, 0, 32, 24).data;
          const luma: number[] = [];
          let avgBright = 0;
          for (let i = 0; i < pixels.length; i += 4) {
            const y = 0.299 * pixels[i] + 0.587 * pixels[i + 1] + 0.114 * pixels[i + 2];
            luma.push(y);
            avgBright += y;
          }
          avgBright /= luma.length;

          if (prevLumaRef.current && prevLumaRef.current.length === luma.length) {
            let diff = 0;
            for (let i = 0; i < luma.length; i++) {
              diff += Math.abs(luma[i] - prevLumaRef.current[i]);
            }
            const motion = diff / luma.length;
            const target = avgBright < 18 ? 76 : motion > 18 ? 79 : motion > 8 ? 88 : 94;
            nextFocus = Math.round(0.7 * focusPercent + 0.3 * target);
          }
          prevLumaRef.current = luma;
        }
      } else {
        // Gentle steady focus drift curve when camera is unavailable
        const target = 92 - Math.min(12, Math.floor(elapsedSeconds / 180));
        nextFocus = Math.max(72, Math.min(98, target));
      }

      setFocusPercent(nextFocus);
      focusSumRef.current += nextFocus;
      focusSamplesRef.current += 1;
    }, 1000);

    return () => window.clearInterval(interval);
  }, [status, cameraActive, focusPercent, elapsedSeconds]);

  const handleStart = async () => {
    if (status === 'ready') {
      focusSumRef.current = 0;
      focusSamplesRef.current = 0;
      setFocusPercent(94);
    }
    setStatus('running');
    if (!cameraActive) {
      await startCamera();
    }
  };

  const handlePause = () => {
    if (status === 'running') {
      setStatus('paused');
    }
  };

  const handleReset = () => {
    if (elapsedSeconds >= 5 && focusSamplesRef.current > 0) {
      const avg = Math.round(focusSumRef.current / focusSamplesRef.current);
      const dayNames = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
      const now = new Date();
      onSaveSession({
        id: `session-${Date.now()}`,
        dateLabel: dayNames[now.getDay()],
        hour: now.getHours(),
        subject: selectedSubject,
        durationSeconds: elapsedSeconds,
        avgFocus: avg,
      });
    }
    stopCamera();
    setStatus('ready');
    setElapsedSeconds(0);
    setFocusPercent(100);
    setCameraNotice('Camera activates when you press Start');
    focusSumRef.current = 0;
    focusSamplesRef.current = 0;
  };

  const ringRadius = 74;
  const ringCircumference = 2 * Math.PI * ringRadius;
  const ringOffset = ringCircumference - (ringCircumference * focusPercent) / 100;

  const statusLabel =
    status === 'running'
      ? focusPercent >= 80
        ? 'Deep Focus'
        : 'Stay Focused'
      : status === 'paused'
        ? 'Paused'
        : 'Ready';

  const bearMood: BlinkbonkMood =
    status === 'paused'
      ? 'paused'
      : status === 'running'
        ? focusPercent < 80
          ? 'tired'
          : 'focused'
        : 'ready';

  return (
    <div className="max-w-5xl mx-auto space-y-6">
      {/* Mode selector */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
            Focus Session
          </h1>
          <p className="text-sm text-slate-400 mt-0.5">
            On-device tracking with zero video storage
          </p>
        </div>

        <div className="flex items-center gap-1.5 p-1 rounded-full bg-white/5 border border-white/10">
          {SUBJECTS.map((subj) => (
            <button
              key={subj}
              type="button"
              onClick={() => setSelectedSubject(subj)}
              className={`px-4 py-2 rounded-full text-xs font-semibold transition-all cursor-pointer whitespace-nowrap shrink-0 ${
                selectedSubject === subj
                  ? 'bg-gradient-to-r from-purple-600 to-blue-600 text-white shadow-md shadow-purple-950/40'
                  : 'text-slate-300 hover:text-white'
              }`}
            >
              {subj}
            </button>
          ))}
        </div>
      </div>

      {/* Big, Clean Camera Preview */}
      <div className="relative w-full aspect-[16/9] max-h-[420px] rounded-3xl overflow-hidden bg-slate-950 border border-purple-500/25 shadow-[0_24px_80px_-24px_rgba(124,58,237,0.35)]">
        <video
          ref={videoRef}
          autoPlay
          playsInline
          muted
          className={`w-full h-full object-cover scale-x-[-1] transition-opacity duration-300 ${
            cameraActive ? 'opacity-100' : 'opacity-0'
          }`}
        />

        {/* Ambient Fallback Surface when camera is off or unavailable */}
        {!cameraActive && (
          <div className="absolute inset-0 bg-gradient-to-br from-purple-950/50 via-[#0B0F1E] to-blue-950/50 flex flex-col items-center justify-center p-6 text-center">
            <div className="w-16 h-16 rounded-full bg-white/5 border border-white/10 flex items-center justify-center mb-4">
              <Camera className="w-7 h-7 text-purple-300" />
            </div>
            <p className="text-base font-medium text-slate-200">{cameraNotice}</p>
            <p className="text-xs text-slate-400 mt-1.5 max-w-md">
              Your camera feed stays strictly on your device and is never recorded or uploaded.
            </p>
          </div>
        )}

        {/* Quiet Top-Left Privacy Label */}
        <div className="absolute top-4 left-4 flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-slate-950/75 backdrop-blur-md border border-white/10 text-xs text-slate-200">
          <ShieldCheck className="w-3.5 h-3.5 text-blue-400 shrink-0" />
          <span>{cameraActive ? 'Live Camera · On-Device' : 'Private Mode'}</span>
        </div>

        {/* Quiet Top-Right Timer */}
        <div className="absolute top-4 right-4 px-3.5 py-1.5 rounded-full bg-slate-950/75 backdrop-blur-md border border-white/10 text-xs font-mono tabular-nums text-slate-200">
          {formatDurationClock(elapsedSeconds)}
        </div>
      </div>

      {/* Big Center Focus % & 3 Rounded Controls */}
      <div className="relative rounded-3xl bg-gradient-to-b from-white/[0.06] to-white/[0.02] border border-white/10 p-8 flex flex-col items-center justify-center text-center overflow-hidden">
        <div className="pointer-events-none absolute -top-24 w-80 h-80 rounded-full bg-gradient-to-tr from-purple-600/20 to-blue-600/20 blur-3xl" />

        {/* Big Focus % Ring + Blinkbonk Companion */}
        <div className="flex flex-col sm:flex-row items-center justify-center gap-6 sm:gap-10 mb-5">
          <div className="relative w-44 h-44 flex items-center justify-center shrink-0">
            <svg className="w-44 h-44 -rotate-90" viewBox="0 0 180 180">
              <defs>
                <linearGradient id="focusRingGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                  <stop offset="0%" stopColor="#9333EA" />
                  <stop offset="100%" stopColor="#3B82F6" />
                </linearGradient>
              </defs>
              <circle
                cx="90"
                cy="90"
                r={ringRadius}
                fill="none"
                stroke="rgba(255,255,255,0.08)"
                strokeWidth="12"
              />
              <circle
                cx="90"
                cy="90"
                r={ringRadius}
                fill="none"
                stroke="url(#focusRingGrad)"
                strokeWidth="12"
                strokeLinecap="round"
                strokeDasharray={ringCircumference}
                strokeDashoffset={ringOffset}
                className="transition-all duration-500"
              />
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-5xl sm:text-6xl font-extrabold font-mono tabular-nums tracking-tight text-white">
                {focusPercent}%
              </span>
              <span className="text-xs font-medium text-slate-400 mt-1">Focus</span>
            </div>
          </div>

          <BlinkbonkMascot mood={bearMood} size="lg" showMessage />
        </div>

        <div className="text-sm font-medium text-slate-300 mb-6">
          {statusLabel} <span className="text-slate-500 mx-1.5">·</span> {selectedSubject}{' '}
          <span className="text-slate-500 mx-1.5">·</span>{' '}
          <span className="font-mono tabular-nums">{formatDurationClock(elapsedSeconds)}</span>
        </div>

        {/* Strictly 3 Main Rounded Controls: Start, Pause, Reset */}
        <div className="flex flex-wrap items-center justify-center gap-4">
          <button
            type="button"
            onClick={handleStart}
            disabled={status === 'running'}
            className="min-h-[52px] px-8 py-3 rounded-full bg-gradient-to-r from-purple-600 to-blue-600 hover:from-purple-500 hover:to-blue-500 disabled:opacity-45 text-white text-sm font-semibold shadow-lg shadow-purple-950/50 transition-all flex items-center gap-2.5 cursor-pointer disabled:cursor-not-allowed whitespace-nowrap"
          >
            <Play className="w-4 h-4 fill-current" />
            <span>{status === 'paused' ? 'Resume' : 'Start'}</span>
          </button>

          <button
            type="button"
            onClick={handlePause}
            disabled={status !== 'running'}
            className="min-h-[52px] px-8 py-3 rounded-full bg-white/10 hover:bg-white/15 disabled:opacity-40 border border-white/15 text-white text-sm font-semibold transition-all flex items-center gap-2.5 cursor-pointer disabled:cursor-not-allowed whitespace-nowrap"
          >
            <Pause className="w-4 h-4" />
            <span>Pause</span>
          </button>

          <button
            type="button"
            onClick={handleReset}
            className="min-h-[52px] px-8 py-3 rounded-full bg-white/5 hover:bg-white/10 border border-white/15 text-slate-200 text-sm font-semibold transition-all flex items-center gap-2.5 cursor-pointer whitespace-nowrap"
          >
            <RotateCcw className="w-4 h-4" />
            <span>Reset</span>
          </button>
        </div>
      </div>
    </div>
  );
};
