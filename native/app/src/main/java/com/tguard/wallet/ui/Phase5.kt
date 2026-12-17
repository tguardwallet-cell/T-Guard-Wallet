package com.tguard.wallet.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.tguard.wallet.core.Swap
import com.tguard.wallet.core.Token
import com.tguard.wallet.core.Tokens
import com.tguard.wallet.core.Tron
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

// ================================================================= token logo
private val PALETTE = listOf(Color(0xFF6366F1), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEC4899), Color(0xFF0EA5E9), Color(0xFF8B5CF6))

private var bundledCache: Set<String>? = null

/** logos shipped inside the app (downloaded at build time), by contract address or "TRX" */
@Composable
fun bundledLogos(): Set<String> {
    val ctx = LocalContext.current
    return remember { bundledCache ?: (try { ctx.assets.list("logos")?.map { it.removeSuffix(".png") }?.toSet() } catch (_: Exception) { null } ?: emptySet()).also { bundledCache = it } }
}

@Composable
fun BundledLogo(key: String, size: Int) {
    androidx.compose.foundation.Image(
        painter = coil.compose.rememberAsyncImagePainter("file:///android_asset/logos/$key.png"), contentDescription = null,
        contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(CircleShape).background(Color.White))
}

@Composable
fun TokenLogo(tk: Token, size: Int = 42) {
    if (tk.contract in bundledLogos()) { BundledLogo(tk.contract, size); return }
    when (tk.contract) {
        Swap.TRX -> { Box(Modifier.size(size.dp)) { TokenBadgeSized("TRX", size) }; return }
        Tron.USDT -> { Box(Modifier.size(size.dp)) { TokenBadgeSized("USDT", size) }; return }
    }
    val fallback: @Composable () -> Unit = {
        val c = PALETTE[(tk.contract.hashCode() and 0x7fffffff) % PALETTE.size]
        Box(Modifier.size(size.dp).clip(CircleShape).background(Brush.linearGradient(listOf(c, c.copy(alpha = 0.55f)))).border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape), contentAlignment = Alignment.Center) {
            Text(tk.symbol.take(3), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size / 3.6).sp, maxLines = 1)
        }
    }
    if (tk.logo.isEmpty()) fallback()
    else SubcomposeAsyncImage(model = tk.logo, contentDescription = tk.symbol, contentScale = ContentScale.Crop,
        modifier = Modifier.size(size.dp).clip(CircleShape).background(C.cardHi), loading = { fallback() }, error = { fallback() })
}

@Composable
private fun TokenBadgeSized(sym: String, size: Int) {
    val (bg, ch) = if (sym == "USDT") Color(0xFF26A17B) to "₮" else Color(0xFFEB0029) to "T"
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(ch, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size / 2.1).sp)
    }
}

@Composable
private fun VerifiedTag(verified: Boolean) {
    if (verified) Icon(Icons.Filled.Verified, null, tint = C.emerald, modifier = Modifier.size(15.dp))
}

// ================================================================= wallet tab: added tokens + manage + P2P
@Composable
fun CustomTokenRows(m: AppModel, onOpen: (Token) -> Unit) {
    m.customTokens.forEach { tk ->
        HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
        val bal = tk.human(m.tokenBalance(tk.contract))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onOpen(tk) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TokenLogo(tk)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tk.symbol, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp); Spacer(Modifier.width(4.dp)); VerifiedTag(tk.verified)
                }
                Text(tk.name, color = C.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(m.mask(bal.smart()), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                Text(m.tokenUsd[tk.contract]?.let { m.mask(it.usd()) } ?: "—", color = C.muted, fontSize = 12.sp)
            }
        }
    }
    HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { m.route = Route.Tokens }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(Icons.Filled.AddCircleOutline, null, tint = C.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
        Text(t("tok_manage"), color = C.gold, fontWeight = FontWeight.ExtraBold)
    }
}

