package com.tguard.wallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

// لوحة الألوان الفخمة: أسود عميق + ذهبي ملكي + عنابي داكن
val ObsidianVoid = Color(0xFF09080A)
val ObsidianSurface = Color(0xFF141116)
val ObsidianCardElevated = Color(0xFF1E1820)
val ObsidianBorder = Color(0xFF3A2B2E)

val RoyalGold = Color(0xFFE5B84B)
val RoyalGoldBright = Color(0xFFF5D076)
val RoyalGoldMuted = Color(0xFF9E7B2C)

val DeepCrimson = Color(0xFF5C1622)
val DeepCrimsonRich = Color(0xFF7D1D2E)
val CrimsonSoft = Color(0xFFD96B7E)

val TextPrimaryIvory = Color(0xFFF8F4EC)
val TextSecondaryChampagne = Color(0xFFCBBFA9)
val TextMutedAsh = Color(0xFF8E8273)

val EmeraldConfirm = Color(0xFF2EC486)
val AmberPending = Color(0xFFE5B84B)
val DangerRuby = Color(0xFFE0485C)

private val LuxuryDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianVoid,
    primaryContainer = RoyalGoldMuted,
    onPrimaryContainer = TextPrimaryIvory,

    secondary = CrimsonSoft,
    onSecondary = ObsidianVoid,
    secondaryContainer = DeepCrimsonRich,
    onSecondaryContainer = TextPrimaryIvory,

    tertiary = RoyalGoldBright,
    onTertiary = ObsidianVoid,

    background = ObsidianVoid,
    onBackground = TextPrimaryIvory,

    surface = ObsidianSurface,
    onSurface = TextPrimaryIvory,
    surfaceVariant = ObsidianCardElevated,
    onSurfaceVariant = TextSecondaryChampagne,

    outline = ObsidianBorder,
    outlineVariant = DeepCrimson,

    error = DangerRuby,
    onError = TextPrimaryIvory
)

@Composable
fun TGuardTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = LuxuryDarkColorScheme,
            content = content
        )
    }
}
