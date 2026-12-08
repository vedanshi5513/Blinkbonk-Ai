package com.neurofocus.ai.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * User-defined study goal (subject + target duration) for adaptive block pacing.
 */
@Entity(tableName = "goals")
public class GoalEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String subject;
    public int targetMinutes;
    public long createdAt;

    public GoalEntity(String subject, int targetMinutes, long createdAt) {
        this.subject = subject;
        this.targetMinutes = targetMinutes;
        this.createdAt = createdAt;
    }
}
