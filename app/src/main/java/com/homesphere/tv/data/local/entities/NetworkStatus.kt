package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "network_status")
data class NetworkStatus(
    @PrimaryKey
    val id: Int = 1,
    val isConnected: Boolean = false,
    val wifiSsid: String? = null,
    val ipAddress: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
