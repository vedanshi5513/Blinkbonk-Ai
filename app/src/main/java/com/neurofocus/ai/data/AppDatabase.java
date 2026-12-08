package com.neurofocus.ai.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Local-only Room database storing numeric study sessions, downsampled samples, and goals.
 * Provides atomic wipeAllData() for strict user privacy control.
 */
@Database(
    entities = {SessionEntity.class, SampleEntity.class, GoalEntity.class},
    version = 1,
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
                    ).build();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Wipes every table in Room synchronously (call from background thread).
     */
    public void wipeAllData() {
        runInTransaction(() -> {
            sampleDao().deleteAll();
            sessionDao().deleteAll();
            goalDao().deleteAll();
        });
    }

    /**
     * Downsamples raw frame samples to ~1 sample per 5 seconds to keep storage minimal.
     */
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
     * Seeds 7 days of realistic offline study history (used by Focus DNA demo/testing).
     */
    public void seedSevenDayDemoData() {
        long now = System.currentTimeMillis();
        long dayMs = 24L * 60L * 60L * 1000L;
        String[] subjects = {"Physics", "Maths", "Organic Chem", "Biology", "Physics", "Maths", "CS Algo"};
        int[] hoursOfDay = {7, 9, 16, 19, 8, 10, 20};
        float[] focusScores = {86f, 89f, 74f, 69f, 88f, 91f, 78f};

        runInTransaction(() -> {
            for (int i = 6; i >= 0; i--) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(now - (i * dayMs));
                cal.set(Calendar.HOUR_OF_DAY, hoursOfDay[6 - i]);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                long start = cal.getTimeInMillis();
                long durationMs = (45L + (i % 3) * 20L) * 60L * 1000L;
                long end = start + durationMs;

                SessionEntity se = new SessionEntity(
                        subjects[6 - i],
                        (int) (durationMs / 60000L),
                        start,
                        end,
                        focusScores[6 - i],
                        100f - focusScores[6 - i],
                        1 + (i % 2),
                        true
                );
                long sid = sessionDao().insert(se);
                List<SampleEntity> samples = new ArrayList<>();
                for (long t = start; t <= end; t += 300000L) {
                    float f = Math.max(45f, Math.min(98f, focusScores[6 - i] - ((t - start) / 600000f) * 2.5f));
                    samples.add(new SampleEntity(sid, t, 0.29f, 16f, 0.18f, 2f, 4f, 1, f));
                }
                sampleDao().insertAll(samples);
            }
        });
    }
}
