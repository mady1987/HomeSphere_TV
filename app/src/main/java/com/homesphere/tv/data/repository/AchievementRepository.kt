package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.AchievementDao
import com.homesphere.tv.data.local.entities.Achievement
import kotlinx.coroutines.flow.Flow

class AchievementRepository(private val achievementDao: AchievementDao) {
    fun getAchievementsForProfile(profileId: Int): Flow<List<Achievement>> = 
        achievementDao.getAchievementsForProfile(profileId)
    
    suspend fun addAchievement(achievement: Achievement) {
        achievementDao.insertAchievement(achievement)
    }
    
    suspend fun getAchievementByType(profileId: Int, type: String): Achievement? =
        achievementDao.getAchievementByType(profileId, type)
        
    suspend fun getAchievementCount(profileId: Int): Int = 
        achievementDao.getAchievementCount(profileId)
}