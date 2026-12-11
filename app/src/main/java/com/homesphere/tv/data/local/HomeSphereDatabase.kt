package com.homesphere.tv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.homesphere.tv.data.dao.*
import com.homesphere.tv.data.local.entities.*

@Database(
    entities = [
        FamilyProfile::class,
        ThemeSettings::class,
        NetworkStatus::class,
        LearningProgress::class,
        Achievement::class,
        Points::class,
        DailyChallenge::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HomeSphereDatabase : RoomDatabase() {

    abstract fun familyProfileDao(): FamilyProfileDao
    abstract fun themeSettingsDao(): ThemeSettingsDao
    abstract fun networkStatusDao(): NetworkStatusDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun achievementDao(): AchievementDao
    abstract fun pointsDao(): PointsDao
    abstract fun dailyChallengeDao(): DailyChallengeDao
    
    companion object {
        @Volatile
        private var INSTANCE: HomeSphereDatabase? = null
        
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS learning_progress (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "profileId INTEGER NOT NULL, " +
                        "activityType TEXT NOT NULL, " +
                        "date INTEGER NOT NULL, " +
                        "score INTEGER NOT NULL, " +
                        "completed INTEGER NOT NULL DEFAULT 0)")
                        
                database.execSQL("CREATE TABLE IF NOT EXISTS achievements (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "profileId INTEGER NOT NULL, " +
                        "achievementType TEXT NOT NULL, " +
                        "dateEarned INTEGER NOT NULL, " +
                        "description TEXT NOT NULL, " +
                        "iconResource INTEGER NOT NULL)")
                        
                database.execSQL("CREATE TABLE IF NOT EXISTS points (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "profileId INTEGER NOT NULL, " +
                        "amount INTEGER NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "date INTEGER NOT NULL)")
                        
                database.execSQL("CREATE TABLE IF NOT EXISTS daily_challenges (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "profileId INTEGER NOT NULL, " +
                        "challengeType TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "description TEXT NOT NULL, " +
                        "date INTEGER NOT NULL, " +
                        "completed INTEGER NOT NULL DEFAULT 0, " +
                        "pointsAwarded INTEGER NOT NULL)")
            }
        }
        
        fun getDatabase(context: Context): HomeSphereDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HomeSphereDatabase::class.java,
                    "homesphere_database"
                )
                .addMigrations(MIGRATION_1_2)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
