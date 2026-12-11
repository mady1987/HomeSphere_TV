package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.DailyChallenge
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyChallengeDao {
    @Query("SELECT * FROM daily_challenges WHERE profileId = :profileId AND date = :date LIMIT 1")
    suspend fun getDailyChallengeForDate(profileId: Int, date: Long): DailyChallenge?
    
    @Query("SELECT * FROM daily_challenges WHERE profileId = :profileId AND completed = 0 ORDER BY date ASC LIMIT 1")
    suspend fun getUncompletedDailyChallenge(profileId: Int): DailyChallenge?
    
    @Insert
    suspend fun insertChallenge(challenge: DailyChallenge)
    
    @Update
    suspend fun updateChallenge(challenge: DailyChallenge)
    
    @Query("SELECT COUNT(*) FROM daily_challenges WHERE profileId = :profileId AND completed = 1 AND date >= :startDate")
    suspend fun getCompletedCountForPeriod(profileId: Int, startDate: Long): Int
}