package com.neurofocus.ai.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Data access methods for study sessions and Focus DNA aggregates.
 */
@Dao
public interface SessionDao {
    @Insert
    long insert(SessionEntity session);

    @Update
    void update(SessionEntity session);

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    List<SessionEntity> getAllSessions();

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    SessionEntity getById(long id);

    @Query("SELECT * FROM sessions WHERE startedAt >= :sinceMs ORDER BY startedAt ASC")
    List<SessionEntity> getSessionsSince(long sinceMs);

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC LIMIT 1")
    SessionEntity getLatestSession();

    @Query("SELECT COUNT(*) FROM sessions")
    int countSessions();

    @Query("DELETE FROM sessions")
    void deleteAll();
}
