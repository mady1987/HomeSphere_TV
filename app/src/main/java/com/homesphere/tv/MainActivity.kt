package com.homesphere.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.homesphere.tv.data.repository.*
import com.homesphere.tv.ui.SplashScreen
import com.homesphere.tv.ui.theme.AppTheme
import com.homesphere.tv.data.local.HomeSphereDatabase

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up window for TV - remove system UI, set landscape orientation
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        val database = HomeSphereDatabase.getDatabase(this)
        val settingsRepository = SettingsRepository(
            settingsDao = database.themeSettingsDao(),
            networkStatusDao = database.networkStatusDao(),
            context = this
        )
        
        // Initialize new repositories for gamification features
        val learningProgressRepository = LearningProgressRepository(database.learningProgressDao())
        val achievementRepository = AchievementRepository(database.achievementDao())
        val pointsRepository = PointsRepository(database.pointsDao())
        val dailyChallengeRepository = DailyChallengeRepository(database.dailyChallengeDao())

        setContent {
            AppTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SplashScreen(settingsRepository)
                }
            }
        }
    }
}
