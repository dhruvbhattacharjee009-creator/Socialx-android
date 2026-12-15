package com.socialx.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Familiar social-app surfaces: distinct page, card, field and navigation layers.
private val SocialDark = darkColorScheme(
    primary = Color(0xFFC6B8FF),
    onPrimary = Color(0xFF25145C),
    primaryContainer = Color(0xFF392A70),
    onPrimaryContainer = Color(0xFFE8DFFF),
    secondary = Color(0xFFBFC3D8),
    onSecondary = Color(0xFF252838),
    secondaryContainer = Color(0xFF34384B),
    onSecondaryContainer = Color(0xFFE0E2F6),
    background = Color(0xFF101114),
    onBackground = Color(0xFFE7E7EC),
    surface = Color(0xFF191A1F),
    onSurface = Color(0xFFE7E7EC),
    surfaceVariant = Color(0xFF25262D),
    onSurfaceVariant = Color(0xFFB9BAC5),
    surfaceTint = Color(0xFFC6B8FF),
    outline = Color(0xFF777985),
    outlineVariant = Color(0xFF3B3C45),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val SocialLight = lightColorScheme(
    primary = Color(0xFF5942A6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E1FF),
    onPrimaryContainer = Color(0xFF21104F),
    secondary = Color(0xFF5D6070),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E2ED),
    onSecondaryContainer = Color(0xFF1A1B28),
    background = Color(0xFFF6F6F9),
    onBackground = Color(0xFF191A20),
    surface = Color.White,
    onSurface = Color(0xFF191A20),
    surfaceVariant = Color(0xFFF0EFF5),
    onSurfaceVariant = Color(0xFF626371),
    surfaceTint = Color(0xFF5942A6),
    outline = Color(0xFF858591),
    outlineVariant = Color(0xFFE0DFE7),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun SocialXTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) SocialDark else SocialLight,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
