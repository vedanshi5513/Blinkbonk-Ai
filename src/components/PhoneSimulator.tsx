import React, { useEffect, useRef, useState } from 'react';
import {
  Bell,
  Camera,
  Check,
  Download,
  Eye,
  Layers,
  Lock,
  Pause,
  Play,
  RefreshCw,
  ShieldCheck,
  Sliders,
  Trash2,
} from 'lucide-react';
import type { EngineSnapshot } from '../utils/signalMath';

export type ScreenId =
  | 'onboarding'
  | 'home'
  | 'goal'
  | 'live'
  | 'eyeyoga'
  | 'report'
  | 'dna'
  | 'settings';

interface SessionRecord {
  id: number;
  subject: string;
  durationMin: number;
  avgFocus: number;
  avgFatigue: number;
  breaks: number;
  hour: number;
}

const SEEDED_SESSIONS: SessionRecord[] = [
  { id: 1, subject: 'Physics + Maths', durationMin: 65, avgFocus: 89, avgFatigue: 11, breaks: 2, hour: 8 },
  { id: 2, subject: 'Organic Chem', durationMin: 50, avgFocus: 76, avgFatigue: 24, breaks: 1, hour: 15 },
  { id: 3, subject: 'Maths', durationMin: 80, avgFocus: 91, avgFatigue: 9, breaks: 2, hour: 9 },
  { id: 4, subject: 'Biology / NEET', durationMin: 45, avgFocus: 71, avgFatigue: 29, breaks: 1, hour: 19 },
  { id: 5, subject: 'Physics', durationMin: 70, avgFocus: 87, avgFatigue: 13, breaks: 2, hour: 7 },
];

interface PhoneSimulatorProps {
  screen: ScreenId;
  onScreenChange: (s: ScreenId) => void;
  snapshot: EngineSnapshot;
  cameraPaused: boolean;
  onToggleCameraPaused: () => void;
  alertDismissed: boolean;
  onDismissAlert: () => void;
  onSnoozeAlert: () => void;
  sensitivity: number;
  onSensitivityChange: (v: number) => void;
}

