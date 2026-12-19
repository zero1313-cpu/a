package com.shadow.os.designsystem

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7C8CFF),
    onPrimary = Color(0xFF0B1020),
    primaryContainer = Color(0xFF2A3366),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFF9B7BFF),
    onSecondary = Color(0xFF1A102B),
    background = Color(0xFF0B0F1A),
    onBackground = Color(0xFFE6EAF7),
    surface = Color(0xFF121826),
    onSurface = Color(0xFFE6EAF7),
    surfaceVariant = Color(0xFF1A2233),
    onSurfaceVariant = Color(0xFFB8C2DA),
    outline = Color(0xFF3A4661),
    error = Color(0xFFFF6B6B),
)

@Composable
fun ShadowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography(),
        content = content
    )
}
