package com.homesphere.tv.data.repository

import android.content.Context
import com.homesphere.tv.data.dao.NetworkStatusDao
import com.homesphere.tv.data.dao.ThemeSettingsDao
import com.homesphere.tv.data.local.entities.NetworkStatus
import com.homesphere.tv.data.local.entities.ThemeSettings

class SettingsRepository(
    private val settingsDao: ThemeSettingsDao,
    private val networkStatusDao: NetworkStatusDao,
    private val context: Context
) {

    suspend fun getTheme(): ThemeSettings? = settingsDao.getSettings()

    suspend fun setTheme(themeMode: String, soundEnabled: Boolean, notificationEnabled: Boolean) {
        settingsDao.updateSettings(themeMode, soundEnabled, notificationEnabled)
    }

    suspend fun updateNetworkStatus(
        isConnected: Boolean,
        wifiSsid: String?,
        ipAddress: String?
    ) {
        val current = networkStatusDao.getStatus() ?: NetworkStatus()
        current.copy(
            isConnected = isConnected,
            wifiSsid = wifiSsid,
            ipAddress = ipAddress,
            lastUpdated = System.currentTimeMillis()
        ).let { networkStatusDao.updateStatus(it) }
    }

    // Aquarium settings
    fun getAquariumSettings(): AquariumSettings {
        val prefs = context.getSharedPreferences("aquarium_settings", Context.MODE_PRIVATE)
        return AquariumSettings(
            isEnabled = prefs.getBoolean("aquarium_enabled", true),
            fishCount = prefs.getInt("fish_count", 15),
            swimmingSpeed = prefs.getFloat("swimming_speed", 1.0f),
            lightingIntensity = prefs.getFloat("lighting_intensity", 1.0f),
            bubbleDensity = prefs.getInt("bubble_density", 20),
            cameraMovement = prefs.getBoolean("camera_movement", true),
            graphicsQuality = prefs.getString("graphics_quality", "medium") ?: "medium"
        )
    }

    fun setAquariumSettings(settings: AquariumSettings) {
        val prefs = context.getSharedPreferences("aquarium_settings", Context.MODE_PRIVATE)
        with(prefs.edit()) {
            putBoolean("aquarium_enabled", settings.isEnabled)
            putInt("fish_count", settings.fishCount)
            putFloat("swimming_speed", settings.swimmingSpeed)
            putFloat("lighting_intensity", settings.lightingIntensity)
            putInt("bubble_density", settings.bubbleDensity)
            putBoolean("camera_movement", settings.cameraMovement)
            putString("graphics_quality", settings.graphicsQuality)
            apply()
        }
    }
}

data class AquariumSettings(
    val isEnabled: Boolean = true,
    val fishCount: Int = 15,
    val swimmingSpeed: Float = 1.0f,
    val lightingIntensity: Float = 1.0f,
    val bubbleDensity: Int = 20,
    val cameraMovement: Boolean = true,
    val graphicsQuality: String = "medium" // low, medium, high
)
