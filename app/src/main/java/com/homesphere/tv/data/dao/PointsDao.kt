package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.Points
import kotlinx.coroutines.flow.Flow

@Dao
interface PointsDao {
    @Query("SELECT * FROM points WHERE profileId = :profileId ORDER BY date DESC")
    fun getPointsHistoryForProfile(profileId: Int): Flow<List<Points>>
    
    @Insert
    suspend fun insertPoints(points: Points)
    
    @Query("SELECT SUM(amount) FROM points WHERE profileId = :profileId")
    suspend fun getTotalPoints(profileId: Int): Int
    
    @Query("SELECT * FROM points WHERE profileId = :profileId AND date >= :startDate AND date <= :endDate")
    suspend fun getPointsForPeriod(profileId: Int, startDate: Long, endDate: Long): List<Points>
}