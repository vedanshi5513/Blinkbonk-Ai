import React, { useState } from 'react';
import { Award, Clock, Download, Flame, Sparkles, Star, Trash2 } from 'lucide-react';
import {
  badgeForStreak,
  buildSevenDayDemoHistory,
  computeGoldenHour,
  computeStreakDays,
  formatDurationClock,
  type FocusSessionRecord,
} from '../utils/signalMath';

interface InsightsViewProps {
  history: FocusSessionRecord[];
  onLoadSampleHistory: (records: FocusSessionRecord[]) => void;
  onClearHistory: () => void;
}

export const InsightsView: React.FC<InsightsViewProps> = ({
  history,
  onLoadSampleHistory,
  onClearHistory,
}) => {
  const [notice, setNotice] = useState<string | null>(null);

  const streakDays = computeStreakDays(history);
  const badge = badgeForStreak(streakDays);
  const goldenHour = computeGoldenHour(history);

  const today = new Date();
  const todaySessions = history.filter((s) => {
    const d = new Date(s.timestamp);
    return (
      d.getFullYear() === today.getFullYear() &&
      d.getMonth() === today.getMonth() &&
      d.getDate() === today.getDate()
    );
  });

  const avgFocus =
    history.length > 0
      ? Math.round(history.reduce((sum, s) => sum + s.avgFocus, 0) / history.length)
      : 92;

  const todaySeconds = todaySessions.reduce((sum, s) => sum + s.durationSeconds, 0);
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

    ctx.fillStyle = '#1A0B2E';
    ctx.fillRect(0, 0, 1080, 1920);

    ctx.fillStyle = '#241442';
    ctx.beginPath();
    ctx.roundRect(72, 160, 936, 1580, 64);
    ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 68px "Fredoka", sans-serif';
    ctx.fillText('Blinkbonk AI', 132, 300);

    ctx.fillStyle = '#C4B5FD';
    ctx.font = '600 38px "Nunito", sans-serif';
    ctx.fillText(`Daily Report · ${badge}`, 132, 366);

    const cx = 540;
    const cy = 700;
    const r = 205;
    ctx.lineWidth = 40;
    ctx.strokeStyle = '#3B2870';
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.stroke();

    ctx.strokeStyle = '#8B5CF6';
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.arc(cx, cy, r, -Math.PI / 2, -Math.PI / 2 + (avgFocus / 100) * Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'center';
    ctx.font = '800 124px "Nunito", sans-serif';
    ctx.fillText(`${avgFocus}%`, cx, cy + 40);

    ctx.fillStyle = '#C4B5FD';
    ctx.font = '700 36px "Nunito", sans-serif';
    ctx.fillText(`${streakDays} DAY STREAK`, cx, cy + 106);

    ctx.textAlign = 'left';
    const rows = [
      ['TOTAL FOCUS TIME', `${Math.round(totalSeconds / 60)} mins`],
      ['BEST SESSION', bestSession ? `${bestSession.avgFocus}% · ${bestSession.subject}` : '--'],
      ['FOCUS DNA GOLDEN HOUR', goldenHour ? `${goldenHour.hourLabel} (${goldenHour.avgFocus}%)` : '--'],
    ];
    rows.forEach(([label, val], idx) => {
      const y = 1090 + idx * 170;
      ctx.fillStyle = '#C4B5FD';
      ctx.font = '700 30px "Nunito", sans-serif';
      ctx.fillText(label, 132, y);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = '800 48px "Fredoka", sans-serif';
      ctx.fillText(val, 132, y + 60);
    });

    const url = canvas.toDataURL('image/png');
    const a = document.createElement('a');
    a.href = url;
    a.download = `blinkbonk-share-card-${avgFocus}pct.png`;
    a.click();
    setNotice('Share card saved! Ready for Instagram & WhatsApp.');
    window.setTimeout(() => setNotice(null), 3000);
  };

  return (
    <div className="max-w-md mx-auto w-full space-y-3.5">
      {/* Streak & Badges Card */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[24px] px-5 py-4 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="w-11 h-11 rounded-2xl bg-[#251948] flex items-center justify-center text-[#A855F7]">
            <Flame className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold text-purple-300">Daily Streak</div>
            <div className="text-lg font-extrabold text-white font-display">
              {streakDays} {streakDays === 1 ? 'Day' : 'Days'}
            </div>
          </div>
        </div>

        <div className="px-3.5 py-2 rounded-full bg-[#6D28D9] text-white text-xs font-extrabold font-display flex items-center gap-1.5">
          {badge === 'Super Star' ? (
            <Sparkles className="w-4 h-4" />
          ) : badge === 'Star Badge' ? (
            <Star className="w-4 h-4" />
          ) : (
            <Award className="w-4 h-4" />
          )}
          <span>
            {badge === 'Super Star'
              ? 'Super Star (7d+)'
              : badge === 'Star Badge'
              ? 'Star Badge (3d+)'
              : 'Starter'}
          </span>
        </div>
      </div>

      {/* Focus DNA Golden Hours Callout */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[24px] px-5 py-3.5 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[#251948] flex items-center justify-center text-amber-300 shrink-0">
            <Clock className="w-5 h-5" />
          </div>
          <div>
            <div className="text-xs font-bold text-amber-300 font-display">Focus DNA · Golden Hours</div>
            <div className="text-sm font-extrabold text-white font-display">
              {goldenHour
                ? `${goldenHour.hourLabel} (${goldenHour.avgFocus}% peak)`
                : 'Complete a session to unlock your peak hour'}
            </div>
          </div>
        </div>
      </div>

      {/* Daily Report Card */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[28px] p-5 space-y-4">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="text-xl font-bold text-white font-display">Daily Report Card</h2>
            <p className="text-xs font-semibold text-purple-300">
              {history.length} sessions · {formatDurationClock(totalSeconds)} total
            </p>
          </div>
          <div className="text-2xl font-extrabold text-[#A855F7] font-display tabular-nums">
            {avgFocus}%
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <div className="bg-[#251948] rounded-2xl p-3">
            <div className="text-[11px] font-semibold text-purple-300">Today Focus Time</div>
            <div className="text-base font-extrabold text-white font-display mt-0.5">
              {Math.max(0, Math.round(todaySeconds / 60))} mins
            </div>
          </div>
          <div className="bg-[#251948] rounded-2xl p-3">
            <div className="text-[11px] font-semibold text-purple-300">Best Session</div>
            <div className="text-base font-extrabold text-white font-display mt-0.5">
              {bestSession ? `${bestSession.avgFocus}% · ${bestSession.subject}` : '--'}
            </div>
          </div>
        </div>

        {notice && (
          <div className="px-4 py-2 rounded-2xl bg-[#2E2057] text-xs font-bold text-purple-200">
            {notice}
          </div>
        )}

        {history.length === 0 ? (
          <div className="h-36 flex items-center justify-center text-sm font-semibold text-purple-300 text-center">
            No sessions yet. Start a session on Home!
          </div>
        ) : (
          <div className="flex items-end justify-between gap-2.5 h-36 pt-3">
            {history.slice(-7).map((item) => (
              <div key={item.id} className="flex-1 flex flex-col items-center gap-1">
                <span className="text-[11px] font-bold tabular-nums text-white">
                  {item.avgFocus}%
                </span>
                <div className="w-full max-w-[34px] bg-[#2E2057] rounded-full h-24 flex items-end overflow-hidden">
                  <div
                    className="w-full rounded-full bg-gradient-to-t from-[#7C3AED] to-[#C084FC]"
                    style={{ height: `${Math.max(16, item.avgFocus)}%` }}
                  />
                </div>
                <span className="text-[11px] font-semibold text-purple-300">{item.dateLabel}</span>
              </div>
            ))}
          </div>
        )}

        <div className="space-y-2 pt-1">
          <button
            type="button"
            onClick={downloadShareCard}
            className="w-full min-h-[46px] rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#6D28D9] text-white text-sm font-bold font-display flex items-center justify-center gap-2 cursor-pointer shadow-md"
          >
            <Download className="w-4 h-4" />
            <span>Share Card (Instagram / WhatsApp)</span>
          </button>

          <button
            type="button"
            onClick={() => onLoadSampleHistory(buildSevenDayDemoHistory())}
            className="w-full min-h-[42px] rounded-full bg-[#2E2057] text-purple-200 text-xs font-bold cursor-pointer"
          >
            Load Sample Week (7-Day Streak)
          </button>
        </div>
      </div>

      {/* Session History List */}
      <div className="bg-[#1B1236] border border-[#33245E] rounded-[28px] p-5 space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-bold text-white font-display">Session History</h3>
          {history.length > 0 && (
            <button
              type="button"
              onClick={onClearHistory}
              className="text-xs font-bold text-rose-400 flex items-center gap-1 cursor-pointer"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>Clear</span>
            </button>
          )}
        </div>

        {history.length === 0 ? (
          <p className="text-xs font-semibold text-purple-300">
            Completed sessions with subject, mode, focus score, and blinks appear here.
          </p>
        ) : (
          <div className="space-y-2">
            {[...history].reverse().slice(0, 10).map((item) => (
              <div
                key={item.id}
                className="rounded-2xl bg-[#251948] px-3.5 py-2.5 flex items-center justify-between gap-2"
              >
                <div>
                  <div className="text-sm font-bold text-white font-display">
                    {item.subject} · {item.mode} Mode
                  </div>
                  <div className="text-[11px] font-semibold text-purple-300">
                    {item.dateLabel} · {formatDurationClock(item.durationSeconds)} · {item.totalBlinks} blinks
                  </div>
                </div>
                <div className="text-base font-extrabold text-[#A855F7] font-display tabular-nums">
                  {item.avgFocus}%
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
