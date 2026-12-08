import React, { useState } from 'react';
import { Download, Trash2 } from 'lucide-react';
import { formatDurationClock, type FocusSessionRecord } from '../utils/signalMath';

interface InsightsViewProps {
  history: FocusSessionRecord[];
  onClearHistory: () => void;
}

export const InsightsView: React.FC<InsightsViewProps> = ({ history, onClearHistory }) => {
  const [notice, setNotice] = useState<string | null>(null);

  const avgFocus =
    history.length > 0
      ? Math.round(history.reduce((sum, s) => sum + s.avgFocus, 0) / history.length)
      : 0;

  const totalSeconds = history.reduce((sum, s) => sum + s.durationSeconds, 0);

  const bestSession = history.reduce<FocusSessionRecord | null>(
    (best, cur) => (!best || cur.avgFocus > best.avgFocus ? cur : best),
    null
  );

  const downloadShareCard = () => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1920;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const bgGrad = ctx.createLinearGradient(0, 0, 1080, 1920);
    bgGrad.addColorStop(0, '#070913');
    bgGrad.addColorStop(0.5, '#13112B');
    bgGrad.addColorStop(1, '#09152E');
    ctx.fillStyle = bgGrad;
    ctx.fillRect(0, 0, 1080, 1920);

    ctx.fillStyle = 'rgba(255,255,255,0.06)';
    ctx.beginPath();
    ctx.roundRect(72, 180, 936, 1520, 48);
    ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 64px "Plus Jakarta Sans", sans-serif';
    ctx.fillText('Blinkbonk AI', 132, 320);

    ctx.fillStyle = '#94A3B8';
    ctx.font = '400 38px "DM Sans", sans-serif';
    ctx.fillText('Weekly Focus Summary', 132, 386);

    const cx = 540;
    const cy = 740;
    const r = 210;
    ctx.lineWidth = 40;
    ctx.strokeStyle = 'rgba(255,255,255,0.1)';
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.stroke();

    const ringGrad = ctx.createLinearGradient(cx - r, cy - r, cx + r, cy + r);
    ringGrad.addColorStop(0, '#9333EA');
    ringGrad.addColorStop(1, '#3B82F6');
    ctx.strokeStyle = ringGrad;
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.arc(cx, cy, r, -Math.PI / 2, -Math.PI / 2 + (avgFocus / 100) * Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'center';
    ctx.font = '700 128px "JetBrains Mono", monospace';
    ctx.fillText(`${avgFocus}%`, cx, cy + 40);

    ctx.fillStyle = '#CBD5E1';
    ctx.font = '500 36px "DM Sans", sans-serif';
    ctx.fillText('AVERAGE FOCUS', cx, cy + 106);

    ctx.textAlign = 'left';
    const rows = [
      ['TOTAL FOCUS TIME', `${Math.round(totalSeconds / 60)} mins`],
      ['SESSIONS COMPLETED', `${history.length}`],
      ['PEAK HOUR', bestSession ? `${String(bestSession.hour).padStart(2, '0')}:00` : '--'],
      ['PRIVACY', '100% On-Device'],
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

    const url = canvas.toDataURL('image/png');
    const a = document.createElement('a');
    a.href = url;
    a.download = `blinkbonk-summary-${avgFocus}pct.png`;
    a.click();
    setNotice('Focus summary card downloaded as PNG.');
    window.setTimeout(() => setNotice(null), 2600);
  };

  return (
    <div className="max-w-5xl mx-auto space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
            Focus Insights
          </h1>
          <p className="text-sm text-slate-400 mt-0.5">
            Your recent focus trends stored locally on your device
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={downloadShareCard}
            disabled={history.length === 0}
            className="min-h-[46px] px-6 py-2.5 rounded-full bg-gradient-to-r from-purple-600 to-blue-600 hover:from-purple-500 hover:to-blue-500 disabled:opacity-40 text-white text-xs font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Download className="w-4 h-4" />
            <span>Download Share Card</span>
          </button>

          <button
            type="button"
            onClick={onClearHistory}
            disabled={history.length === 0}
            className="min-h-[46px] px-5 py-2.5 rounded-full bg-white/5 hover:bg-white/10 disabled:opacity-40 border border-white/15 text-slate-200 text-xs font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Trash2 className="w-4 h-4" />
            <span>Clear History</span>
          </button>
        </div>
      </div>

      {notice && (
        <div className="px-4 py-3 rounded-2xl bg-purple-950/60 border border-purple-500/30 text-xs text-purple-200">
          {notice}
        </div>
      )}

      {/* Summary Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="rounded-3xl bg-white/[0.04] border border-white/10 p-6">
          <div className="text-xs text-slate-400">Average Focus</div>
          <div className="text-4xl font-bold font-mono tabular-nums text-white mt-2">
            {avgFocus}%
          </div>
        </div>

        <div className="rounded-3xl bg-white/[0.04] border border-white/10 p-6">
          <div className="text-xs text-slate-400">Total Time</div>
          <div className="text-4xl font-bold font-mono tabular-nums text-white mt-2">
            {formatDurationClock(totalSeconds)}
          </div>
        </div>

        <div className="rounded-3xl bg-white/[0.04] border border-white/10 p-6">
          <div className="text-xs text-slate-400">Peak Focus Hour</div>
          <div className="text-4xl font-bold font-mono tabular-nums text-white mt-2">
            {bestSession ? `${String(bestSession.hour).padStart(2, '0')}:00` : '--'}
          </div>
        </div>
      </div>

      {/* Bar Chart */}
      <div className="rounded-3xl bg-white/[0.04] border border-white/10 p-6 space-y-4">
        <h2 className="text-base font-semibold text-white">Daily Focus Score</h2>

        {history.length === 0 ? (
          <div className="h-52 flex items-center justify-center text-sm text-slate-400">
            No focus sessions recorded yet. Start a session to view insights.
          </div>
        ) : (
          <div className="flex items-end justify-between gap-4 h-56 pt-6">
            {history.slice(-7).map((item) => (
              <div key={item.id} className="flex-1 flex flex-col items-center gap-2">
                <span className="text-xs font-mono tabular-nums text-slate-300">
                  {item.avgFocus}%
                </span>
                <div className="w-full max-w-[56px] bg-white/5 rounded-2xl h-36 flex items-end overflow-hidden">
                  <div
                    className="w-full rounded-2xl bg-gradient-to-t from-purple-600 to-blue-500 transition-all duration-300"
                    style={{ height: `${Math.max(12, item.avgFocus)}%` }}
                  />
                </div>
                <span className="text-xs text-slate-400">{item.dateLabel}</span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
