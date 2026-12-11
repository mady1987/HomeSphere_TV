package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_challenges")
data class DailyChallenge(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val profileId: Int,
    
    val challengeType: String, // math, reading, science
    
    val title: String,
    
    val description: String,
    
    val date: Long,
    
    val completed: Boolean = false,
    
    val pointsAwarded: Int
)