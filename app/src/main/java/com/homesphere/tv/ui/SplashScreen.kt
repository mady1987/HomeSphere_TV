package com.homesphere.tv.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.homesphere.tv.ui.screens.AIAssistantScreen
import com.homesphere.tv.ui.screens.AquariumScreen
import com.homesphere.tv.ui.screens.DailyDashboardScreen
import com.homesphere.tv.ui.screens.FamilyGamesScreen
import com.homesphere.tv.ui.screens.KidsLearningScreen
import com.homesphere.tv.ui.screens.SetupAssistantScreen

@Composable
fun SplashScreen(navController: NavController? = null) {
    var selectedProfileIndex by remember { mutableStateOf(0) }

    // Sample profiles - in real app, load from database
    val profiles = listOf(
        ProfileInfo("Parent 1", "👨‍💼"),
        ProfileInfo("Parent 2", "👩‍💼"),
        ProfileInfo("Child 1 (Age 5)", "🧒"),
        ProfileInfo("Child 2 (Age 10)", "👦")
    )

    // Dashboard content with navigation
    DashboardContent(
        currentTime = System.currentTimeMillis(),
        selectedProfileIndex = selectedProfileIndex,
        profiles = profiles,
        onProfileSelected = { index ->
            selectedProfileIndex = index
        },
        navController = navController
    )
}

@Composable
fun DashboardContent(
    currentTime: Long,
    selectedProfileIndex: Int,
    profiles: List<ProfileInfo>,
    onProfileSelected: (Int) -> Unit,
    navController: NavController? = null
) {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF1A2332), // Dark navy background
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Section
                HeaderSection(currentTime)

                Spacer(modifier = Modifier.height(24.dp))

                // Welcome Message & Profile Selection
                ProfileSelectionSection(profiles, selectedProfileIndex, onProfileSelected)

                Spacer(modifier = Modifier.height(16.dp))

                // Navigation Cards Grid with navigation support
                if (navController != null) {
                    NavigationCardsGrid(navController)
                } else {
                    NavigationCardsGrid()
                }

                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeaderSection(currentTime: Long) {
    val formattedTime = java.time.Instant.ofEpochMilli(currentTime)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDateTime()

    Text(
        text = "Welcome to HomeSphere TV",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "${formattedTime.dayOfMonth}/${formattedTime.monthValue} ${formattedTime.year}",
        style = MaterialTheme.typography.titleMedium,
        color = Color.LightGray,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "Current Time: ${formattedTime.hour.toString().padStart(2, '0')}:${formattedTime.minute.toString().padStart(2, '0')}",
        style = MaterialTheme.typography.titleSmall,
        color = Color(0xFF4DB6AC), // Teal accent
        modifier = Modifier.padding(bottom = 16.dp)
    )
}

@Composable
private fun ProfileSelectionSection(
    profiles: List<ProfileInfo>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2A3852)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar/Profile Icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF4DB6AC)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = profiles[selectedIndex].avatarEmoji, color = Color.White, fontSize = 50.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Profile Info
            Column {
                Text(
                    text = "Select Family Member",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = profiles[selectedIndex].name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.LightGray
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NavigationCardsGrid(navController: NavController? = null) {
    LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(listOf("Daily Dashboard", "Setup Assistant", "Aquarium", "Kids Learning", "AI Assistant", "Family Games")) { title ->
                NavigationCard(title)
            }
        }
}

@Composable
private fun NavigationCard(title: String, onClick: (() -> Unit)? = null) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF3A4F6E)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 2
            )

            if (onClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap to open",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }
        }
    }
}

data class ProfileInfo(val name: String, val avatarEmoji: String)
