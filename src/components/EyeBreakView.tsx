import React, { useEffect, useState } from 'react';
import { Pause, Play, RotateCcw } from 'lucide-react';
import { BlinkbonkMascot, type BlinkbonkGaze } from './BlinkbonkMascot';

type BreakStatus = 'ready' | 'running' | 'paused';

export const EyeBreakView: React.FC = () => {
  const [status, setStatus] = useState<BreakStatus>('ready');
  const [elapsed, setElapsed] = useState(0);

  useEffect(() => {
    if (status !== 'running') return;
    if (elapsed >= 20) {
      setStatus('ready');
      return;
    }
    const timer = window.setTimeout(() => {
      setElapsed((prev) => prev + 1);
    }, 1000);
    return () => window.clearTimeout(timer);
  }, [status, elapsed]);

  const phaseText =
    elapsed >= 20
      ? 'Break Complete — Eyes Refreshed'
      : elapsed < 5
        ? 'Look Near'
        : elapsed < 10
          ? 'Look Far'
          : elapsed < 15
            ? 'Look Left'
            : 'Look Right';

  const orbOffset =
    elapsed >= 10 && elapsed < 15
      ? '-translate-x-24'
      : elapsed >= 15 && elapsed < 20
        ? 'translate-x-24'
        : 'translate-x-0';

  const orbSize = elapsed < 5 ? 'w-16 h-16' : elapsed < 10 ? 'w-8 h-8' : 'w-12 h-12';

  const bearGaze: BlinkbonkGaze =
    elapsed >= 20
      ? 'center'
      : elapsed < 5
        ? 'near'
        : elapsed < 10
          ? 'far'
          : elapsed < 15
            ? 'left'
            : 'right';

  const handleStart = () => {
    if (elapsed >= 20) setElapsed(0);
    setStatus('running');
  };

  const handlePause = () => {
    if (status === 'running') setStatus('paused');
  };

  const handleReset = () => {
    setStatus('ready');
    setElapsed(0);
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
          20-Second Eye Break
        </h1>
        <p className="text-sm text-slate-400 mt-0.5">
          Follow the glowing circle smoothly to relax eye strain
        </p>
      </div>

      <div className="rounded-3xl bg-gradient-to-b from-white/[0.06] to-white/[0.02] border border-white/10 p-8 flex flex-col items-center space-y-6">
        <div className="flex flex-col sm:flex-row items-center gap-6">
          <BlinkbonkMascot
            mood={status === 'paused' ? 'paused' : 'eyebreak'}
            gazeDirection={bearGaze}
            size="md"
            showMessage={false}
          />
          <div className="text-center sm:text-left space-y-1">
            <div className="text-4xl font-extrabold font-mono tabular-nums text-white">
              {20 - elapsed}s
            </div>
            <div className="text-sm font-medium text-purple-300">{phaseText}</div>
          </div>
        </div>

        <div className="relative w-full h-72 rounded-3xl bg-slate-950/80 border border-white/10 flex items-center justify-center overflow-hidden">
          <div className="w-56 h-56 rounded-full border border-white/10" />
          <div
            className={`absolute rounded-full bg-gradient-to-tr from-purple-500 to-blue-400 shadow-[0_0_40px_rgba(139,92,246,0.6)] transition-all duration-500 ${orbSize} ${orbOffset}`}
          />
        </div>

        {/* 3 Rounded Controls: Start, Pause, Reset */}
        <div className="flex flex-wrap items-center justify-center gap-4">
          <button
            type="button"
            onClick={handleStart}
            disabled={status === 'running'}
            className="min-h-[50px] px-8 py-3 rounded-full bg-gradient-to-r from-purple-600 to-blue-600 hover:from-purple-500 hover:to-blue-500 disabled:opacity-45 text-white text-sm font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Play className="w-4 h-4 fill-current" />
            <span>{status === 'paused' ? 'Resume' : 'Start'}</span>
          </button>

          <button
            type="button"
            onClick={handlePause}
            disabled={status !== 'running'}
            className="min-h-[50px] px-8 py-3 rounded-full bg-white/10 hover:bg-white/15 disabled:opacity-40 border border-white/15 text-white text-sm font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Pause className="w-4 h-4" />
            <span>Pause</span>
          </button>

          <button
            type="button"
            onClick={handleReset}
            className="min-h-[50px] px-8 py-3 rounded-full bg-white/5 hover:bg-white/10 border border-white/15 text-slate-200 text-sm font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <RotateCcw className="w-4 h-4" />
            <span>Reset</span>
          </button>
        </div>
      </div>
    </div>
  );
};
