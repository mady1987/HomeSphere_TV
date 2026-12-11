package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.DailyChallengeDao
import com.homesphere.tv.data.local.entities.DailyChallenge
import kotlinx.coroutines.flow.Flow

class DailyChallengeRepository(private val challengeDao: DailyChallengeDao) {
    suspend fun getDailyChallengeForDate(profileId: Int, date: Long): DailyChallenge? =
        challengeDao.getDailyChallengeForDate(profileId, date)
    
    suspend fun getUncompletedDailyChallenge(profileId: Int): DailyChallenge? =
        challengeDao.getUncompletedDailyChallenge(profileId)
    
    suspend fun addChallenge(challenge: DailyChallenge) {
        challengeDao.insertChallenge(challenge)
    }
    
    suspend fun updateChallenge(challenge: DailyChallenge) {
        challengeDao.updateChallenge(challenge)
    }
    
    suspend fun getCompletedCountForPeriod(profileId: Int, startDate: Long): Int =
        challengeDao.getCompletedCountForPeriod(profileId, startDate)
}