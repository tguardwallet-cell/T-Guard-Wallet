package com.tguard.wallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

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
