import React, { useEffect, useState } from 'react';
import { Pause, Play, RotateCcw } from 'lucide-react';
import { BlinkbonkMascot } from './BlinkbonkMascot';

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
      ? 'Break Complete — Eyes Refreshed!'
      : elapsed < 5
        ? 'Look Near'
        : elapsed < 10
          ? 'Look Far'
          : elapsed < 15
            ? 'Look Left'
            : 'Look Right';

  const orbOffset =
    elapsed >= 10 && elapsed < 15
      ? '-translate-x-20'
      : elapsed >= 15 && elapsed < 20
        ? 'translate-x-20'
        : 'translate-x-0';

  const orbSize = elapsed < 5 ? 'w-14 h-14' : elapsed < 10 ? 'w-7 h-7' : 'w-10 h-10';

  return (
    <div className="bg-white rounded-[32px] p-6 shadow-[0_14px_36px_-10px_rgba(109,40,217,0.18)] flex flex-col items-center space-y-5">
      <div className="flex items-center gap-4">
        <BlinkbonkMascot winking={status !== 'paused'} sizeClass="w-16 h-16" />
        <div>
          <div className="text-3xl font-extrabold text-[#2D1E4F] font-display tabular-nums">
            {20 - elapsed}s
          </div>
          <div className="text-xs font-bold text-[#7C3AED]">{phaseText}</div>
        </div>
      </div>

      <div className="relative w-full h-44 rounded-3xl bg-[#F5F0FF] border border-[#DDD6FE] flex items-center justify-center overflow-hidden">
        <div className="w-32 h-32 rounded-full border-2 border-[#DDD6FE]" />
        <div
          className={`absolute rounded-full bg-gradient-to-tr from-[#7C3AED] to-[#A855F7] shadow-[0_0_24px_rgba(124,58,237,0.45)] transition-all duration-500 ${orbSize} ${orbOffset}`}
        />
      </div>

      <div className="flex items-center justify-center gap-3 w-full">
        <button
          type="button"
          onClick={() => {
            if (elapsed >= 20) setElapsed(0);
            setStatus('running');
          }}
          disabled={status === 'running'}
          className="flex-1 min-h-[46px] rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#6D28D9] text-white text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-45"
        >
          <Play className="w-3.5 h-3.5 fill-current" />
          <span>{status === 'paused' ? 'Resume' : 'Start'}</span>
        </button>

        <button
          type="button"
          onClick={() => setStatus('paused')}
          disabled={status !== 'running'}
          className="min-h-[46px] px-5 rounded-full bg-[#EDE9FE] text-[#6D28D9] text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-45"
        >
          <Pause className="w-3.5 h-3.5" />
          <span>Pause</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setStatus('ready');
            setElapsed(0);
          }}
          className="min-h-[46px] px-5 rounded-full bg-[#F5F0FF] text-[#6B5B8A] text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer"
        >
          <RotateCcw className="w-3.5 h-3.5" />
          <span>Reset</span>
        </button>
      </div>
    </div>
  );
};
