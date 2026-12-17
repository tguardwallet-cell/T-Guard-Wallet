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
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import kotlinx.coroutines.launch

@Composable
fun Screen(scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val m = Modifier.fillMaxSize().background(C.bg).systemBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 16.dp)
    Column(if (scroll) m.verticalScroll(rememberScrollState()) else m, content = content)
}

@Composable
fun LangSwitch() = LangPill(full = true)

/** "AR ▾" pill that opens the language list (Arabic, English, Russian, German). */
@Composable
fun LangPill(full: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    BrandChip(if (full) I18n.label(I18n.lang) else I18n.lang.uppercase(), androidx.compose.material.icons.Icons.Filled.Language) { open = true }
    if (open) ChoiceSheet(t("language"), I18n.LANGS.map { Choice(it, I18n.label(it), badge = it.uppercase()) }, I18n.lang,
        icon = androidx.compose.material.icons.Icons.Filled.Language, onPick = { I18n.set(it) }, onClose = { open = false })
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
    BackHandler { when { m.backupVerifyId != null -> m.exitBackup(); m.addingWallet -> m.cancelAdd(); else -> { m.newWords = emptyList(); m.route = Route.Welcome } } }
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
    if (m.backupVerifyId != null) { Spacer(Modifier.height(10.dp)); SecondaryButton(t("close")) { m.exitBackup() } }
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
    BackHandler { if (m.addingWallet) m.cancelAdd() else m.route = Route.Welcome }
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
    SecondaryButton(t("back")) { if (m.addingWallet) m.cancelAdd() else m.route = Route.Welcome }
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

fun FragmentActivityOf(ctx: android.content.Context): FragmentActivity? {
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

@Composable
fun StatusLine(ok: Boolean, text: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(if (ok) C.emerald.copy(alpha = 0.2f) else C.gold.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Text(if (ok) "✓" else "!", color = if (ok) C.emerald else C.gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(text, color = C.text, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
fun AddingScreen(m: AppModel) {
    LaunchedEffect(Unit) { m.finishAdd() }
    Box(Modifier.fillMaxSize().background(C.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = C.emerald) }
}

// ---------------------------------------------------------------- phase 4 screens
@Composable
fun ChangePinScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = !m.busy) { m.message = null; m.route = Route.Home }
    val title = when (m.changeStep) { 0 -> t("pin_old"); 1 -> t("pin_new"); else -> t("pin_confirm") }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        PinPad(title, m.message, m.busy, m.pinReset) { pin -> scope.launch { m.onChangePin(pin) } }
    }
}

@Composable
fun BackupAuthScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    val act = FragmentActivityOf(LocalContext.current)
    val shots = m.authPurpose == "shots"
    BackHandler(enabled = !m.busy) { m.message = null; m.authPurpose = ""; m.route = Route.Home }
    val useBio = m.bioOn && act != null
    fun go(pin: String) = scope.launch { if (m.verifyPin(pin)) { if (shots) m.allowScreenshotsConfirmed() else m.afterBackupAuth() } }
    fun scan() {
        if (act == null || m.busy) return
        m.bio.unlock(act, t("bio_title"), t("bio_sub"), t("bio_use_pin")) { r ->
            when (r) { is BioLock.Out.Ok -> go(r.pin); is BioLock.Out.Invalidated -> { m.bioOn = false; m.message = t("bio_invalid") }; else -> {} }
        }
    }
    LaunchedEffect(Unit) { if (useBio) scan() }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        PinPad(if (shots) t("shots_auth") else t("backup_auth"), m.message, m.busy, m.pinReset, onBio = if (useBio) ({ scan() }) else null) { pin -> go(pin) }
    }
}

@Composable
fun ShowKeyScreen(m: AppModel) = Screen {
    BackHandler { m.exitBackup() }
    var reveal by remember { mutableStateOf(false) }
    Title(t("key_title"))
    Warning(t("key_warn"))
    Spacer(Modifier.height(16.dp))
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Text(if (reveal) m.shownKey else "•".repeat(32), color = C.text, fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(16.dp)).clickable { reveal = !reveal }.padding(16.dp))
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(t("key_saved")) { m.active?.let { m.finishBackup(it.id) } }
    Spacer(Modifier.height(10.dp))
    SecondaryButton(t("close")) { m.exitBackup() }
}

@Composable
fun PrivacyScreen(m: AppModel) {
    BackHandler { m.route = Route.Home }
    Column(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().background(C.bg).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = { m.route = Route.Home }) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, t("back"), tint = C.text) }
            Text(t("info_privacy"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                setBackgroundColor(0xFF070A12.toInt())
                // language tabs stay inside the page; nothing else is opened
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: android.webkit.WebView?, r: android.webkit.WebResourceRequest?) =
                        r?.url?.toString()?.startsWith("file:///android_asset/privacy.html") != true
                }
                // the page switches language with #ar / #en / #ru / #de (pure CSS, no JavaScript)
                loadUrl("file:///android_asset/privacy.html#" + I18n.lang)
            }
        }, modifier = Modifier.fillMaxSize())
    }
}
