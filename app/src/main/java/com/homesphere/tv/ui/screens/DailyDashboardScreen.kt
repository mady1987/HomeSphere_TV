package com.homesphere.tv.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DailyDashboardScreen() {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A2332)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Weather Section
            WeatherCard(
                temperature = "24°C",
                condition = "Sunny ☀️",
                humidity = "45%",
                wind = "8 km/h"
            )

            // Daily Challenges Card
            DailyChallengesCard()

            // Today's Schedule
            DailyScheduleCard(
                events = listOf("Morning meditation", "Kids' school pickup", "Evening family time")
            )

            // Quick Links
            QuickLinksCard()
        }
    }
}

@Composable
private fun WeatherCard(
    temperature: String,
    condition: String,
    humidity: String,
    wind: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = condition,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.width(24.dp))

            Column {
                Text(
                    text = temperature,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4DB6AC)
                )
                Text(
                    text = "${humidity} • ${wind}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray
                )
            }
        }
    }
}

@Composable
private fun DailyChallengesCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "🎯 Daily Challenges",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            ChallengeItem("Read 10 pages", status = true)
            ChallengeItem("Drink 8 glasses of water", status = false)
            ChallengeItem("Exercise for 20 mins", status = false)
            ChallengeItem("Meditate for 10 mins", status = false)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Tap a challenge to mark complete!",
                style = MaterialTheme.typography.bodySmall,
                color = Color.LightGray
            )
        }
    }
}

@Composable
private fun ChallengeItem(text: String, status: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (status) CardDefaults.cardColors(containerColor = Color(0xFF1B5E20)) else CardDefaults.cardColors(containerColor = Color(0xFF3A4F6E))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (status) Color.White else Color.LightGray,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (status) Color.White else Color.LightGray
            )
        }
    }
}

@Composable
private fun DailyScheduleCard(events: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📅 Today's Schedule",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            events.forEachIndexed { index, event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = event,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLinksCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔗 Quick Links",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            QuickLink("Settings", icon = "⚙️")
            QuickLink("Notifications", icon = "🔔")
            QuickLink("Profile", icon = "👤")
            QuickLink("Help", icon = "❓")
        }
    }
}

@Composable
private fun QuickLink(text: String, icon: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = icon, fontSize = 28.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.LightGray
        )
    }
}
