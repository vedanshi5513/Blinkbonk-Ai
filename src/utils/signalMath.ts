export type FocusMode = 'STUDY' | 'SCREEN' | 'BREAK';
export type EyeStrainLevel = 'Low' | 'Medium' | 'High';
export type CognitiveLoadLevel = 'Low' | 'Medium' | 'High';
export type TeddyCostume = 'none' | 'sunglasses' | 'crown' | 'hoodie';

export interface CostumeShopItem {
  id: Exclude<TeddyCostume, 'none'>;
  name: string;
  price: number;
}

export const TEDDY_COSTUMES: CostumeShopItem[] = [
  { id: 'sunglasses', name: 'Sunglasses', price: 30 },
  { id: 'crown', name: 'Crown', price: 50 },
  { id: 'hoodie', name: 'Hoodie', price: 40 },
];

export interface GoalPlannerState {
  subject: string;
  targetHours: number;
  completedMinutes: number;
}

export interface FocusSessionRecord {
  id: string;
  timestamp: number;
  dateLabel: string;
  hour: number;
  mode: 'Study' | 'Screen' | 'Break';
  subject: string;
  durationSeconds: number;
  avgFocus: number;
  totalBlinks: number;
  eyeStrain: EyeStrainLevel;
}

export function computeStreakDays(sessions: FocusSessionRecord[]): number {
  if (sessions.length === 0) return 0;
  const toEpochDay = (ms: number) => {
    const d = new Date(ms);
    d.setHours(0, 0, 0, 0);
    return Math.floor(d.getTime() / 86_400_000);
  };

  const activeDays = new Set<number>(sessions.map((s) => toEpochDay(s.timestamp)));
  const today = toEpochDay(Date.now());
  let cursor = activeDays.has(today) ? today : activeDays.has(today - 1) ? today - 1 : -1;
  if (cursor < 0) return 0;

  let streak = 0;
  while (activeDays.has(cursor)) {
    streak += 1;
    cursor -= 1;
  }
  return streak;
}

export function badgeForStreak(streakDays: number): 'Super Star' | 'Star Badge' | 'Starter' {
  if (streakDays >= 7) return 'Super Star';
  if (streakDays >= 3) return 'Star Badge';
  return 'Starter';
}

export function computeGoldenHour(
  sessions: FocusSessionRecord[]
): { hourLabel: string; avgFocus: number } | null {
  if (sessions.length === 0) return null;
  const buckets = new Map<number, { sum: number; count: number }>();
  for (const s of sessions) {
    const h = Math.max(0, Math.min(23, s.hour));
    const prev = buckets.get(h) || { sum: 0, count: 0 };
    buckets.set(h, { sum: prev.sum + s.avgFocus, count: prev.count + 1 });
  }
  let bestHour = 0;
  let bestAvg = -1;
  for (const [h, stat] of buckets.entries()) {
    const avg = stat.sum / stat.count;
    if (avg > bestAvg) {
      bestAvg = avg;
      bestHour = h;
    }
  }
  const formatHr = (h: number) => {
    const suffix = h >= 12 ? 'PM' : 'AM';
    const h12 = h % 12 === 0 ? 12 : h % 12;
    return `${h12}:00 ${suffix}`;
  };
  return {
    hourLabel: `${formatHr(bestHour)} - ${formatHr((bestHour + 1) % 24)}`,
    avgFocus: Math.round(bestAvg),
  };
}

export function buildSevenDayDemoHistory(): FocusSessionRecord[] {
  const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const modes: Array<'Study' | 'Screen'> = ['Study', 'Screen', 'Study', 'Study', 'Screen', 'Study', 'Study'];
  const scores = [88, 92, 84, 79, 91, 94, 89];
  const blinks = [420, 480, 390, 350, 520, 490, 440];
  const hours = [9, 11, 15, 19, 10, 14, 20];
  const now = Date.now();

  return Array.from({ length: 7 }, (_, idx) => {
    const offset = 6 - idx;
    const d = new Date(now - offset * 86_400_000);
    if (offset > 0) {
      d.setHours(hours[idx], 0, 0, 0);
    }
    const mode = modes[idx];
    return {
      id: `demo-${idx}-${d.getTime()}`,
      timestamp: d.getTime(),
      dateLabel: days[d.getDay()],
      hour: d.getHours(),
      mode,
      subject: `${mode} Session`,
      durationSeconds: (25 + (idx % 3) * 10) * 60,
      avgFocus: scores[idx],
      totalBlinks: blinks[idx],
      eyeStrain: scores[idx] >= 85 ? 'Low' : 'Medium',
    };
  });
}

export function formatDurationClock(totalSeconds: number): string {
  const hrs = Math.floor(totalSeconds / 3600);
  const mins = Math.floor((totalSeconds % 3600) / 60);
  const secs = totalSeconds % 60;
  if (hrs > 0) {
    return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
