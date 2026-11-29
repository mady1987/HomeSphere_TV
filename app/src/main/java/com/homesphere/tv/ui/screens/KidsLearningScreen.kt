package com.homesphere.tv.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun KidsLearningScreen() {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A2332)
        )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "📚 Kids Learning",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            item {
                LearningCard("ABC Learning", "🔤 A B C D E F G")
            }

            item {
                LearningCard("Numbers", "1 2 3 4 5 6 7 8 9 0")
            }

            item {
                LearningCard("Colors", "🔴 Red 🔵 Blue 🟢 Green 🟡 Yellow")
            }

            item {
                LearningCard("Shapes", "🔷 Circle 🔶 Square 🔺 Triangle ⬤ Star")
            }

            item {
                LearningCard("Alphabet Songs", "A-B-C-D-E-F-G... 🎵")
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
                ) {
                    Text(
                        text = "Educational content for children ages 3-10",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray
                    )
                }
            }
        }
    }
}

@Composable
private fun LearningCard(title: String, content: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A3852))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.LightGray
            )
        }
    }
}
