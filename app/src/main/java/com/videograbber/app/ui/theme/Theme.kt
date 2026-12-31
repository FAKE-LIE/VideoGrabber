package com.videograbber.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Emerald = Color(0xFF10B981)
val CyanAccent = Color(0xFF06B6D4)
val AmberWarn = Color(0xFFF59E0B)
val CoralError = Color(0xFFEF4444)

private val AppDarkColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF042F22),
    primaryContainer = Color(0xFF0E3028),
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = CyanAccent,
    onSecondary = Color(0xFF062C33),
    secondaryContainer = Color(0xFF0E2A36),
    onSecondaryContainer = Color(0xFF67E8F9),
    error = CoralError,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

@Composable
fun VideoGrabberTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkColors,
        content = content
    )
}
