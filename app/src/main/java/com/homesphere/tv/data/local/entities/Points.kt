package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "points")
data class Points(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val profileId: Int,
    
    val amount: Int,
    
    val reason: String, // completing_challenge, completing_lesson, etc.
    
    val date: Long
)