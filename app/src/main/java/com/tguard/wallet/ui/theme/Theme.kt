package com.tguard.wallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val DarkGuardColors = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF06281E),
    secondary = Color(0xFFD4AF37),
    onSecondary = Color(0xFF1F1803),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF131A26),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun TGuardTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = DarkGuardColors,
            content = content
        )
    }
}
