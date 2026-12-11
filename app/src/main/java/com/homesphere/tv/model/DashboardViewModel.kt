package com.homesphere.tv.viewmodel

import androidx.lifecycle.ViewModel
import com.homesphere.tv.data.local.entities.FamilyProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardState(
    val profiles: List<FamilyProfile> = emptyList(),
    val activeProfile: FamilyProfile? = null,
    val currentTime: Long = System.currentTimeMillis(),
    val weatherStatus: String = "Offline - Weather data unavailable",
    val dailyChallenge: DailyChallenge? = null,
    val points: Int = 0,
    val achievements: List<Achievement> = emptyList()
)

data class DailyChallenge(
    val title: String,
    val description: String,
    val iconResId: Int,
    val completed: Boolean = false
)

data class Achievement(
    val type: String,
    val description: String,
    val iconResource: Int,
    val dateEarned: Long
)

class DashboardViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(DashboardState())
    val state = mutableState.asStateFlow()
    
    // Method to update points in the state
    fun updatePoints(points: Int) {
        mutableState.value = mutableState.value.copy(points = points)
    }
    
    // Method to update achievements in the state
    fun updateAchievements(achievements: List<Achievement>) {
        mutableState.value = mutableState.value.copy(achievements = achievements)
    }
}
