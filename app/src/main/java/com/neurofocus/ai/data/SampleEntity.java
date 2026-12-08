package com.neurofocus.ai.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Downsampled (~1 sample per 5s) numeric biometric time-series point.
 * Faces are never stored; only scalar EAR, blink, brow, pose, and score metrics.
 */
@Entity(
    tableName = "samples",
    foreignKeys = @ForeignKey(
        entity = SessionEntity.class,
        parentColumns = "id",
        childColumns = "sessionId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("sessionId"), @Index("timestamp")}
)
public class SampleEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long sessionId;
    public long timestamp;
    public float ear;
    public float blinkRate;
    public float browTension;
    public float yaw;
    public float pitch;
    public int faceCount;
    public float focusScore;

    public SampleEntity(long sessionId,
                        long timestamp,
                        float ear,
                        float blinkRate,
                        float browTension,
                        float yaw,
                        float pitch,
                        int faceCount,
                        float focusScore) {
        this.sessionId = sessionId;
        this.timestamp = timestamp;
        this.ear = ear;
        this.blinkRate = blinkRate;
        this.browTension = browTension;
        this.yaw = yaw;
        this.pitch = pitch;
        this.faceCount = faceCount;
        this.focusScore = focusScore;
    }
}
