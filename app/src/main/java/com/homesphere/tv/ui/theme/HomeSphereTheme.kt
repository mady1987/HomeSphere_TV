package com.homesphere.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// Primary Colors
val DarkNavy = Color(0xFF1A2332)
val LightNavy = Color(0xFF2C3E50)
val TealAccent = Color(0xFF4DB6AC)
val LightTeal = Color(0xFF80CBC4)
val BlueAccent = Color(0xFF4A90E2)
val LightBlue = Color(0xFF7EB8F2)

// Secondary Colors
val BackgroundDark = Color(0xFF1A2332)
val SurfaceLight = Color(0xFF2A3852)
val CardDark = Color(0xFF3A4F6E)
val CardHover = Color(0xFF496485)

// Text Colors
val White = Color(0xFFFFFFFF)
val LightGray = Color(0xFFB0B8C8)
val DarkGray = Color(0xFF7D8895)

// Status Colors
val Success = Color(0xFF4CAF50)
val Warning = Color(0xFFFFC107)
val Error = Color(0xFFF44336)

// Typography
private val TypographyCustom = Typography(
    headlineLarge = Typography().headlineLarge.copy(
        color = White,
        fontWeight = FontWeight.Bold
    ),
    headlineMedium = Typography().headlineMedium.copy(
        color = White,
        fontWeight = FontWeight.Normal
    ),
    titleLarge = Typography().titleLarge.copy(color = White),
    titleMedium = Typography().titleMedium.copy(color = LightGray),
    bodyLarge = Typography().bodyLarge.copy(color = LightGray),
    bodyMedium = Typography().bodyMedium.copy(color = LightGray),
    labelMedium = Typography().labelMedium.copy(color = DarkGray)
)

@Composable
fun HomeSphereTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkColorScheme(
        primary = TealAccent,
        secondary = BlueAccent,
        background = DarkNavy,
        surface = SurfaceLight
    ) else lightColorScheme()
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TypographyCustom,
        content = content
    )
}
