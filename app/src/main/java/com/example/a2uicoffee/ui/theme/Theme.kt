package com.example.a2uicoffee.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CoffeeLightColors = lightColorScheme(
    primary = Color(0xFF6F4E37),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E2D4),
    onPrimaryContainer = Color(0xFF2B180A),
    secondary = Color(0xFF4A635D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE8E0),
    onSecondaryContainer = Color(0xFF0A201B),
    background = Color(0xFFFCF8F5),
    onBackground = Color(0xFF1F1A17),
    surface = Color(0xFFFCF8F5),
    onSurface = Color(0xFF1F1A17),
    surfaceVariant = Color(0xFFF1E6DD),
    onSurfaceVariant = Color(0xFF51443B),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

@Composable
fun CoffeeA2uiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CoffeeLightColors,
        content = content,
    )
}
