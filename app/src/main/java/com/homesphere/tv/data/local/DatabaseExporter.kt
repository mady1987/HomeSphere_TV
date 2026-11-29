package com.homesphere.tv.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import com.homesphere.tv.data.dao.FamilyProfileDao
import com.homesphere.tv.data.dao.NetworkStatusDao
import com.homesphere.tv.data.dao.ThemeSettingsDao

class DatabaseExporter {
    
    companion object {
        fun exportSchema(context: Context): String {
            val database = Room.databaseBuilder(
                context.applicationContext,
                HomeSphereDatabase::class.java,
                "homesphere_database"
            ).build()
            
            return """
                -- HomeSphere TV Database Schema
                
                -- Family Profiles Table
                CREATE TABLE family_profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    type TEXT NOT NULL,
                    age INTEGER,
                    avatar_id INTEGER NOT NULL,
                    is_active INTEGER DEFAULT 0,
                    pin_code TEXT
                );
                
                -- Theme Settings Table
                CREATE TABLE theme_settings (
                    id INTEGER PRIMARY KEY,
                    theme_mode TEXT DEFAULT 'DARK',
                    sound_enabled INTEGER DEFAULT 1,
                    notification_enabled INTEGER DEFAULT 1,
                    last_updated INTEGER
                );
                
                -- Network Status Table
                CREATE TABLE network_status (
                    id INTEGER PRIMARY KEY,
                    is_connected INTEGER DEFAULT 0,
                    wifi_ssid TEXT,
                    ip_address TEXT,
                    last_updated INTEGER
                );
            """.trimIndent()
        }
    }
}
