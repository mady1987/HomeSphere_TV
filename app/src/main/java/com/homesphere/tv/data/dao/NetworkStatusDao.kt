package com.homesphere.tv.data.dao

import androidx.room.*
import com.homesphere.tv.data.local.entities.NetworkStatus

@Dao
interface NetworkStatusDao {

    @Query("SELECT * FROM network_status WHERE id = 1")
    suspend fun getStatus(): NetworkStatus?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatus(status: NetworkStatus): Long

    @Update
    suspend fun updateStatus(status: NetworkStatus)

    @Query("UPDATE network_status SET isConnected = :isConnected, wifiSsid = :wifiSsid," +
           " ipAddress = :ipAddress, lastUpdated = :lastUpdated WHERE id = 1")
    suspend fun updateStatus(
        isConnected: Boolean,
        wifiSsid: String?,
        ipAddress: String?,
        lastUpdated: Long
    )
}
