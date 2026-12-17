package com.tguard.wallet.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.tguard.wallet.core.BioLock
import com.tguard.wallet.core.Tron
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

private fun BigDecimal.fmt(scale: Int) = setScale(scale, RoundingMode.DOWN).toPlainString()
private fun Double.usd() = "$" + BigDecimal.valueOf(this).setScale(2, RoundingMode.HALF_UP).toPlainString()
private fun sunFmt(sun: Long) = Tron.sunToTrx(sun).setScale(2, RoundingMode.UP).toPlainString()

@Composable
private fun Ltr(content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("back"), tint = C.text) }
        Text(title, color = C.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun TokenBadge(sym: String) {
    val (bg, ch) = if (sym == "USDT") Color(0xFF26A17B) to "₮" else Color(0xFFEB0029) to "T"
    Box(Modifier.size(42.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(ch, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
    }
}

// ================================================================= Home
@Composable
fun HomeScreen(m: AppModel) {
    val w = m.active ?: return
    val scope = rememberCoroutineScope()
    val act = FragmentActivityOf(LocalContext.current)
    var askWipe by remember { mutableStateOf(false) }
    val backedUp = m.data?.backupConfirmed?.contains(w.id) == true
    LaunchedEffect(w.id) { m.refresh() }

    val p = m.price?.usd
    val usdt = m.usdtBalance(); val trx = m.trxBalance()
    val total = usdt.toDouble() + (if (p != null) trx.toDouble() * p else 0.0)

    Screen {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Logo(44)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("T-Guard Wallet", color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(w.name, color = C.emeraldSoft, fontSize = 13.sp)
            }
            IconButton(onClick = { scope.launch { m.refresh() } }, enabled = !m.refreshing) {
                if (m.refreshing) CircularProgressIndicator(Modifier.size(20.dp), color = C.emerald, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Refresh, t("refresh"), tint = C.muted)
            }
            IconButton(onClick = { m.lock() }) { Icon(Icons.Filled.Lock, t("lock"), tint = C.muted) }
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0E3B2E), Color(0xFF0B1A2E)))).border(1.dp, C.emerald.copy(alpha = 0.3f), RoundedCornerShape(26.dp)).padding(20.dp)) {
            Text(t("total"), color = C.emeraldSoft, fontSize = 13.sp)
            Ltr { Text(total.usd(), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = if (I18n.rtl) TextAlign.End else TextAlign.Start) }
            if (m.netError) Text(t("net_err"), color = C.gold, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(t("send"), Modifier.weight(1f)) { m.openSend(true) }
                SecondaryButton(t("receive"), Modifier.weight(1f)) { m.route = Route.Receive }
            }
        }
        Spacer(Modifier.height(14.dp))
        Card {
            AssetRow("USDT", "Tether · TRC20", usdt.fmt(2), usdt.toDouble().usd()) { m.openSend(true) }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            AssetRow("TRX", if (p != null) "TRON · ${"$"}${BigDecimal.valueOf(p).setScale(4, RoundingMode.HALF_UP)}" else "TRON",
                trx.fmt(2), if (p != null) (trx.toDouble() * p).usd() else "—") { m.openSend(false) }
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
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t("language"), color = C.text, modifier = Modifier.weight(1f)); LangSwitch() }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 10.dp))
            Text(t("wipe"), color = C.danger, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().clickable { askWipe = true }.padding(vertical = 8.dp))
        }
    }
    if (m.offerBio && act != null) {
        AlertDialog(onDismissRequest = { m.offerBio = false }, title = { Text(t("bio_offer_title")) }, text = { Text(t("bio_offer")) },
            confirmButton = { TextButton({ m.offerBio = false; m.pinReset++; m.route = Route.PinForBio }) { Text(t("bio_yes")) } },
            dismissButton = { TextButton({ m.offerBio = false }) { Text(t("bio_no")) } })
    }
    if (askWipe) {
        AlertDialog(onDismissRequest = { askWipe = false }, title = { Text(t("wipe")) }, text = { Text(t("wipe_confirm")) },
            confirmButton = { TextButton({ askWipe = false; m.wipe() }) { Text(t("wipe_yes"), color = C.danger) } },
            dismissButton = { TextButton({ askWipe = false }) { Text(t("cancel")) } })
    }
}

