package com.neurofocus.ai.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Persisted summary record for a study session.
 * Stores strictly numeric aggregates (no video frames or facial vectors).
 */
@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String subject;
    public int targetMinutes;
    public long startedAt;
    public long endedAt;
    public float avgFocus;
    public float avgFatigue;
    public int breaks;
    public boolean completed;

    public SessionEntity(String subject,
                         int targetMinutes,
                         long startedAt,
                         long endedAt,
                         float avgFocus,
                         float avgFatigue,
                         int breaks,
                         boolean completed) {
        this.subject = subject;
        this.targetMinutes = targetMinutes;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.avgFocus = avgFocus;
        this.avgFatigue = avgFatigue;
        this.breaks = breaks;
        this.completed = completed;
    }
}
