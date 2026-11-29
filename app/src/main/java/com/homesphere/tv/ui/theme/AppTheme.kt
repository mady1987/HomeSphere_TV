package com.homesphere.tv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Define color schemes for TV - Dark navy background with teal/blue accents
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4DB6AC),      // Teal accent
    onPrimary = Color.White,
    secondary = Color(0xFF4A90E2),    // Blue accent
    onSecondary = Color.White,
    tertiary = Color(0xFF80CBC4),     // Light teal
    background = Color(0xFF1A2332),   // Dark navy
    onBackground = Color.White,
    surface = Color(0xFF2A3852),      // Surface light
    onSurface = Color.White,
    error = Color(0xFFF44336),
    onError = Color.White,
    outline = Color(0xFF7D8895)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A2332),
    onPrimary = Color(0xFF1A2332),
    secondary = Color(0xFF4A90E2),
    onSecondary = Color(0xFF2C3E50),
    background = Color.White,
    onBackground = Color(0xFF1A2332),
    surface = Color(0xFF3A4F6E),
    onSurface = Color(0xFF1A2332),
    error = Color(0xFFF44336),
    onError = Color(0xFF1A2332),
    outline = Color(0xFFB0B8C8)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
