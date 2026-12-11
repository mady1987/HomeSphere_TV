package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.LearningProgress
import kotlinx.coroutines.flow.Flow

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress WHERE profileId = :profileId ORDER BY date DESC")
    fun getProgressForProfile(profileId: Int): Flow<List<LearningProgress>>
    
    @Query("SELECT * FROM learning_progress WHERE profileId = :profileId AND activityType = :activityType ORDER BY date DESC LIMIT 10")
    fun getRecentProgress(profileId: Int, activityType: String): Flow<List<LearningProgress>>
    
    @Insert
    suspend fun insertProgress(progress: LearningProgress)
    
    @Update
    suspend fun updateProgress(progress: LearningProgress)
    
    @Query("SELECT COUNT(*) FROM learning_progress WHERE profileId = :profileId AND completed = 1")
    suspend fun getCompletedCount(profileId: Int): Int
    
    @Query("SELECT SUM(score) FROM learning_progress WHERE profileId = :profileId")
    suspend fun getTotalScore(profileId: Int): Int
}