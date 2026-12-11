package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val profileId: Int,
    
    val achievementType: String, // "first_challenge", "math_master", etc.
    
    val dateEarned: Long,
    
    val description: String,
    
    val iconResource: Int
)