package com.homesphere.tv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.homesphere.tv.data.dao.FamilyProfileDao
import com.homesphere.tv.data.dao.NetworkStatusDao
import com.homesphere.tv.data.dao.ThemeSettingsDao
import com.homesphere.tv.data.local.entities.FamilyProfile
import com.homesphere.tv.data.local.entities.NetworkStatus
import com.homesphere.tv.data.local.entities.ThemeSettings

@Database(
    entities = [
        FamilyProfile::class,
        ThemeSettings::class,
        NetworkStatus::class
    ],
    version = 1,
    exportSchema = true
)
abstract class HomeSphereDatabase : RoomDatabase() {

    abstract fun familyProfileDao(): FamilyProfileDao
    abstract fun themeSettingsDao(): ThemeSettingsDao
    abstract fun networkStatusDao(): NetworkStatusDao
    
    companion object {
        @Volatile
        private var INSTANCE: HomeSphereDatabase? = null
        
        fun getDatabase(context: Context): HomeSphereDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HomeSphereDatabase::class.java,
                    "homesphere_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
