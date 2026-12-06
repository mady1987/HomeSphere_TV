@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.homesphere.tv.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.homesphere.tv.data.repository.SettingsRepository
import com.homesphere.tv.ui.screens.AIAssistantScreen
import com.homesphere.tv.ui.screens.AquariumScreen
import com.homesphere.tv.ui.screens.DailyDashboardScreen
import com.homesphere.tv.ui.screens.FamilyGamesScreen
import com.homesphere.tv.ui.screens.KidsLearningScreen
import com.homesphere.tv.ui.screens.SetupAssistantScreen
import java.time.Instant
import java.time.ZoneId

private data class ProfileInfo(val name: String, val avatarEmoji: String)

private data class DashboardDestination(val title: String, val route: String)

private val dashboardDestinations = listOf(
    DashboardDestination("Daily Dashboard", "dailyDashboard"),
    DashboardDestination("Setup Assistant", "setupAssistant"),
    DashboardDestination("Aquarium", "aquarium"),
    DashboardDestination("Kids Learning", "kidsLearning"),
    DashboardDestination("AI Assistant", "aiAssistant"),
    DashboardDestination("Family Games", "familyGames")
)

@Composable
fun SplashScreen(settingsRepository: SettingsRepository) {
    val navController = rememberNavController()
    val profiles = listOf(
        ProfileInfo("Parent 1", "👨‍💼"),
        ProfileInfo("Parent 2", "👩‍💼"),
        ProfileInfo("Child 1 (Age 5)", "🧒"),
        ProfileInfo("Child 2 (Age 10)", "👦")
    )

    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = Modifier.fillMaxSize()
    ) {
        composable("home") {
            var selectedProfileIndex by remember { mutableStateOf(0) }
            DashboardScreen(
                profiles = profiles,
                selectedProfileIndex = selectedProfileIndex,
                onProfileSelected = { selectedProfileIndex = it },
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("dailyDashboard") { DailyDashboardScreen() }
        composable("setupAssistant") { SetupAssistantScreen() }
        composable("aquarium") { AquariumScreen(settingsRepository = settingsRepository) }
        composable("kidsLearning") { KidsLearningScreen() }
        composable("aiAssistant") { AIAssistantScreen() }
        composable("familyGames") { FamilyGamesScreen() }
    }
}

@Composable
private fun DashboardScreen(
    profiles: List<ProfileInfo>,
    selectedProfileIndex: Int,
    onProfileSelected: (Int) -> Unit,
    onNavigate: (String) -> Unit
) {
    val now = remember { Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault()) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF1A2332)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Welcome to HomeSphere TV",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${now.dayOfMonth}/${now.monthValue}/${now.year}  •  ${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF80CBC4)
            )
            Spacer(Modifier.height(16.dp))

            ProfileSelectionSection(profiles, selectedProfileIndex, onProfileSelected)
            Spacer(Modifier.height(16.dp))
            DashboardCards(onNavigate = onNavigate, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileSelectionSection(
    profiles: List<ProfileInfo>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        profiles.forEachIndexed { index, profile ->
            var isFocused by remember { mutableStateOf(false) }
            val selected = selectedIndex == index
            Card(
                onClick = { onSelected(index) },
                modifier = Modifier
                    .weight(1f)
                    .height(76.dp)
                    .onFocusChanged { isFocused = it.isFocused },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected || isFocused) Color(0xFF4DB6AC) else Color(0xFF2A3852)
                ),
                border = if (isFocused) BorderStroke(3.dp, Color.White) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(profile.avatarEmoji, fontSize = 28.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = profile.name,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DashboardCards(onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val firstCardFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        firstCardFocusRequester.requestFocus()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(dashboardDestinations) { destination ->
            var isFocused by remember { mutableStateOf(false) }
            val focusModifier = if (destination == dashboardDestinations.first()) {
                Modifier.focusRequester(firstCardFocusRequester)
            } else Modifier
            Card(
                onClick = { onNavigate(destination.route) },
                modifier = focusModifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .onFocusChanged { isFocused = it.isFocused },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isFocused) Color(0xFF4DB6AC) else Color(0xFF3A4F6E)
                ),
                border = if (isFocused) BorderStroke(3.dp, Color.White) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 12.dp else 4.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Press OK to open", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
