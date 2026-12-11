package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "learning_progress")
data class LearningProgress(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val profileId: Int,
    
    val activityType: String, // math, reading, science, etc.
    
    val date: Long,
    
    val score: Int,
    
    val completed: Boolean = false
)