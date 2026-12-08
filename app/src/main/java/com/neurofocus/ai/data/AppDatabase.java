package com.neurofocus.ai.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Local-only Room database storing numeric focus sessions, mode, blink totals, downsampled samples, and goals.
 * Provides atomic wipeAllData() and daily streak calculation.
 */
@Database(
    entities = {SessionEntity.class, SampleEntity.class, GoalEntity.class},
    version = 2,
    exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract SessionDao sessionDao();

    public abstract SampleDao sampleDao();

    public abstract GoalDao goalDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "neurofocus_local.db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }

    public void wipeAllData() {
        runInTransaction(() -> {
            sampleDao().deleteAll();
            sessionDao().deleteAll();
            goalDao().deleteAll();
        });
    }

    public static List<SampleEntity> downsampleFiveSeconds(List<SampleEntity> raw) {
        if (raw == null || raw.isEmpty()) {
            return new ArrayList<>();
        }
        List<SampleEntity> compact = new ArrayList<>();
        long lastKeptTs = -1L;
        for (SampleEntity s : raw) {
            if (lastKeptTs < 0 || (s.timestamp - lastKeptTs) >= 5000L) {
                compact.add(s);
                lastKeptTs = s.timestamp;
            }
        }
        return compact;
    }

    /**
     * Computes consecutive daily streak (3+ days = Star Badge, 7+ days = Super Star Badge).
     */
    public static int computeStreakDays(List<SessionEntity> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return 0;
        }
        Set<Long> activeDays = new HashSet<>();
        for (SessionEntity s : sessions) {
            activeDays.add(toLocalEpochDay(s.startedAt));
        }

        long today = toLocalEpochDay(System.currentTimeMillis());
        long cursor = activeDays.contains(today) ? today : (activeDays.contains(today - 1) ? today - 1 : -1L);
        if (cursor < 0L) {
            return 0;
        }
        int streak = 0;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor--;
        }
        return streak;
    }

    public static String badgeForStreak(int streakDays) {
        if (streakDays >= 7) return "Super Star";
        if (streakDays >= 3) return "Star Badge";
        return "Starter";
    }

    private static long toLocalEpochDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return TimeUnit.MILLISECONDS.toDays(cal.getTimeInMillis());
    }

    /**
     * Seeds 7 days of realistic offline focus history (demonstrating 7-day Super Star streak).
     */
    public void seedSevenDayDemoData() {
        long now = System.currentTimeMillis();
        long dayMs = 24L * 60L * 60L * 1000L;
        String[] subjects = {"Study Session", "Screen Session", "Study Session", "Study Session", "Screen Session", "Study Session", "Study Session"};
        String[] modes = {"Study", "Screen", "Study", "Study", "Screen", "Study", "Study"};
        int[] hoursOfDay = {9, 11, 15, 19, 10, 14, 20};
        float[] focusScores = {88f, 92f, 84f, 79f, 91f, 94f, 89f};
        int[] blinks = {480, 520, 410, 360, 610, 540, 440};

        runInTransaction(() -> {
            for (int i = 6; i >= 0; i--) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(now - (i * dayMs));
                if (i > 0) {
                    cal.set(Calendar.HOUR_OF_DAY, hoursOfDay[6 - i]);
                    cal.set(Calendar.MINUTE, 0);
                }
                cal.set(Calendar.SECOND, 0);
                long start = cal.getTimeInMillis();
                long durationMs = (25L + (i % 3) * 10L) * 60L * 1000L;
                long end = start + durationMs;

                SessionEntity se = new SessionEntity(
                        subjects[6 - i],
                        modes[6 - i],
                        (int) (durationMs / 60000L),
                        start,
                        end,
                        focusScores[6 - i],
                        100f - focusScores[6 - i],
                        blinks[6 - i],
                        1,
                        true
                );
                long sid = sessionDao().insert(se);
                List<SampleEntity> samples = new ArrayList<>();
                for (long t = start; t <= end; t += 300000L) {
                    float f = Math.max(55f, Math.min(98f, focusScores[6 - i] - ((t - start) / 600000f) * 2.0f));
                    samples.add(new SampleEntity(sid, t, 0.29f, 16f, 0.14f, 2f, 4f, 1, f));
                }
                sampleDao().insertAll(samples);
            }
        });
    }
}
