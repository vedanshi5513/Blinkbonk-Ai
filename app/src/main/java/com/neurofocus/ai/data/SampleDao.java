package com.neurofocus.ai.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/**
 * Data access methods for downsampled session biometric samples.
 */
@Dao
public interface SampleDao {
    @Insert
    void insertAll(List<SampleEntity> samples);

    @Query("SELECT * FROM samples WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    List<SampleEntity> getForSession(long sessionId);

    @Query("SELECT * FROM samples WHERE timestamp >= :sinceMs ORDER BY timestamp ASC")
    List<SampleEntity> getSamplesSince(long sinceMs);

    @Query("SELECT COUNT(*) FROM samples")
    int countSamples();

    @Query("DELETE FROM samples")
    void deleteAll();
}
