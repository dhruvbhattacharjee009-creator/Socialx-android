package com.socialx.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PureBlack = darkColorScheme(
 primary=Color.White,onPrimary=Color.Black,primaryContainer=Color(0xFF292929),onPrimaryContainer=Color.White,
 secondary=Color(0xFFBDBDBD),onSecondary=Color.Black,background=Color.Black,surface=Color(0xFF090909),
 surfaceVariant=Color(0xFF1B1B1B),onSurface=Color.White,onSurfaceVariant=Color(0xFFB8B8B8),
 outline=Color(0xFF555555),outlineVariant=Color(0xFF303030),error=Color(0xFFFF6B6B)
)
private val PureWhite = lightColorScheme(
 primary=Color(0xFF111111),onPrimary=Color.White,primaryContainer=Color(0xFFE8E8E8),onPrimaryContainer=Color(0xFF111111),
 secondary=Color(0xFF555555),onSecondary=Color.White,background=Color.White,surface=Color.White,
 surfaceVariant=Color(0xFFF2F2F2),onSurface=Color(0xFF111111),onSurfaceVariant=Color(0xFF666666),
 outline=Color(0xFFBDBDBD),outlineVariant=Color(0xFFE4E4E4),error=Color(0xFFB3261E)
)
@Composable fun SocialXTheme(darkTheme:Boolean=true,content: @Composable () -> Unit){
 MaterialTheme(colorScheme=if(darkTheme)PureBlack else PureWhite,typography=androidx.compose.material3.Typography(),content=content)
}