fun BigDecimal.smart(): String {
    val v = this.abs()
    val sc = when { v.signum() == 0 -> 2; v >= BigDecimal(1000) -> 2; v >= BigDecimal.ONE -> 4; else -> 6 }
    return setScale(sc, RoundingMode.DOWN).stripTrailingZeros().toPlainString().let { if (!it.contains('.') && v.signum() == 0) "0.00" else it }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenSheet(m: AppModel, tk: Token, close: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    ModalBottomSheet(onDismissRequest = close, containerColor = C.card) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TokenLogo(tk, 64)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) { Text(tk.symbol, color = C.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold); Spacer(Modifier.width(6.dp)); VerifiedTag(tk.verified) }
            Text(tk.name, color = C.muted)
            Spacer(Modifier.height(10.dp))
            Ltr { Text(m.mask(tk.human(m.tokenBalance(tk.contract)).smart()) + " " + tk.symbol, color = C.gold, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.cardHi).clickable { clip.setText(AnnotatedString(tk.contract)); m.toast = t("copied") }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(t("tok_contract"), color = C.muted, fontSize = 12.sp)
                Ltr { Text(short(tk.contract), color = C.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), textAlign = TextAlign.Center) }
                Icon(Icons.Filled.ContentCopy, null, tint = C.emeraldSoft, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton(t("swap")) { close(); m.openSwap(tk) }
            Spacer(Modifier.height(8.dp))
            SecondaryButton(t("view_tronscan")) { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://tronscan.org/#/token20/${tk.contract}"))) }
            Spacer(Modifier.height(8.dp))
            Text(t("tok_hide"), color = C.danger, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { m.toggleToken(tk); close() }.padding(12.dp))
        }
    }
}

@Composable
fun P2PEntry(m: AppModel, open: () -> Unit) {
    if (!m.p2pEnabled) return
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.card).border(1.dp, C.emerald.copy(alpha = 0.3f), RoundedCornerShape(22.dp))
        .clickable(onClick = open).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(C.emerald.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Payments, null, tint = C.emeraldSoft) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(t("p2p_btn"), color = C.text, fontWeight = FontWeight.ExtraBold)
            Text(t("p2p_sub"), color = C.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.gold)
    }
}

