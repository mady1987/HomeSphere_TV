package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.LearningProgressDao
import com.homesphere.tv.data.local.entities.LearningProgress
import kotlinx.coroutines.flow.Flow

class LearningProgressRepository(private val progressDao: LearningProgressDao) {
    fun getProgressForProfile(profileId: Int): Flow<List<LearningProgress>> = 
        progressDao.getProgressForProfile(profileId)
    
    suspend fun addProgress(progress: LearningProgress) {
        progressDao.insertProgress(progress)
    }
    
    suspend fun updateProgress(progress: LearningProgress) {
        progressDao.updateProgress(progress)
    }
    
    suspend fun getCompletedCount(profileId: Int): Int = 
        progressDao.getCompletedCount(profileId)
        
    suspend fun getTotalScore(profileId: Int): Int = 
        progressDao.getTotalScore(profileId)
}