package com.example.aethervpn.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AetherDark = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF03201C),
    secondary = Color(0xFFA78BFA),
    tertiary = Color(0xFFFB7185),
    background = Color(0xFF060918),
    onBackground = Color.White,
    surface = Color(0xFF0E1530),
    onSurface = Color.White,
)

@Composable
fun AetherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AetherDark, content = content)
}
