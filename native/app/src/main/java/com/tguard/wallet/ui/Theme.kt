package com.tguard.wallet.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object C {
    val bg = Color(0xFF070B14)
    val card = Color(0xFF0F172A)
    val cardHi = Color(0xFF16213A)
    val line = Color(0x1AFFFFFF)
    val emerald = Color(0xFF10B981)
    val emeraldDeep = Color(0xFF047857)
    val emeraldSoft = Color(0xFF6EE7B7)
    val gold = Color(0xFFFBBF24)
    val text = Color(0xFFF1F5F9)
    val muted = Color(0xFF94A3B8)
    val danger = Color(0xFFF87171)
}

@Composable
fun TGTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.emerald, onPrimary = Color.White, secondary = C.gold,
            background = C.bg, surface = C.card, onSurface = C.text, onBackground = C.text, error = C.danger
        ),
        content = content
    )
}
