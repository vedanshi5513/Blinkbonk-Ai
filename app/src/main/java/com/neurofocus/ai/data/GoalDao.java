package com.neurofocus.ai.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/**
 * Data access methods for adaptive study goals.
 */
@Dao
public interface GoalDao {
    @Insert
    long insert(GoalEntity goal);

    @Query("SELECT * FROM goals ORDER BY createdAt DESC LIMIT 1")
    GoalEntity getLatestGoal();

    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    List<GoalEntity> getAllGoals();

    @Query("SELECT COUNT(*) FROM goals")
    int countGoals();

    @Query("DELETE FROM goals")
    void deleteAll();
}
