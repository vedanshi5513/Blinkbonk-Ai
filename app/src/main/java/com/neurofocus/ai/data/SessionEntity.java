package com.neurofocus.ai.data;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * Persisted summary record for a Blinkbonk session.
 * Stores strictly numeric aggregates + mode (no video frames or facial vectors).
 */
@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String subject;
    public String mode;
    public int targetMinutes;
    public long startedAt;
    public long endedAt;
    public float avgFocus;
    public float avgFatigue;
    public int totalBlinks;
    public int breaks;
    public boolean completed;

    public SessionEntity(String subject,
                         String mode,
                         int targetMinutes,
                         long startedAt,
                         long endedAt,
                         float avgFocus,
                         float avgFatigue,
                         int totalBlinks,
                         int breaks,
                         boolean completed) {
        this.subject = subject;
        this.mode = mode != null ? mode : "Study";
        this.targetMinutes = targetMinutes;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.avgFocus = avgFocus;
        this.avgFatigue = avgFatigue;
        this.totalBlinks = totalBlinks;
        this.breaks = breaks;
        this.completed = completed;
    }

    @Ignore
    public SessionEntity(String subject,
                         int targetMinutes,
                         long startedAt,
                         long endedAt,
                         float avgFocus,
                         float avgFatigue,
                         int breaks,
                         boolean completed) {
        this(subject, "Study", targetMinutes, startedAt, endedAt, avgFocus, avgFatigue, 0, breaks, completed);
    }
}
