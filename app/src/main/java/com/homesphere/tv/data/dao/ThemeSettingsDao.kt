package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.ThemeSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemeSettingsDao {

    @Query("SELECT * FROM theme_settings WHERE id = 1")
    suspend fun getSettings(): ThemeSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: ThemeSettings): Long

    @Update
    suspend fun updateSettings(settings: ThemeSettings)

    @Query("UPDATE theme_settings SET themeMode = :themeMode, soundEnabled = :soundEnabled," +
           " notificationEnabled = :notificationEnabled WHERE id = 1")
    suspend fun updateSettings(
        themeMode: String,
        soundEnabled: Boolean,
        notificationEnabled: Boolean
    )

    @Query("SELECT * FROM theme_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<ThemeSettings?>
}
