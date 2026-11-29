package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.FamilyProfileDao
import com.homesphere.tv.data.local.entities.FamilyProfile
import com.homesphere.tv.data.local.entities.ProfileType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FamilyProfileRepository(private val profileDao: FamilyProfileDao) {
    
    fun getAllProfiles(): Flow<List<FamilyProfile>> = profileDao.getAllProfiles()
    
    suspend fun addProfile(
        name: String,
        type: ProfileType,
        age: Int?,
        avatarId: Int
    ): Long = profileDao.insertProfile(FamilyProfile(
        name = name,
        type = type,
        age = age,
        avatarId = avatarId,
        isActive = type == ProfileType.PARENT
    ))
    
    suspend fun setActiveProfile(id: Int) {
        profileDao.setProfileActive(id, true)
    }
    
    suspend fun deactivateProfile(id: Int) {
        profileDao.setProfileActive(id, false)
    }
    
    suspend fun deleteProfile(id: Int) {
        val profile = profileDao.getAllProfiles().first().firstOrNull { it.id == id }
        profile?.let { profileDao.deleteProfile(it) }
    }
    
    suspend fun getActiveProfile(): FamilyProfile? = profileDao.getActiveProfile()
}
