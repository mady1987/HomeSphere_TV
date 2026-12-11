package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.Achievement
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements WHERE profileId = :profileId ORDER BY dateEarned DESC")
    fun getAchievementsForProfile(profileId: Int): Flow<List<Achievement>>
    
    @Insert
    suspend fun insertAchievement(achievement: Achievement)
    
    @Query("SELECT * FROM achievements WHERE profileId = :profileId AND achievementType = :type LIMIT 1")
    suspend fun getAchievementByType(profileId: Int, type: String): Achievement?
    
    @Query("SELECT COUNT(*) FROM achievements WHERE profileId = :profileId")
    suspend fun getAchievementCount(profileId: Int): Int
}