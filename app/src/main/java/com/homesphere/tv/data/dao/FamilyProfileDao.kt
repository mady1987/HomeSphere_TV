package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.FamilyProfile
import com.homesphere.tv.data.local.entities.ProfileType
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyProfileDao {

    @Query("SELECT * FROM family_profiles ORDER BY id")
    fun getAllProfiles(): Flow<List<FamilyProfile>>

    @Query("SELECT * FROM family_profiles WHERE isActive = 1 LIMIT 1")
    fun getActiveProfile(): FamilyProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: FamilyProfile): Long

    @Update
    suspend fun updateProfile(profile: FamilyProfile)

    @Delete
    suspend fun deleteProfile(profile: FamilyProfile)

    @Query("UPDATE family_profiles SET isActive = :isActive WHERE id = :id")
    suspend fun setProfileActive(id: Int, isActive: Boolean)

    @Query("DELETE FROM family_profiles WHERE id != :parentId AND type = 'CHILD'")
    suspend fun deleteChildProfiles(parentId: Int)

    @Query("SELECT COUNT(*) FROM family_profiles")
    fun getProfileCount(): Int

    @Query("SELECT * FROM family_profiles WHERE name LIKE '%' || :searchTerm || '%' OR" +
           " (type = 'CHILD' AND age IS NOT NULL AND age >= :minAge)")
    suspend fun searchProfiles(searchTerm: String, minAge: Int): List<FamilyProfile>
}
