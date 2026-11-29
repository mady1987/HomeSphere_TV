package com.homesphere.tv.data.repository

import com.homesphere.tv.data.dao.NetworkStatusDao
import com.homesphere.tv.data.dao.ThemeSettingsDao
import com.homesphere.tv.data.local.entities.NetworkStatus
import com.homesphere.tv.data.local.entities.ThemeSettings

class SettingsRepository(
    private val settingsDao: ThemeSettingsDao,
    private val networkStatusDao: NetworkStatusDao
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
}
