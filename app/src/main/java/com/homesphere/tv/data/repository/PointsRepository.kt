package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.PointsDao
import com.homesphere.tv.data.local.entities.Points
import kotlinx.coroutines.flow.Flow

class PointsRepository(private val pointsDao: PointsDao) {
    fun getPointsHistoryForProfile(profileId: Int): Flow<List<Points>> = 
        pointsDao.getPointsHistoryForProfile(profileId)
    
    suspend fun addPoints(points: Points) {
        pointsDao.insertPoints(points)
    }
    
    suspend fun getTotalPoints(profileId: Int): Int = 
        pointsDao.getTotalPoints(profileId)
}