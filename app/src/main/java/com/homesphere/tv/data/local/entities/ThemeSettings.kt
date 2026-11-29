package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "theme_settings")
data class ThemeSettings(
    @PrimaryKey
    val id: Int = 1,
    val themeMode: String = "DARK",
    val soundEnabled: Boolean = true,
    val notificationEnabled: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)
