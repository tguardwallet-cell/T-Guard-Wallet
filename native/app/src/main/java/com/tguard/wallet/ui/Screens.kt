package com.tguard.wallet.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.tguard.wallet.BuildConfig
import com.tguard.wallet.core.BioLock
import kotlinx.coroutines.launch

@Composable
fun Screen(scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val m = Modifier.fillMaxSize().background(C.bg).systemBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 16.dp)
    Column(if (scroll) m.verticalScroll(rememberScrollState()) else m, content = content)
}

@Composable
fun LangSwitch() {
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(14.dp))) {
        listOf("ar" to "العربية", "en" to "English").forEach { (k, label) ->
            Text(label, color = if (I18n.lang == k) C.bg else C.muted, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (I18n.lang == k) C.emerald else C.card)
                    .clickable { I18n.set(k) }.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

@Composable
fun Logo(size: Int = 84) {
    // the real launcher artwork: background + shield layers
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size / 4.2).dp)), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.tguard.wallet.R.mipmap.ic_launcher_background), null,
            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.tguard.wallet.R.mipmap.ic_launcher_foreground), null,
            modifier = Modifier.fillMaxSize().scale(1.45f), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
    }
}

// ---------------------------------------------------------------- Welcome
@Composable
fun WelcomeScreen(m: AppModel) = Screen {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { LangSwitch() }
    Spacer(Modifier.height(60.dp))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Logo()
        Spacer(Modifier.height(20.dp))
        Text("T-Guard Wallet", color = C.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(10.dp))
        Text(t("tagline"), color = C.muted, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
    }
    Spacer(Modifier.height(48.dp))
    PrimaryButton(t("create")) { m.startCreate() }
    Spacer(Modifier.height(12.dp))
    SecondaryButton(t("import")) { m.message = null; m.route = Route.Import }
    m.message?.let { Spacer(Modifier.height(12.dp)); Warning(it, C.danger) }
    if (BuildConfig.ALLOW_SCREENSHOTS) { Spacer(Modifier.height(24.dp)); Text(t("screens_note"), color = C.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
}

// ---------------------------------------------------------------- Recovery words
@Composable
fun ShowWordsScreen(m: AppModel) = Screen {
    BackHandler { m.newWords = emptyList(); m.route = Route.Welcome }
    Title(t("words_title"))
    Warning(t("words_warn"))
    Spacer(Modifier.height(16.dp))
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            m.newWords.chunked(2).forEachIndexed { r, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { c, w ->
                        val n = r * 2 + c + 1
                        Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("$n", color = C.muted, fontSize = 12.sp, modifier = Modifier.width(24.dp))
                            Text(w, color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    PrimaryButton(t("words_done")) { m.route = Route.VerifyWords }
}

@Composable
fun VerifyWordsScreen(m: AppModel) = Screen {
    BackHandler { m.route = Route.ShowWords }
    val words = m.newWords
    val quiz = remember(words) {
        words.indices.shuffled().take(3).sorted().map { idx ->
            val wrong = words.filterIndexed { i, w -> i != idx && w != words[idx] }.distinct().shuffled().take(3)
            idx to (wrong + words[idx]).shuffled()
        }
    }
    val picks = remember(words) { mutableStateMapOf<Int, String>() }
    var failed by remember { mutableStateOf(false) }
    Title(t("verify_title"), t("verify_sub"))
    quiz.forEach { (idx, options) ->
        Text(t("word_n").replace("{n}", "${idx + 1}"), color = C.text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { o ->
                    val sel = picks[idx] == o
                    Text(o, color = if (sel) C.bg else C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (sel) C.emerald else C.card)
                            .border(1.dp, C.line, RoundedCornerShape(12.dp)).clickable { picks[idx] = o; failed = false }.padding(vertical = 12.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    if (failed) { Warning(t("verify_wrong"), C.danger); Spacer(Modifier.height(12.dp)) }
    PrimaryButton(t("continue"), enabled = picks.size == quiz.size) {
        if (quiz.all { (idx, _) -> picks[idx] == words[idx] }) m.wordsVerified() else { failed = true; picks.clear() }
    }
    Spacer(Modifier.height(10.dp))
    SecondaryButton(t("back_to_words")) { m.route = Route.ShowWords }
}

// ---------------------------------------------------------------- Import
@Composable
fun ImportScreen(m: AppModel) = Screen {
    BackHandler { m.route = Route.Welcome }
    var secret by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    Title(t("import_title"), t("import_hint"))
    OutlinedTextField(secret, { secret = it; bad = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp),
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 15.sp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(name, { name = it.take(30) }, label = { Text(t("wallet_name")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
    if (bad) { Spacer(Modifier.height(10.dp)); Warning(t("import_bad"), C.danger) }
    Spacer(Modifier.height(18.dp))
    PrimaryButton(t("continue"), enabled = secret.isNotBlank()) { if (!m.startImport(secret, name)) bad = true else secret = "" }
    Spacer(Modifier.height(10.dp))
    SecondaryButton(t("back")) { m.route = Route.Welcome }
}

// ---------------------------------------------------------------- PIN
@Composable
fun SetPinScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = !m.busy) { m.route = Route.Welcome }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        PinPad(if (m.pinStep == 1) t("pin_new") else t("pin_confirm"), m.message, m.busy, m.pinReset) { pin ->
            if (m.onSetPin(pin)) scope.launch { m.createVault(pin) }
        }
    }
}

private fun FragmentActivityOf(ctx: android.content.Context): FragmentActivity? {
    var c = ctx
    while (c is android.content.ContextWrapper) { if (c is FragmentActivity) return c; c = c.baseContext }
    return null
}

@Composable
fun UnlockScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    val act = FragmentActivityOf(LocalContext.current)
    val useBio = m.bioOn && act != null
    fun scan() {
        if (act == null || m.busy) return
        m.bio.unlock(act, t("bio_title"), t("bio_sub"), t("bio_use_pin")) { r ->
            when (r) {
                is BioLock.Out.Ok -> scope.launch { m.unlock(r.pin) }
                is BioLock.Out.Invalidated -> { m.bioOn = false; m.message = t("bio_invalid") }
                else -> {}
            }
        }
    }
    LaunchedEffect(Unit) { if (useBio) scan() }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) { Logo(56) }
        PinPad(t("pin_enter"), m.message, m.busy, m.pinReset, onBio = if (useBio) ({ scan() }) else null) { pin ->
            scope.launch { m.unlock(pin) }
        }
    }
}

/** Turning fingerprint on from Settings needs the PIN once more. */
@Composable
fun PinForBioScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    val act = FragmentActivityOf(LocalContext.current)
    BackHandler(enabled = !m.busy) { m.message = null; m.route = Route.Home }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        PinPad(t("pin_enter"), m.message, m.busy, m.pinReset) { pin ->
            scope.launch {
                if (m.unlock(pin, Route.Home) && act != null) {
                    m.bio.enable(act, pin, t("bio_title"), t("bio_sub"), t("cancel")) { ok -> m.bioOn = ok }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Home (phase 1)
@Composable
fun HomeScreen(m: AppModel) {
    val w = m.active ?: return
    val clip = LocalClipboardManager.current
    val act = FragmentActivityOf(LocalContext.current)
    var copied by remember { mutableStateOf(false) }
    var askWipe by remember { mutableStateOf(false) }
    val backedUp = m.data?.backupConfirmed?.contains(w.id) == true

    Screen {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Logo(44)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("T-Guard Wallet", color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(w.name, color = C.emeraldSoft, fontSize = 13.sp)
            }
            IconButton(onClick = { m.lock() }) { Icon(Icons.Filled.Lock, t("lock"), tint = C.muted) }
        }
        Spacer(Modifier.height(18.dp))
        Card {
            Text(t("home_address"), color = C.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Text(w.address, color = C.text, fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(if (copied) t("copied") else t("copy")) { clip.setText(AnnotatedString(w.address)); copied = true }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            StatusLine(m.engineOk, if (m.engineOk) t("engine_ok") else t("engine_missing"))
            StatusLine(backedUp, if (backedUp) t("backup_ok") else t("backup_warn"))
        }
        Spacer(Modifier.height(12.dp))
        Warning(t("phase_note"), C.emeraldSoft)
        Spacer(Modifier.height(18.dp))
        Text(t("settings"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Spacer(Modifier.height(10.dp))
        Card {
            if (m.bio.available() || m.bioOn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("bio_setting"), color = C.text, modifier = Modifier.weight(1f))
                    Switch(m.bioOn, onCheckedChange = { on ->
                        if (on) { m.message = null; m.pinReset++; m.route = Route.PinForBio } else { m.bio.disable(); m.bioOn = false }
                    }, colors = SwitchDefaults.colors(checkedTrackColor = C.emerald))
                }
                HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("language"), color = C.text, modifier = Modifier.weight(1f)); LangSwitch()
            }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 10.dp))
            Text(t("wipe"), color = C.danger, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().clickable { askWipe = true }.padding(vertical = 8.dp))
        }
    }

    if (m.offerBio && act != null) {
        AlertDialog(onDismissRequest = { m.offerBio = false },
            title = { Text(t("bio_offer_title")) }, text = { Text(t("bio_offer")) },
            confirmButton = { TextButton({ m.offerBio = false; m.pinReset++; m.route = Route.PinForBio }) { Text(t("bio_yes")) } },
            dismissButton = { TextButton({ m.offerBio = false }) { Text(t("bio_no")) } })
    }
    if (askWipe) {
        AlertDialog(onDismissRequest = { askWipe = false },
            title = { Text(t("wipe")) }, text = { Text(t("wipe_confirm")) },
            confirmButton = { TextButton({ askWipe = false; m.wipe() }) { Text(t("wipe_yes"), color = C.danger) } },
            dismissButton = { TextButton({ askWipe = false }) { Text(t("cancel")) } })
    }
}

@Composable
private fun StatusLine(ok: Boolean, text: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(if (ok) C.emerald.copy(alpha = 0.2f) else C.gold.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Text(if (ok) "✓" else "!", color = if (ok) C.emerald else C.gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(text, color = C.text, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
    }
}
