package com.tguard.wallet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.card)
            .border(1.dp, C.line, RoundedCornerShape(24.dp)).padding(18.dp),
        content = content
    )
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.fillMaxWidth().height(56.dp).clip(shape)
            .background(if (enabled) Brush.verticalGradient(listOf(C.emerald, C.emeraldDeep)) else Brush.verticalGradient(listOf(C.cardHi, C.cardHi)))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (enabled) Color.White else C.muted, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, color: Color = C.emeraldSoft, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.fillMaxWidth().height(52.dp).clip(shape).background(C.cardHi)
            .border(1.dp, color.copy(alpha = 0.35f), shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

@Composable
fun Title(text: String, sub: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Text(text, color = C.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        if (sub != null) Text(sub, color = C.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun Warning(text: String, color: Color = C.gold) {
    Text(
        text, color = color, fontSize = 13.sp, lineHeight = 20.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(16.dp)).padding(14.dp)
    )
}

/** 6-digit PIN pad. Digits are always laid out left-to-right like a phone keypad. */
@Composable
fun PinPad(
    title: String,
    message: String?,
    busy: Boolean,
    resetKey: Int,
    onBio: (() -> Unit)? = null,
    onComplete: (String) -> Unit
) {
    var pin by remember(resetKey) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(40.dp))
        Text(title, color = C.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(6) { i ->
                Box(Modifier.size(16.dp).clip(CircleShape).background(if (i < pin.length) C.emerald else C.cardHi).border(1.dp, C.line, CircleShape))
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
            when {
                busy -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = C.emerald, strokeWidth = 2.dp)
                    Text("  " + t("working"), color = C.muted, fontSize = 13.sp)
                }
                message != null -> Text(message, color = C.danger, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(1f))
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("bio", "0", "del"))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        r.forEach { k ->
                            Box(
                                Modifier.size(76.dp).clip(CircleShape)
                                    .background(if (k == "bio" && onBio == null) Color.Transparent else C.card)
                                    .clickable(enabled = !busy && !(k == "bio" && onBio == null)) {
                                        when (k) {
                                            "del" -> pin = pin.dropLast(1)
                                            "bio" -> onBio?.invoke()
                                            else -> if (pin.length < 6) {
                                                pin += k
                                                if (pin.length == 6) { val p = pin; pin = ""; onComplete(p) }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when (k) {
                                    "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = C.muted)
                                    "bio" -> if (onBio != null) Icon(Icons.Filled.Fingerprint, t("bio_btn"), tint = C.emeraldSoft, modifier = Modifier.size(34.dp))
                                    else -> Text(k, color = C.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** On-brand picker: dark sheet, emerald highlight + check on the current choice. */
data class Choice<T>(val value: T, val title: String, val badge: String? = null, val hint: String? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceSheet(title: String, choices: List<Choice<T>>, selected: T, icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
                    onPick: (T) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = C.card,
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(42.dp, 4.dp).clip(CircleShape).background(C.gold.copy(alpha = 0.45f))) }) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(C.emerald.copy(alpha = 0.25f), C.gold.copy(alpha = 0.18f)))),
                        contentAlignment = Alignment.Center) { Icon(icon, null, tint = C.gold, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(10.dp))
                }
                Text(title, color = C.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(14.dp))
            choices.forEach { c ->
                val sel = c.value == selected
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (sel) C.emerald.copy(alpha = 0.14f) else C.cardHi)
                    .border(1.dp, if (sel) C.emerald.copy(alpha = 0.55f) else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onPick(c.value); onClose() }.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (c.badge != null) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(if (sel) C.emerald else C.bg), contentAlignment = Alignment.Center) {
                            Text(c.badge, color = if (sel) Color.White else C.gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(c.title, color = if (sel) C.emeraldSoft else C.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        if (c.hint != null) Text(c.hint, color = C.muted, fontSize = 12.sp)
                    }
                    Box(Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (sel) C.emerald else C.muted.copy(alpha = 0.4f), CircleShape)
                        .background(if (sel) C.emerald else Color.Transparent), contentAlignment = Alignment.Center) {
                        if (sel) Icon(androidx.compose.material.icons.Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

/** Gold/emerald outlined chip used for header pickers. */
@Composable
fun BrandChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(C.emerald.copy(alpha = 0.16f), C.gold.copy(alpha = 0.12f))))
        .border(1.dp, Brush.horizontalGradient(listOf(C.emerald.copy(alpha = 0.7f), C.gold.copy(alpha = 0.7f))), RoundedCornerShape(50))
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = C.gold, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)) }
        Text(text, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        Icon(androidx.compose.material.icons.Icons.Filled.KeyboardArrowDown, null, tint = C.gold, modifier = Modifier.size(16.dp))
    }
}

/** Bottom sheets live in their own window: keep its navigation bar dark (no white contrast scrim on 3-button navigation). */
@Composable
fun SheetWindowFix() {
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect {
        var w: android.view.Window? = (view as? androidx.compose.ui.window.DialogWindowProvider)?.window
        var p = view.parent
        while (w == null && p != null) { w = (p as? androidx.compose.ui.window.DialogWindowProvider)?.window; p = p.parent }
        w?.let { w ->
            if (android.os.Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
            @Suppress("DEPRECATION") w.navigationBarColor = android.graphics.Color.parseColor("#0F172A")
            androidx.core.view.WindowCompat.getInsetsController(w, view).isAppearanceLightNavigationBars = false
        }
    }
}