export const PhoneSimulator: React.FC<PhoneSimulatorProps> = ({
  screen,
  onScreenChange,
  snapshot,
  cameraPaused,
  onToggleCameraPaused,
  alertDismissed,
  onDismissAlert,
  onSnoozeAlert,
  sensitivity,
  onSensitivityChange,
}) => {
  const [camGranted, setCamGranted] = useState(true);
  const [overlayGranted, setOverlayGranted] = useState(true);
  const [notifGranted, setNotifGranted] = useState(true);

  const [subject, setSubject] = useState('Physics + Maths');
  const [targetMinutes, setTargetMinutes] = useState(120);
  const [sessions, setSessions] = useState<SessionRecord[]>(SEEDED_SESSIONS);
  const [breaksTaken, setBreaksTaken] = useState(1);
  const [statusToast, setStatusToast] = useState<string | null>(null);

  // Draggable stealth pill position inside phone frame (width ~320px, height ~540px)
  const phoneViewportRef = useRef<HTMLDivElement | null>(null);
  const [pillPos, setPillPos] = useState<{ x: number; y: number }>({ x: 246, y: 120 });
  const [pillExpanded, setPillExpanded] = useState(false);
  const dragState = useRef<{
    dragging: boolean;
    moved: boolean;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
  }>({ dragging: false, moved: false, startX: 0, startY: 0, origX: 0, origY: 0 });

  // Eye-Yoga 20s mini-game state
  const [yogaElapsed, setYogaElapsed] = useState(0);
  const [yogaRunning, setYogaRunning] = useState(false);

  useEffect(() => {
    if (screen === 'eyeyoga') {
      setYogaElapsed(0);
      setYogaRunning(true);
    } else {
      setYogaRunning(false);
    }
  }, [screen]);

  useEffect(() => {
    if (!yogaRunning) return;
    if (yogaElapsed >= 20) {
      setYogaRunning(false);
      return;
    }
    const timer = window.setTimeout(() => {
      setYogaElapsed((prev) => prev + 1);
    }, 1000);
    return () => window.clearTimeout(timer);
  }, [yogaRunning, yogaElapsed]);

  const showToast = (msg: string) => {
    setStatusToast(msg);
    window.setTimeout(() => setStatusToast(null), 2600);
  };

  const focusPct = Math.round(snapshot.focusScore * 100);
  const fatiguePct = Math.round(snapshot.fatigueIndex * 100);
  const ringColor = cameraPaused
    ? '#64748b'
    : focusPct >= 70
      ? '#16a34a'
      : focusPct >= 45
        ? '#d97706'
        : '#dc2626';

  const handlePillPointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    dragState.current = {
      dragging: true,
      moved: false,
      startX: e.clientX,
      startY: e.clientY,
      origX: pillPos.x,
      origY: pillPos.y,
    };
  };

  const handlePillPointerMove = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (!dragState.current.dragging) return;
    const dx = e.clientX - dragState.current.startX;
    const dy = e.clientY - dragState.current.startY;
    if (Math.hypot(dx, dy) > 4) {
      dragState.current.moved = true;
    }
    const maxW = 312 - 56;
    const maxH = 516 - 56;
    setPillPos({
      x: Math.max(8, Math.min(maxW, dragState.current.origX + dx)),
      y: Math.max(40, Math.min(maxH, dragState.current.origY + dy)),
    });
  };

  const handlePillPointerUp = () => {
    if (!dragState.current.dragging) return;
    const wasMoved = dragState.current.moved;
    dragState.current.dragging = false;
    if (!wasMoved) {
      setPillExpanded((prev) => !prev);
    } else {
      // Snap to nearest horizontal edge
      const frameW = phoneViewportRef.current?.clientWidth || 312;
      const snapX = pillPos.x + 28 < frameW / 2 ? 10 : frameW - 66;
      setPillPos((p) => ({ ...p, x: snapX }));
    }
  };

  const downloadShareCardPng = () => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1920;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#0F172A';
    ctx.fillRect(0, 0, 1080, 1920);

    ctx.fillStyle = '#1E293B';
    ctx.beginPath();
    ctx.roundRect(72, 180, 936, 1520, 48);
    ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 64px "Plus Jakarta Sans", sans-serif';
    ctx.fillText('NeuroFocus AI', 132, 320);

    ctx.fillStyle = '#94A3B8';
    ctx.font = '400 38px "DM Sans", sans-serif';
    ctx.fillText('100% On-Device Focus DNA Report', 132, 386);

    const cx = 540;
    const cy = 740;
    const r = 210;
    ctx.lineWidth = 40;
    ctx.strokeStyle = '#334155';
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.stroke();

    ctx.strokeStyle = focusPct >= 70 ? '#22C55E' : '#F59E0B';
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.arc(cx, cy, r, -Math.PI / 2, -Math.PI / 2 + (focusPct / 100) * Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'center';
    ctx.font = '700 128px "JetBrains Mono", monospace';
    ctx.fillText(`${focusPct}%`, cx, cy + 40);

    ctx.fillStyle = '#CBD5E1';
    ctx.font = '500 36px "DM Sans", sans-serif';
    ctx.fillText('AVG FOCUS SCORE', cx, cy + 106);

    ctx.textAlign = 'left';
    const rows = [
      ['SUBJECT', subject],
      ['STUDY TIME', `${Math.min(targetMinutes, 65)} mins`],
      ['PEAK FOCUS HOUR', '09:00 AM'],
      ['CURRENT STREAK', `${sessions.length} sessions`],
    ];
    rows.forEach(([label, val], idx) => {
      const y = 1120 + idx * 150;
      ctx.fillStyle = '#94A3B8';
      ctx.font = '500 34px "DM Sans", sans-serif';
      ctx.fillText(label, 132, y);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = '700 52px "Plus Jakarta Sans", sans-serif';
      ctx.fillText(val, 132, y + 60);
    });

    ctx.textAlign = 'center';
    ctx.fillStyle = '#64748B';
    ctx.font = '400 32px "DM Sans", sans-serif';
    ctx.fillText('Zero Cloud · Zero Video Saved · Pure Local Intelligence', 540, 1800);

    const url = canvas.toDataURL('image/png');
    const a = document.createElement('a');
    a.href = url;
    a.download = `neurofocus-share-card-${focusPct}pct.png`;
    a.click();
    showToast('1080x1920 Share Card PNG downloaded');
  };

  const avgAllFocus =
    sessions.length > 0
      ? Math.round(sessions.reduce((acc, s) => acc + s.avgFocus, 0) / sessions.length)
      : 0;

  return (
    <div className="flex flex-col items-center">
      {/* Screen selector bar */}
      <div className="flex flex-wrap items-center justify-center gap-1.5 p-1 bg-slate-100 rounded-xl mb-4 w-full">
        {(
          [
            ['onboarding', 'Onboarding'],
            ['home', 'Home'],
            ['goal', 'Goal'],
            ['live', 'Live Pill'],
            ['eyeyoga', 'Eye-Yoga'],
            ['report', 'Report'],
            ['dna', 'Focus DNA'],
            ['settings', 'Settings'],
          ] as [ScreenId, string][]
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => onScreenChange(id)}
            className={`px-2.5 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              screen === id
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Realistic Android Device Shell */}
      <div className="w-[328px] rounded-[34px] bg-slate-900 p-2 border border-slate-800 shadow-lg">
        <div
          ref={phoneViewportRef}
          className="relative w-full h-[556px] rounded-[26px] bg-slate-50 overflow-hidden flex flex-col"
        >
          {/* Android Status Bar */}
          <div className="flex items-center justify-between px-4 py-2 text-[11px] font-mono tabular-nums bg-slate-900 text-slate-200 shrink-0">
            <span>23:06</span>
            <span className="text-slate-400">
              {screen === 'live' ? `Focus ${focusPct}%` : 'Offline Mode'}
            </span>
          </div>

          {/* Toast */}
          {statusToast && (
            <div className="absolute top-10 left-3 right-3 z-40 px-3 py-2 rounded-lg bg-slate-900 text-white text-xs text-center shadow-md">
              {statusToast}
            </div>
          )}

          {/* Screen Content */}
          <div className="flex-1 overflow-y-auto relative">
            {screen === 'onboarding' && (
              <div className="p-4 space-y-3">
                <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200">
                  <div className="flex items-center gap-2 text-emerald-900 font-semibold text-sm">
                    <ShieldCheck className="w-4 h-4 shrink-0" />
                    <span>100% Offline Privacy</span>
                  </div>
                  <p className="text-xs text-emerald-800 mt-1 leading-relaxed">
                    Aapka camera video kabhi save ya upload nahi hota. Sirf numeric metrics local Room DB me rehte hain.
                  </p>
                </div>

                {[
                  {
                    icon: Camera,
                    title: '1. Front Camera',
                    desc: 'Kyun chahiye: RAM me EAR aur blink rate measure karne ke liye.',
                    ok: camGranted,
                    toggle: () => setCamGranted(!camGranted),
                  },
                  {
                    icon: Layers,
                    title: '2. Display Over Other Apps',
                    desc: 'Kyun chahiye: YouTube ya PDF ke upar floating Focus Pill dikhane ke liye.',
                    ok: overlayGranted,
                    toggle: () => setOverlayGranted(!overlayGranted),
                  },
                  {
                    icon: Bell,
                    title: '3. Notifications',
                    desc: 'Kyun chahiye: Live focus score aur break alerts dikhane ke liye.',
                    ok: notifGranted,
                    toggle: () => setNotifGranted(!notifGranted),
                  },
                ].map((perm) => (
                  <div key={perm.title} className="p-3 rounded-xl bg-white border border-slate-200">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-xs font-semibold text-slate-900">
                        <perm.icon className="w-4 h-4 text-blue-600 shrink-0" />
                        <span>{perm.title}</span>
                      </div>
                      <button
                        type="button"
                        onClick={perm.toggle}
                        className={`px-2.5 py-1 rounded-md text-xs font-medium cursor-pointer whitespace-nowrap shrink-0 ${
                          perm.ok
                            ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                            : 'bg-slate-900 text-white'
                        }`}
                      >
                        {perm.ok ? 'Granted' : 'Grant'}
                      </button>
                    </div>
                    <p className="text-[11px] text-slate-600 mt-1">{perm.desc}</p>
                  </div>
                ))}

                <button
                  type="button"
                  onClick={() => onScreenChange('home')}
                  className="w-full py-2.5 px-4 rounded-xl bg-blue-600 text-white text-xs font-semibold hover:bg-blue-700 transition-colors cursor-pointer"
                >
                  Open Dashboard
                </button>
              </div>
            )}

            {screen === 'home' && (
              <div className="p-4 space-y-4">
                <div>
                  <h4 className="text-lg font-bold text-slate-900">NeuroFocus AI</h4>
                  <p className="text-xs text-slate-500">100% Offline · On-Device Cognitive Tracker</p>
                </div>

                <div className="p-5 rounded-2xl bg-white border border-slate-200 flex flex-col items-center">
                  <div className="relative w-32 h-32 flex items-center justify-center">
                    <svg className="w-32 h-32 -rotate-90" viewBox="0 0 120 120">
                      <circle cx="60" cy="60" r="50" fill="none" stroke="#e2e8f0" strokeWidth="10" />
                      <circle
                        cx="60"
                        cy="60"
                        r="50"
                        fill="none"
                        stroke="#16a34a"
                        strokeWidth="10"
                        strokeLinecap="round"
                        strokeDasharray={314}
                        strokeDashoffset={314 - (314 * avgAllFocus) / 100}
                      />
                    </svg>
                    <div className="absolute text-center">
                      <div className="text-2xl font-bold font-mono tabular-nums text-slate-900">
                        {avgAllFocus}%
                      </div>
                      <div className="text-[10px] text-slate-500">Today Focus</div>
                    </div>
                  </div>
                  <div className="mt-3 text-xs text-slate-700 font-medium tabular-nums">
                    {sessions.length} sessions · 5 day streak
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => onScreenChange('goal')}
                  className="w-full py-3 px-4 rounded-xl bg-blue-600 text-white text-sm font-semibold hover:bg-blue-700 transition-colors cursor-pointer"
                >
                  Start Session
                </button>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => onScreenChange('dna')}
                    className="py-2.5 px-3 rounded-xl bg-white border border-slate-200 text-xs font-medium text-slate-800 hover:bg-slate-50 cursor-pointer"
                  >
                    Focus DNA
                  </button>
                  <button
                    type="button"
                    onClick={() => onScreenChange('settings')}
                    className="py-2.5 px-3 rounded-xl bg-white border border-slate-200 text-xs font-medium text-slate-800 hover:bg-slate-50 cursor-pointer"
                  >
                    Settings
                  </button>
                </div>
              </div>
            )}

            {screen === 'goal' && (
              <div className="p-4 space-y-4">
                <div>
                  <h4 className="text-base font-bold text-slate-900">Study Goal Setup</h4>
                  <p className="text-xs text-slate-500">Adaptive 25/5 blocks auto-adjust on fatigue</p>
                </div>

                <div className="space-y-2">
                  <div className="text-xs font-medium text-slate-700">Subject</div>
                  <div className="grid grid-cols-2 gap-2">
                    {['Physics + Maths', 'Biology / NEET', 'Coding & CS', 'PDF Reading'].map((s) => (
                      <button
                        key={s}
                        type="button"
                        onClick={() => setSubject(s)}
                        className={`p-2.5 rounded-xl text-xs font-medium text-left border cursor-pointer transition-colors ${
                          subject === s
                            ? 'bg-blue-600 text-white border-blue-600'
                            : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'
                        }`}
                      >
                        {s}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="p-3.5 rounded-xl bg-white border border-slate-200 space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-medium text-slate-700">Target Study Time</span>
                    <span className="font-mono tabular-nums font-semibold text-slate-900">
                      {targetMinutes} mins
                    </span>
                  </div>
                  <input
                    type="range"
                    min={30}
                    max={180}
                    step={30}
                    value={targetMinutes}
                    onChange={(e) => setTargetMinutes(Number(e.target.value))}
                    className="w-full accent-blue-600"
                  />
                  <div className="text-[11px] text-slate-500 tabular-nums">
                    Planned: {Math.ceil(targetMinutes / 25)} blocks · {snapshot.blockMinutes}/
                    {snapshot.breakMinutes} pacing
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => onScreenChange('live')}
                  className="w-full py-3 px-4 rounded-xl bg-blue-600 text-white text-sm font-semibold hover:bg-blue-700 transition-colors cursor-pointer"
                >
                  Launch Stealth Pill Session
                </button>
              </div>
            )}

            {screen === 'live' && (
              <div className="relative h-full bg-slate-950 text-white flex flex-col">
                {/* Simulated Foreground Notification */}
                <div className="px-3 py-2 bg-slate-900 border-b border-slate-800 flex items-center justify-between text-[11px]">
                  <span className="truncate font-medium text-slate-200">
                    Focus: {focusPct}% · {subject} ({snapshot.blockMinutes}m block)
                  </span>
                  <button
                    type="button"
                    onClick={onToggleCameraPaused}
                    className="ml-2 px-2 py-0.5 rounded bg-slate-800 text-slate-200 hover:bg-slate-700 cursor-pointer shrink-0 flex items-center gap-1"
                  >
                    {cameraPaused ? <Play className="w-3 h-3" /> : <Pause className="w-3 h-3" />}
                    <span>{cameraPaused ? 'Resume' : 'Pause'}</span>
                  </button>
                </div>

                {/* Simulated YouTube / PDF Student Workspace underneath the overlay */}
                <div className="p-3 space-y-3 flex-1">
                  <div className="rounded-xl bg-slate-900 border border-slate-800 p-3">
                    <div className="aspect-video rounded-lg bg-slate-800 flex flex-col items-center justify-center p-3 text-center">
                      <div className="text-xs font-semibold text-slate-200">
                        {subject} — Lecture 04 (Simulated App Underneath)
                      </div>
                      <div className="text-[11px] text-slate-400 mt-1">
                        Camera preview is hidden · Drag the floating pill
                      </div>
                    </div>
                  </div>

                  <div className="rounded-xl bg-slate-900 border border-slate-800 p-3 space-y-1.5 text-xs">
                    <div className="text-slate-400">Active Guard State</div>
                    <div className="font-semibold text-slate-100 flex items-center justify-between">
                      <span>{snapshot.guardState.replace('_', ' ')}</span>
                      <span className="font-mono tabular-nums text-slate-300">
                        Pitch {snapshot.headPitchDeg.toFixed(0)}° · Yaw {snapshot.headYawDeg.toFixed(0)}°
                      </span>
                    </div>
                  </div>
                </div>

                {/* OverlayAlertView when alert fires */}
                {snapshot.alertType !== 'NONE' && !alertDismissed && (
                  <div
                    className={`absolute top-12 left-3 right-3 z-30 p-3 rounded-2xl shadow-xl border ${
                      snapshot.alertType === 'INTRUDER'
                        ? 'bg-red-950/95 border-red-500'
                        : 'bg-slate-900/95 border-blue-500'
                    }`}
                  >
                    <div className="text-[11px] font-bold tracking-wide text-blue-300">
                      {snapshot.alertType === 'INTRUDER' ? 'INTRUDER ALERT' : 'NEUROFOCUS CHECK-IN'}
                    </div>
                    <p className="text-xs text-white mt-1 leading-snug">{snapshot.alertMessage}</p>
                    <p className="text-xs font-semibold text-blue-300 mt-2">
                      Sir hilaao = Break · 2 baar blink = Snooze
                    </p>
                    <div className="flex items-center justify-end gap-1.5 mt-2.5">
                      <button
                        type="button"
                        onClick={onDismissAlert}
                        className="px-2 py-1 rounded-md text-[11px] bg-slate-800 text-slate-200 cursor-pointer"
                      >
                        Dismiss
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          onSnoozeAlert();
                          showToast('Snoozed 5 min (Double Blink)');
                        }}
                        className="px-2 py-1 rounded-md text-[11px] bg-slate-700 text-white cursor-pointer"
                      >
                        Snooze 5m
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setBreaksTaken((b) => b + 1);
                          onDismissAlert();
                          onScreenChange('eyeyoga');
                        }}
                        className="px-2.5 py-1 rounded-md text-[11px] font-semibold bg-blue-600 text-white cursor-pointer"
                      >
                        Eye-Yoga
                      </button>
                    </div>
                  </div>
                )}

                {/* Expanded Pill Card */}
                {pillExpanded && (
                  <div className="absolute top-20 left-5 right-5 z-20 p-3.5 rounded-2xl bg-slate-900/95 border border-slate-700 shadow-xl">
                    <div className="text-xs font-bold text-white">NeuroFocus Live</div>
                    <div className="text-[11px] text-slate-300 mt-1 font-mono tabular-nums">
                      Focus: {focusPct}% · Fatigue: {fatiguePct}% {cameraPaused ? '(Paused)' : ''}
                    </div>
                    <div className="flex items-center gap-2 mt-3">
                      <button
                        type="button"
                        onClick={() => {
                          setPillExpanded(false);
                          setBreaksTaken((b) => b + 1);
                          onScreenChange('eyeyoga');
                        }}
                        className="flex-1 py-1.5 px-2 rounded-lg bg-blue-600 text-white text-xs font-medium cursor-pointer"
                      >
                        Break lein?
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setPillExpanded(false);
                          onScreenChange('report');
                        }}
                        className="py-1.5 px-3 rounded-lg bg-slate-800 text-slate-200 text-xs font-medium cursor-pointer"
                      >
                        End
                      </button>
                    </div>
                  </div>
                )}

                {/* 56x56dp Draggable & Edge-Snapping Stealth Pill */}
                <button
                  type="button"
                  onPointerDown={handlePillPointerDown}
                  onPointerMove={handlePillPointerMove}
                  onPointerUp={handlePillPointerUp}
                  style={{ left: pillPos.x, top: pillPos.y }}
                  title="Drag to move (snaps to edge) · Tap to expand"
                  className="absolute z-30 w-14 h-14 rounded-full bg-slate-900/90 backdrop-blur-md shadow-lg flex items-center justify-center cursor-grab active:cursor-grabbing select-none touch-none"
                >
                  <svg className="w-14 h-14 -rotate-90" viewBox="0 0 56 56">
                    <circle cx="28" cy="28" r="23" fill="none" stroke="#334155" strokeWidth="4.5" />
                    <circle
                      cx="28"
                      cy="28"
                      r="23"
                      fill="none"
                      stroke={ringColor}
                      strokeWidth="4.5"
                      strokeLinecap="round"
                      strokeDasharray={144.5}
                      strokeDashoffset={
                        cameraPaused ? 0 : 144.5 - (144.5 * focusPct) / 100
                      }
                    />
                  </svg>
                  <span className="absolute text-[11px] font-bold font-mono tabular-nums text-white">
                    {cameraPaused ? 'II' : `${focusPct}%`}
                  </span>
                </button>
              </div>
            )}

            {screen === 'eyeyoga' && (
              <div className="h-full bg-slate-950 text-white p-4 flex flex-col justify-between">
                <div>
                  <div className="flex items-center gap-2 text-sm font-bold">
                    <Eye className="w-4 h-4 text-blue-400" />
                    <span>20-20-20 Eye-Yoga Break</span>
                  </div>
                  <p className="text-xs text-blue-300 mt-1">
                    {yogaElapsed >= 20
                      ? 'Followed 19/20 sec · Eyes refreshed'
                      : `Phase: ${
                          yogaElapsed < 5
                            ? 'Near Focus'
                            : yogaElapsed < 10
                              ? 'Far Gaze'
                              : yogaElapsed < 15
                                ? 'Left Sweep'
                                : 'Right Sweep'
                        } · ${20 - yogaElapsed}s left`}
                  </p>
                </div>

                <div className="relative flex-1 my-4 rounded-2xl bg-slate-900 border border-slate-800 flex items-center justify-center overflow-hidden">
                  <div className="w-44 h-44 rounded-full border border-slate-800" />
                  <div
                    className="absolute rounded-full bg-blue-400 shadow-[0_0_24px_rgba(96,165,250,0.65)] transition-all duration-500"
                    style={{
                      width: yogaElapsed < 5 ? 36 : yogaElapsed < 10 ? 18 : 26,
                      height: yogaElapsed < 5 ? 36 : yogaElapsed < 10 ? 18 : 26,
                      transform:
                        yogaElapsed >= 10 && yogaElapsed < 15
                          ? 'translateX(-64px)'
                          : yogaElapsed >= 15 && yogaElapsed < 20
                            ? 'translateX(64px)'
                            : 'translateX(0px)',
                    }}
                  />
                </div>

                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setYogaElapsed(0);
                      setYogaRunning(true);
                    }}
                    className="px-3 py-2 rounded-xl bg-slate-800 text-xs font-medium text-slate-200 cursor-pointer"
                  >
                    Restart
                  </button>
                  <button
                    type="button"
                    onClick={() => onScreenChange('live')}
                    className="flex-1 py-2 rounded-xl bg-blue-600 text-xs font-semibold text-white cursor-pointer"
                  >
                    {yogaElapsed >= 20 ? 'Resume Session' : 'Skip Break'}
                  </button>
                </div>
              </div>
            )}

            {screen === 'report' && (
              <div className="p-4 space-y-3">
                <div>
                  <h4 className="text-base font-bold text-slate-900">Session Report</h4>
                  <p className="text-xs text-slate-500">{subject} · Downsampled 1 sample/5s</p>
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <div className="p-3 rounded-xl bg-white border border-slate-200">
                    <div className="text-[11px] text-slate-500">Avg Focus</div>
                    <div className="text-xl font-bold font-mono tabular-nums text-emerald-600">
                      {focusPct}%
                    </div>
                  </div>
                  <div className="p-3 rounded-xl bg-white border border-slate-200">
                    <div className="text-[11px] text-slate-500">Breaks Taken</div>
                    <div className="text-xl font-bold font-mono tabular-nums text-slate-900">
                      {breaksTaken}
                    </div>
                  </div>
                </div>

                <div className="p-3 rounded-xl bg-white border border-slate-200">
                  <div className="text-xs font-semibold text-slate-800 mb-2">
                    Focus Timeline (Blocks)
                  </div>
                  <div className="flex items-end justify-between gap-2 h-28 pt-2">
                    {[92, 88, 84, 72, 79, focusPct].map((v, i) => (
                      <div key={i} className="flex-1 flex flex-col items-center gap-1">
                        <div className="text-[10px] font-mono tabular-nums text-slate-600">{v}%</div>
                        <div
                          className={`w-full rounded-t-md ${
                            v >= 75 ? 'bg-blue-600' : 'bg-amber-500'
                          }`}
                          style={{ height: `${Math.max(16, v * 0.72)}px` }}
                        />
                        <div className="text-[10px] text-slate-400">#{i + 1}</div>
                      </div>
                    ))}
                  </div>
                </div>

                <button
                  type="button"
                  onClick={downloadShareCardPng}
                  className="w-full py-2.5 px-4 rounded-xl bg-blue-600 text-white text-xs font-semibold flex items-center justify-center gap-2 hover:bg-blue-700 cursor-pointer"
                >
                  <Download className="w-4 h-4" />
                  <span>Download 1080x1920 Share Card PNG</span>
                </button>
              </div>
            )}

            {screen === 'dna' && (
              <div className="p-4 space-y-3">
                <div>
                  <h4 className="text-base font-bold text-slate-900">Focus DNA (7 Days)</h4>
                  <p className="text-xs text-slate-500 tabular-nums">
                    {sessions.length === 0
                      ? 'No local sessions stored'
                      : 'Best Hour: 09:00 AM · Avg: 62 mins'}
                  </p>
                </div>

                <div className="p-3 rounded-xl bg-white border border-slate-200">
                  {sessions.length === 0 ? (
                    <div className="h-36 flex items-center justify-center text-xs text-slate-500 text-center">
                      Room database empty (0 rows). Seed sample data below.
                    </div>
                  ) : (
                    <div className="flex items-end justify-between gap-2 h-36 pt-3">
                      {sessions.map((s) => (
                        <div key={s.id} className="flex-1 flex flex-col items-center gap-1">
                          <div className="text-[10px] font-mono tabular-nums text-slate-700">
                            {s.avgFocus}%
                          </div>
                          <div
                            className={`w-full rounded-t-md ${
                              s.avgFocus >= 88 ? 'bg-blue-600' : 'bg-slate-400'
                            }`}
                            style={{ height: `${Math.max(18, s.avgFocus * 0.9)}px` }}
                          />
                          <div className="text-[10px] font-mono text-slate-500">
                            {String(s.hour).padStart(2, '0')}h
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={() => {
                    setSessions(SEEDED_SESSIONS);
                    showToast('Seeded 7-day sample records in local store');
                  }}
                  className="w-full py-2 px-3 rounded-xl bg-white border border-slate-200 text-xs font-medium text-slate-800 cursor-pointer"
                >
                  Seed 7-Day Sample Data
                </button>

                <button
                  type="button"
                  onClick={downloadShareCardPng}
                  className="w-full py-2.5 px-4 rounded-xl bg-blue-600 text-white text-xs font-semibold flex items-center justify-center gap-2 cursor-pointer"
                >
                  <Download className="w-4 h-4" />
                  <span>Share Focus DNA PNG</span>
                </button>
              </div>
            )}

            {screen === 'settings' && (
              <div className="p-4 space-y-3">
                <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200">
                  <div className="flex items-center gap-2 text-xs font-bold text-emerald-900">
                    <Lock className="w-4 h-4 shrink-0" />
                    <span>100% Offline Privacy Badge</span>
                  </div>
                  <p className="text-[11px] text-emerald-800 mt-1">
                    Zero INTERNET permission · Zero video/photo storage · Numeric Room DB only
                  </p>
                </div>

                <div className="p-3 rounded-xl bg-white border border-slate-200 space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="flex items-center gap-1.5 font-medium text-slate-700">
                      <Sliders className="w-3.5 h-3.5" />
                      Alert Sensitivity
                    </span>
                    <span className="font-mono tabular-nums font-semibold">
                      {sensitivity.toFixed(1)}x
                    </span>
                  </div>
                  <input
                    type="range"
                    min={0.6}
                    max={1.4}
                    step={0.1}
                    value={sensitivity}
                    onChange={(e) => onSensitivityChange(Number(e.target.value))}
                    className="w-full accent-blue-600"
                  />
                </div>

                <button
                  type="button"
                  onClick={() => showToast('5-second baseline calibration complete (EAR 0.30)')}
                  className="w-full py-2.5 px-3 rounded-xl bg-white border border-slate-200 text-xs font-medium text-slate-800 flex items-center justify-center gap-2 cursor-pointer"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  <span>Redo 5s Baseline Calibration</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setSessions([]);
                    showToast('All local Room tables wiped (0 rows remaining)');
                  }}
                  className="w-full py-2.5 px-3 rounded-xl bg-red-600 text-white text-xs font-semibold flex items-center justify-center gap-2 hover:bg-red-700 cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Delete All Data ({sessions.length} records)</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
