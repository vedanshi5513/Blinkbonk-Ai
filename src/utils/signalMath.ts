export type ActivityGuardState =
  | 'READY'
  | 'FOCUSED'
  | 'PAUSED'
  | 'DISTRACTED';

export interface FocusSessionRecord {
  id: string;
  dateLabel: string;
  hour: number;
  subject: string;
  durationSeconds: number;
  avgFocus: number;
}

export const INITIAL_HISTORY: FocusSessionRecord[] = [
  { id: 's1', dateLabel: 'Mon', hour: 8, subject: 'Deep Work', durationSeconds: 2700, avgFocus: 89 },
  { id: 's2', dateLabel: 'Tue', hour: 10, subject: 'Study', durationSeconds: 3600, avgFocus: 92 },
  { id: 's3', dateLabel: 'Wed', hour: 15, subject: 'Reading', durationSeconds: 2400, avgFocus: 78 },
  { id: 's4', dateLabel: 'Thu', hour: 9, subject: 'Coding', durationSeconds: 3900, avgFocus: 91 },
  { id: 's5', dateLabel: 'Fri', hour: 19, subject: 'Study', durationSeconds: 2100, avgFocus: 74 },
  { id: 's6', dateLabel: 'Sat', hour: 11, subject: 'Deep Work', durationSeconds: 3000, avgFocus: 87 },
];

export function formatDurationClock(totalSeconds: number): string {
  const hrs = Math.floor(totalSeconds / 3600);
  const mins = Math.floor((totalSeconds % 3600) / 60);
  const secs = totalSeconds % 60;
  if (hrs > 0) {
    return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