@Composable
private fun AssetRow(sym: String, sub: String, amount: String, usd: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        TokenBadge(sym)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(sym, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(sub, color = C.muted, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(amount, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
            Text(usd, color = C.muted, fontSize = 12.sp)
        }
    }
}

// ================================================================= Receive
private fun qr(text: String, size: Int = 640): Bitmap {
    val bm = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) bmp.setPixel(x, y, if (bm[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    return bmp
}

@Composable
fun ReceiveScreen(m: AppModel) {
    val w = m.active ?: return
    BackHandler { m.route = Route.Home }
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val bmp = remember(w.address) { qr(w.address).asImageBitmap() }
    Screen {
        TopBar(t("receive_title")) { m.route = Route.Home }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(bmp, null, Modifier.size(250.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(10.dp))
        }
        Spacer(Modifier.height(16.dp))
        Ltr { Text(w.address, color = C.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(if (copied) t("copied") else t("copy"), Modifier.weight(1f)) { clip.setText(AnnotatedString(w.address)); copied = true }
            SecondaryButton(t("share"), Modifier.weight(1f)) {
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, w.address), null))
            }
        }
        Spacer(Modifier.height(16.dp))
        Warning(t("receive_warn"))
    }
}

// ================================================================= Send
@Composable
fun SendScreen(m: AppModel) {
    BackHandler(enabled = !m.busy) { m.route = Route.Home }
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    val sym = if (m.sendUsdt) "USDT" else "TRX"
    val avail = if (m.sendUsdt) m.usdtBalance().fmt(2) else m.trxBalance().fmt(2)
    Screen {
        TopBar(t("send_title")) { m.route = Route.Home }
        Ltr {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(16.dp)).padding(4.dp)) {
                listOf(true to "USDT (TRC20)", false to "TRX").forEach { (u, label) ->
                    Text(label, color = if (m.sendUsdt == u) Color.White else C.muted, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (m.sendUsdt == u) C.emerald else Color.Transparent)
                            .clickable { m.sendUsdt = u; m.sendError = null }.padding(vertical = 12.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(t("to_label"), color = C.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Ltr {
            OutlinedTextField(m.sendTo, { m.sendTo = it.trim(); m.sendError = null }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("T…") }, textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                trailingIcon = { TextButton({ clip.getText()?.text?.let { Regex("T[1-9A-HJ-NP-Za-km-z]{33}").find(it)?.value }?.let { m.sendTo = it } }) { Text(t("paste"), color = C.emeraldSoft) } },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("amount_label"), color = C.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(t("available").replace("{v}", "$avail $sym"), color = C.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        Ltr {
            OutlinedTextField(m.sendAmount, { v -> m.sendAmount = v.filter { it.isDigit() || it == '.' || it == ',' }.take(20); m.sendError = null }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), placeholder = { Text("0.00") },
                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                trailingIcon = { TextButton({ m.setMax() }) { Text(t("max"), color = C.emeraldSoft) } },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.emerald, unfocusedBorderColor = C.line))
        }
        m.sendError?.let { Spacer(Modifier.height(12.dp)); Warning(it, C.danger) }
        Spacer(Modifier.height(20.dp))
        if (m.busy) Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = C.emerald) }
        else PrimaryButton(t("review"), enabled = m.sendTo.isNotBlank() && m.sendAmount.isNotBlank()) { scope.launch { m.prepareReview() } }
    }
}

@Composable
private fun Line(label: String, value: String, sub: String? = null, color: Color = C.text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = C.muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Ltr { Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            if (sub != null) Text(sub, color = C.muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun ReviewScreen(m: AppModel) {
    val r = m.review ?: return
    BackHandler { m.route = Route.Send }
    val p = m.price?.usd
    val sym = if (r.usdt) "USDT" else "TRX"
    Screen {
        TopBar(t("review_title")) { m.route = Route.Send }
        Card {
            Line(t("r_amount"), "${r.amount.stripTrailingZeros().toPlainString()} $sym")
            HorizontalDivider(color = C.line)
            Text(t("r_to"), color = C.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            Ltr { Text(r.to, color = C.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            Line(t("r_service"), "${"%.2f".format(java.util.Locale.US, r.serviceTrx)} TRX", if (r.serviceUsd > 0) "≈ ${r.serviceUsd.usd()}" else null, C.gold)
            if (r.pendingTrx > 0) Line(t("r_pending"), "${"%.2f".format(java.util.Locale.US, r.pendingTrx)} TRX", null, C.gold)
            val netSub = buildList {
                if (r.est.energy > 0) add(t("r_energy").replace("{n}", "%,d".format(java.util.Locale.US, r.est.energy)))
                if (!r.est.exact) add(t("r_approx"))
                if (r.est.activationSun > 0) add(t("r_activation"))
                if (p != null) add("≈ " + (Tron.sunToTrx(r.est.totalSun).toDouble() * p).usd())
            }.joinToString(" · ")
            Line(t("r_network"), "${sunFmt(r.est.totalSun)} TRX", netSub.ifEmpty { null })
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 4.dp))
            Line(t("r_trx_needed"), "${sunFmt(r.trxNeededSun)} TRX", null, if (r.enoughTrx) C.text else C.danger)
            Line(t("r_trx_have"), "${Tron.sunToTrx(r.trxHaveSun).fmt(2)} TRX")
        }
        Spacer(Modifier.height(12.dp))
        if (!r.enoughTrx) { Warning(t("r_not_enough"), C.danger); Spacer(Modifier.height(10.dp)) }
        if (r.newRecipient) { Warning(t("r_new_addr")); Spacer(Modifier.height(10.dp)) }
        if (r.firstSend) { Warning(t("r_first")); Spacer(Modifier.height(10.dp)) }
        Spacer(Modifier.height(8.dp))
        PrimaryButton(t("confirm_send"), enabled = r.enoughTrx) { m.confirmReview() }
        Spacer(Modifier.height(10.dp))
        SecondaryButton(t("back")) { m.route = Route.Send }
    }
}

@Composable
fun AuthSendScreen(m: AppModel) {
    val scope = rememberCoroutineScope()
    val act = FragmentActivityOf(LocalContext.current)
    var sending by remember { mutableStateOf(false) }
    BackHandler(enabled = !m.busy && !sending) { m.route = Route.Review }
    val useBio = m.bioOn && act != null
    fun go(pin: String) = scope.launch { if (m.verifyPin(pin)) { sending = true; m.executeSend() } }
    fun scan() {
        if (act == null || m.busy) return
        m.bio.unlock(act, t("bio_title"), t("bio_sub"), t("bio_use_pin")) { r ->
            when (r) {
                is BioLock.Out.Ok -> go(r.pin)
                is BioLock.Out.Invalidated -> { m.bioOn = false; m.message = t("bio_invalid") }
                else -> {}
            }
        }
    }
    LaunchedEffect(Unit) { if (useBio) scan() }
    Box(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        if (sending) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = C.emerald); Spacer(Modifier.height(16.dp)); Text(t("sending"), color = C.text)
        } else PinPad(t("auth_send"), m.message, m.busy, m.pinReset, onBio = if (useBio) ({ scan() }) else null) { pin -> go(pin) }
    }
}

@Composable
fun ResultScreen(m: AppModel) {
    val r = m.result ?: return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun home() { m.result = null; m.route = Route.Home; scope.launch { m.refresh() } }
    BackHandler { home() }
    Screen {
        Spacer(Modifier.height(40.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(84.dp).clip(CircleShape).background((if (r.ok) C.emerald else C.danger).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(if (r.ok) Icons.Filled.CheckCircle else Icons.Filled.Error, null, tint = if (r.ok) C.emerald else C.danger, modifier = Modifier.size(52.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(if (r.ok) t("res_ok") else t("res_fail"), color = C.text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        if (!r.ok) { Warning(r.message, C.danger); Spacer(Modifier.height(12.dp)) }
        if (r.feeDeferred) { Warning(t("res_fee_deferred")); Spacer(Modifier.height(12.dp)) }
        if (r.txid.isNotEmpty()) {
            Card {
                Text(t("res_txid"), color = C.muted, fontSize = 13.sp)
                Ltr { Text(r.txid, color = C.text, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(t("view_tronscan")) { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://tronscan.org/#/transaction/${r.txid}"))) }
            Spacer(Modifier.height(10.dp))
        }
        PrimaryButton(t("back_wallet")) { home() }
    }
}
