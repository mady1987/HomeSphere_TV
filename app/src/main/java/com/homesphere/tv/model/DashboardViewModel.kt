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
    val dailyChallenge: DailyChallenge? = null
)

data class DailyChallenge(
    val title: String,
    val description: String,
    val iconResId: Int,
    val completed: Boolean = false
)

class DashboardViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(DashboardState())
    val state = mutableState.asStateFlow()
}
