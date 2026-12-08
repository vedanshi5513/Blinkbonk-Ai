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
      : 92;

  const totalSeconds = history.reduce((sum, s) => sum + s.durationSeconds, 0);

  const downloadShareCard = () => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1920;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#E8E0F5';
    ctx.fillRect(0, 0, 1080, 1920);

    ctx.fillStyle = '#FFFFFF';
    ctx.beginPath();
    ctx.roundRect(72, 180, 936, 1520, 64);
    ctx.fill();

    ctx.fillStyle = '#2D1E4F';
    ctx.font = '700 68px "Fredoka", sans-serif';
    ctx.fillText('Blinkbonk', 132, 320);

    ctx.fillStyle = '#6B5B8A';
    ctx.font = '600 38px "Nunito", sans-serif';
    ctx.fillText('Weekly Focus Summary', 132, 386);

    const cx = 540;
    const cy = 740;
    const r = 210;
    ctx.lineWidth = 40;
    ctx.strokeStyle = '#EDE9FE';
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.stroke();

    ctx.strokeStyle = '#7C3AED';
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.arc(cx, cy, r, -Math.PI / 2, -Math.PI / 2 + (avgFocus / 100) * Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#2D1E4F';
    ctx.textAlign = 'center';
    ctx.font = '800 128px "Nunito", sans-serif';
    ctx.fillText(`${avgFocus}%`, cx, cy + 40);

    ctx.fillStyle = '#6D28D9';
    ctx.font = '700 36px "Nunito", sans-serif';
    ctx.fillText('GREAT FOCUS!', cx, cy + 106);

    ctx.textAlign = 'left';
    const rows = [
      ['TOTAL FOCUS TIME', `${Math.round(totalSeconds / 60)} mins`],
      ['SESSIONS COMPLETED', `${history.length}`],
      ['PRIVACY', '100% On-Device'],
    ];
    rows.forEach(([label, val], idx) => {
      const y = 1140 + idx * 165;
      ctx.fillStyle = '#6B5B8A';
      ctx.font = '700 32px "Nunito", sans-serif';
      ctx.fillText(label, 132, y);
      ctx.fillStyle = '#2D1E4F';
      ctx.font = '800 54px "Fredoka", sans-serif';
      ctx.fillText(val, 132, y + 62);
    });

    const url = canvas.toDataURL('image/png');
    const a = document.createElement('a');
    a.href = url;
    a.download = `blinkbonk-summary-${avgFocus}pct.png`;
    a.click();
    setNotice('Focus card saved as PNG.');
    window.setTimeout(() => setNotice(null), 2600);
  };

  return (
    <div className="max-w-md mx-auto w-full space-y-4">
      <div className="bg-white rounded-[32px] p-6 shadow-[0_14px_36px_-10px_rgba(109,40,217,0.18)] space-y-5">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="text-xl font-bold text-[#2D1E4F] font-display">Focus Stats</h2>
            <p className="text-xs font-semibold text-[#6B5B8A]">
              {history.length} sessions · {formatDurationClock(totalSeconds)} total
            </p>
          </div>
          <div className="text-2xl font-extrabold text-[#7C3AED] font-display tabular-nums">
            {avgFocus}%
          </div>
        </div>

        {notice && (
          <div className="px-4 py-2.5 rounded-2xl bg-[#EDE9FE] text-xs font-bold text-[#6D28D9]">
            {notice}
          </div>
        )}

        {history.length === 0 ? (
          <div className="h-44 flex items-center justify-center text-sm font-semibold text-[#6B5B8A] text-center">
            No sessions yet. Start a session on Home!
          </div>
        ) : (
          <div className="flex items-end justify-between gap-3 h-44 pt-4">
            {history.slice(-7).map((item) => (
              <div key={item.id} className="flex-1 flex flex-col items-center gap-1.5">
                <span className="text-[11px] font-bold tabular-nums text-[#2D1E4F]">
                  {item.avgFocus}%
                </span>
                <div className="w-full max-w-[36px] bg-[#EDE9FE] rounded-full h-28 flex items-end overflow-hidden">
                  <div
                    className="w-full rounded-full bg-gradient-to-t from-[#7C3AED] to-[#A855F7]"
                    style={{ height: `${Math.max(16, item.avgFocus)}%` }}
                  />
                </div>
                <span className="text-[11px] font-semibold text-[#6B5B8A]">{item.dateLabel}</span>
              </div>
            ))}
          </div>
        )}

        <div className="space-y-2.5 pt-2">
          <button
            type="button"
            onClick={downloadShareCard}
            className="w-full min-h-[48px] rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#6D28D9] text-white text-sm font-bold font-display flex items-center justify-center gap-2 cursor-pointer shadow-md"
          >
            <Download className="w-4 h-4" />
            <span>Share Focus Card</span>
          </button>

          <button
            type="button"
            onClick={onClearHistory}
            disabled={history.length === 0}
            className="w-full min-h-[44px] rounded-full bg-[#F5F0FF] text-[#6D28D9] disabled:opacity-45 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>Clear Stats</span>
          </button>
        </div>
      </div>
    </div>
  );
};