/** P2P only OPENS well-known platforms in the browser; the links are fixed in the app, the server can only switch it on/off. */
private val P2P_PLATFORMS = listOf("Binance P2P" to "https://p2p.binance.com/", "OKX P2P" to "https://www.okx.com/p2p-markets", "Bybit P2P" to "https://www.bybit.com/fiat/trade/otc/")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2PSheet(m: AppModel, close: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    ModalBottomSheet(onDismissRequest = close, containerColor = C.card) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 26.dp).verticalScrollSafe()) {
            Text(t("p2p_btn"), color = C.text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            Text(t("p2p_intro"), color = C.muted, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            P2P_PLATFORMS.forEach { (name, url) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(C.cardHi)
                    .clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = C.text, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text(t("p2p_open"), color = C.emeraldSoft, fontWeight = FontWeight.Bold, fontSize = 13.sp); Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.OpenInNew, null, tint = C.emeraldSoft, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            SecondaryButton(t("p2p_copy")) { m.active?.let { clip.setText(AnnotatedString(it.address)); m.toast = t("copied") } }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.gold.copy(alpha = 0.1f)).border(1.dp, C.gold.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(14.dp)) {
                Text(t("p2p_tips"), color = C.gold, fontWeight = FontWeight.ExtraBold)
                (1..4).forEach { Text("• " + t("p2p_tip$it"), color = C.text.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
            Spacer(Modifier.height(10.dp))
            Text(t("p2p_note"), color = C.muted, fontSize = 11.sp)
        }
    }
}

// ================================================================= manage tokens + safe search
@Composable
fun TokensScreen(m: AppModel) {
    BackHandler { m.route = Route.Home }
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("featured") }
    var live by remember { mutableStateOf<List<Token>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Token?>(null) }
    var lookupState by remember { mutableStateOf("") }   // "", checking, bad, scam
    LaunchedEffect(Unit) { if (m.directory.size <= Tokens.BUILT_IN.size) m.loadPhase5() }
    LaunchedEffect(q) {
        found = null; lookupState = ""
        val s = q.trim()
        if (Tokens.looksLikeContract(s)) {
            if (s == Tron.USDT) return@LaunchedEffect
            if ((m.directory + m.customTokens).any { it.contract == s }) return@LaunchedEffect
            lookupState = "checking"; delay(300)
            val owner = m.active?.address ?: return@LaunchedEffect
            val tk = try { Tokens.lookup(s, owner) } catch (_: Exception) { null }
            val info = if (tk != null) Tokens.info(s) else null      // Tronscan: logo + verification
            when {
                tk == null -> lookupState = "bad"
                Tokens.impersonator(tk.symbol, tk.name, tk.contract) -> lookupState = "scam"
                info?.unsafe == true -> lookupState = "unsafe"
                else -> { found = if (info != null) tk.copy(verified = info.verified, logo = info.logo) else tk; lookupState = "" }
            }
        } else if (s.length >= 2) {
            delay(350); searching = true
            live = try { Tokens.search(s) } catch (_: Exception) { emptyList() }
            searching = false
        } else live = emptyList()
    }
    val s = q.trim().lowercase()
    val base = when (filter) {
        "added" -> m.customTokens
        "featured" -> if (s.isEmpty()) m.directory.filter { it.featured } else m.directory
        else -> m.directory
    }
    val local = if (s.isEmpty()) base else base.filter { it.symbol.lowercase().contains(s) || it.name.lowercase().contains(s) || it.contract.lowercase() == s }
    val list = (local + if (filter == "added") emptyList() else live).distinctBy { it.contract }.let { l ->
        if (Tokens.looksLikeContract(q.trim())) l.filter { it.contract == q.trim() } else l
    }

    Screen(scroll = false) {
        TopBar(t("tok_title")) { m.route = Route.Home }
        OutlinedTextField(q, { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(t("tok_search_ph"), color = C.muted) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.gold) },
            trailingIcon = { if (searching) CircularProgressIndicator(Modifier.size(18.dp), color = C.emerald, strokeWidth = 2.dp) else if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Filled.Close, null, tint = C.muted) } },
            shape = RoundedCornerShape(18.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("featured" to t("tok_f_featured"), "all" to t("tok_f_all"), "added" to t("tok_f_added")).forEach { (k, label) ->
                val sel = filter == k
                Text(label, color = if (sel) C.bg else C.text, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) Brush.horizontalGradient(listOf(C.gold, Color(0xFFF59E0B))) else Brush.horizontalGradient(listOf(C.card, C.card)))
                        .border(1.dp, if (sel) Color.Transparent else C.line, RoundedCornerShape(50)).clickable { filter = k }.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(t("tok_safety"), color = C.emeraldSoft, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        // pasted contract read from the chain
        when (lookupState) {
            "checking" -> Text(t("tok_checking"), color = C.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
            "bad" -> Warning(t("tok_bad_contract"), C.danger)
            "scam" -> Warning(t("tok_scam"), C.danger)
            "unsafe" -> Warning(t("tok_unsafe"), C.danger)
        }
        found?.let { tk ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.card).border(1.dp, C.gold.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TokenLogo(tk)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${tk.name} (${tk.symbol})", color = C.text, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(4.dp)); VerifiedTag(tk.verified)
                        }
                        Ltr { Text("Decimals ${tk.decimals} · ${short(tk.contract)}", color = C.muted, fontSize = 12.sp) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (tk.verified) Text(t("tok_verified_ts"), color = C.emeraldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                else Warning(t("tok_unverified"), C.gold)
                Spacer(Modifier.height(8.dp))
                PrimaryButton(t("tok_add_anyway")) { m.toggleToken(tk); found = null; q = "" }
            }
            Spacer(Modifier.height(8.dp))
        }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f)) {
            if (list.isEmpty() && lookupState.isEmpty() && found == null) item {
                Text(if (filter == "added") t("tok_none_added") else t("tok_none"), color = C.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
            items(list.size) { i ->
                val tk = list[i]
                val on = m.customTokens.any { it.contract == tk.contract }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(C.card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokenLogo(tk, 38)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tk.symbol, color = C.text, fontWeight = FontWeight.ExtraBold); Spacer(Modifier.width(4.dp)); VerifiedTag(tk.verified)
                            if (tk.featured) { Spacer(Modifier.width(6.dp)); Text(t("tok_featured_tag"), color = C.gold, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(C.gold.copy(alpha = 0.12f)).padding(horizontal = 5.dp, vertical = 1.dp)) }
                        }
                        Text(tk.name, color = C.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Ltr { Switch(on, { m.toggleToken(tk) }, colors = SwitchDefaults.colors(checkedTrackColor = C.emerald)) }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

// ================================================================= swap
@Composable
fun SwapScreen(m: AppModel) {
    BackHandler(enabled = !m.busy) { m.route = Route.Home }
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf<Boolean?>(null) }   // true = from, false = to
    LaunchedEffect(m.swapFrom, m.swapTo, m.swapAmount) { delay(350); m.livePreview() }
    LaunchedEffect(Unit) { if (m.account == null) m.refresh() }
    val avail = m.swapBalance(m.swapFrom)
    Screen {
        TopBar(t("sw_title")) { m.route = Route.Home }
        // ---- from
        SwapBox(t("sw_from"), m.swapFrom, { picker = true }) {
            Ltr {
                OutlinedTextField(m.swapAmount, { m.swapAmount = it.trim(); m.swapError = null }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0.00", fontSize = 24.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = LocalTextStyle.current.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ltr { Text(t("sw_avail") + " " + avail.smart() + " " + m.swapFrom.symbol, color = C.muted, fontSize = 12.sp, modifier = Modifier.weight(1f)) }
                listOf(25, 50, 100).forEach { p ->
                    Text(if (p == 100) t("max") else "$p%", color = C.gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(10.dp)).background(C.gold.copy(alpha = 0.12f)).clickable { m.setSwapPercent(p) }.padding(horizontal = 9.dp, vertical = 5.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().offset(y = (-6).dp), contentAlignment = Alignment.Center) {
            Box(Modifier.offset(y = 0.dp).size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(C.emerald, C.emeraldDeep))).border(3.dp, C.bg, CircleShape)
                .clickable { m.flipSwap() }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.SwapVert, t("sw_flip"), tint = Color.White) }
        }
        // ---- to
        SwapBox(t("sw_to"), m.swapTo, { picker = false }) {
            Ltr { Text(m.swapOut?.smart() ?: "0.00", color = if (m.swapOut != null) C.emeraldSoft else C.muted, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            Line(t("sw_rate"), if (m.swapNoRoute) t("sw_no_route") else m.swapRate?.let { "1 ${m.swapFrom.symbol} ≈ ${it.smart()} ${m.swapTo.symbol}" } ?: "…",
                color = if (m.swapNoRoute) C.danger else C.text)
            Line(t("sw_route"), Swap.path(m.swapFrom, m.swapTo).let { if (it.size == 2) "${m.swapFrom.symbol} → ${m.swapTo.symbol}" else "${m.swapFrom.symbol} → TRX → ${m.swapTo.symbol}" } + " · SunSwap V2")
            Line(t("sw_service"), "0.3% (TRX)", color = C.emeraldSoft)
            Spacer(Modifier.height(6.dp))
            Text(t("sw_slippage"), color = C.muted, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.005, 0.01, 0.03).forEach { s ->
                    val sel = m.slippage == s
                    Text(BigDecimal.valueOf(s * 100).stripTrailingZeros().toPlainString() + "%", color = if (sel) Color.White else C.text, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (sel) C.emerald else C.cardHi).clickable { m.slippage = s }.padding(vertical = 9.dp))
                }
            }
        }
        m.swapError?.let { Spacer(Modifier.height(10.dp)); Warning(it, C.danger) }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(if (m.busy) t("checking") else t("sw_review"), enabled = !m.busy && !m.swapNoRoute && m.swapAmount.isNotBlank()) { scope.launch { m.prepareSwap() } }
        Spacer(Modifier.height(10.dp))
        Text(t("sw_note"), color = C.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    picker?.let { isFrom ->
        val cur = if (isFrom) m.swapFrom else m.swapTo
        AssetPicker(m, cur, { m.pickSwap(isFrom, it) }) { picker = null }
    }
}

@Composable
private fun SwapBox(label: String, tk: Token, pick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(22.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = C.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(50)).background(C.cardHi).border(1.dp, C.gold.copy(alpha = 0.35f), RoundedCornerShape(50)).clickable(onClick = pick).padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                TokenLogo(tk, 28); Spacer(Modifier.width(6.dp))
                Text(tk.symbol, color = C.text, fontWeight = FontWeight.ExtraBold)
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = C.gold, modifier = Modifier.size(18.dp))
            }
        }
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetPicker(m: AppModel, current: Token, pick: (Token) -> Unit, close: () -> Unit) {
    var q by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = close, containerColor = C.card) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 20.dp)) {
            Text(t("sw_pick"), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(q, { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth(), placeholder = { Text(t("tok_search_ph"), color = C.muted) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.gold) }, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
            Spacer(Modifier.height(8.dp))
            val s = q.trim().lowercase()
            val list = m.swappable().filter { s.isEmpty() || it.symbol.lowercase().contains(s) || it.name.lowercase().contains(s) }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(list.size) { i ->
                    val tk = list[i]; val sel = tk.contract == current.contract
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp)).background(if (sel) C.emerald.copy(alpha = 0.14f) else C.cardHi)
                        .border(1.dp, if (sel) C.emerald.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(16.dp))
                        .clickable { pick(tk); close() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TokenLogo(tk, 36)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Text(tk.symbol, color = C.text, fontWeight = FontWeight.ExtraBold); Spacer(Modifier.width(4.dp)); VerifiedTag(tk.verified) }
                            Text(tk.name, color = C.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Ltr { Text(m.swapBalance(tk).smart(), color = C.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun SwapReviewScreen(m: AppModel) {
    val q = m.swapQuote ?: run { m.route = Route.Swap; return }
    BackHandler { m.route = Route.Swap }
    val p = m.price?.usd
    Screen {
        TopBar(t("sw_review_title")) { m.route = Route.Swap }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenLogo(q.from, 40); Spacer(Modifier.width(10.dp))
                Ltr { Text("${q.inHuman().smart()} ${q.from.symbol}", color = C.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
            }
            Icon(Icons.Filled.ArrowDownward, null, tint = C.gold, modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenLogo(q.to, 40); Spacer(Modifier.width(10.dp))
                Ltr { Text("≈ ${q.outHuman().smart()} ${q.to.symbol}", color = C.emeraldSoft, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            Line(t("sw_rate"), "1 ${q.from.symbol} ≈ ${q.rate().smart()} ${q.to.symbol}")
            Line(t("sw_min"), "${q.minHuman().smart()} ${q.to.symbol}", sub = t("sw_min_hint").replace("{p}", BigDecimal.valueOf(q.slippage * 100).stripTrailingZeros().toPlainString()))
            Line(t("sw_service"), if (q.feeTrx > 0) "${q.feeTrx} TRX" + (p?.let { " (${(q.feeTrx * it).usd()})" } ?: "") else t("free"), color = C.emeraldSoft)
            Line(t("sw_network"), "≈ ${sunFmt(q.networkSun)} TRX", sub = t("sw_network_hint"))
            if (q.needApprove) Line(t("sw_approve"), t("sw_approve_exact"), sub = t("sw_approve_hint"), color = C.gold)
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            Line(t("sw_trx_needed"), "${sunFmt(q.trxNeededSun)} TRX", sub = t("sw_trx_have").replace("{n}", sunFmt(q.trxHaveSun)), color = if (q.enoughTrx) C.text else C.danger)
        }
        Spacer(Modifier.height(12.dp))
        if (!q.enoughTrx) { Warning(t("r_not_enough"), C.danger); Spacer(Modifier.height(12.dp)) }
        Warning(t("sw_review_warn"))
        Spacer(Modifier.height(14.dp))
        PrimaryButton(t("sw_confirm"), enabled = q.enoughTrx) { m.confirmSwap() }
    }
}

// ================================================================= help & support
const val SUPPORT_EMAIL = ""   // official support address: filled in before launch

@Composable
fun HelpScreen(m: AppModel) {
    BackHandler { m.route = Route.Home; m.tab = Tab.Settings }
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(-1) }
    Screen {
        TopBar(t("help_title")) { m.route = Route.Home; m.tab = Tab.Settings }
        Warning(t("help_never"), C.gold)
        Spacer(Modifier.height(12.dp))
        (1..10).forEach { i ->
            val sel = open == i
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(C.card)
                .border(1.dp, if (sel) C.emerald.copy(alpha = 0.45f) else C.line, RoundedCornerShape(18.dp)).clickable { open = if (sel) -1 else i }.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("faq_q$i"), color = if (sel) C.emeraldSoft else C.text, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Icon(if (sel) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = C.gold)
                }
                if (sel) Text(t("faq_a$i"), color = C.text.copy(alpha = 0.85f), fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        if (SUPPORT_EMAIL.isNotEmpty()) {
            PrimaryButton(t("help_contact")) {
                val body = "\n\n—\nT-Guard ${com.tguard.wallet.BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE}"
                try { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL?subject=" + Uri.encode("T-Guard support") + "&body=" + Uri.encode(body)))) } catch (_: Exception) { m.toast = SUPPORT_EMAIL }
            }
            Spacer(Modifier.height(6.dp))
            Text(t("help_contact_note"), color = C.muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(20.dp))
    }
}
