package com.socialx.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Paper = lightColorScheme(
    primary = Color(0xFF52765F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9DE),
    onPrimaryContainer = Color(0xFF183B27),
    secondary = Color(0xFF8B765C),
    background = Color(0xFFF6F4EE),
    surface = Color(0xFFFFFEFA),
    surfaceVariant = Color(0xFFECEAE2),
    onSurface = Color(0xFF242722),
    onSurfaceVariant = Color(0xFF6B7069)
)

private val Midnight = darkColorScheme(
    primary = Color(0xFF9AC7A7),
    onPrimary = Color(0xFF183B27),
    primaryContainer = Color(0xFF315B40),
    onPrimaryContainer = Color(0xFFD7F0DC),
    background = Color(0xFF101411),
    surface = Color(0xFF191F1A),
    surfaceVariant = Color(0xFF252D26),
    onSurface = Color(0xFFE9EEE8),
    onSurfaceVariant = Color(0xFFB5C0B6)
)

@Composable
fun SocialXTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) Midnight else Paper,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
