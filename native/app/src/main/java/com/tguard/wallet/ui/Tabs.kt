@file:OptIn(ExperimentalMaterial3Api::class)
package com.tguard.wallet.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tguard.wallet.core.Contact
import com.tguard.wallet.core.Push
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import com.tguard.wallet.core.Tron
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun short(a: String) = if (a.length > 14) a.take(6) + "…" + a.takeLast(6) else a

// ================================================================= host: header + tab + bottom bar
@Composable
fun HomeScreen(m: AppModel) {
    val w = m.active ?: return
    val scope = rememberCoroutineScope()
    var switcher by remember { mutableStateOf(false) }
    LaunchedEffect(w.id) { m.refreshAll(); m.syncPush(); m.loadPhase5() }
    val ctx = LocalContext.current
    LaunchedEffect(m.toast) { m.toast?.let { android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_LONG).show(); m.toast = null } }
    Column(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        // header
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(44)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp).clip(RoundedCornerShape(10.dp)).clickable { switcher = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(w.name, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Filled.ArrowDropDown, null, tint = C.gold)
                }
                Text("USDT & TRX", color = C.emeraldSoft, fontSize = 12.sp)
            }
            LangPill()
            Spacer(Modifier.width(8.dp))
            Pill(if (m.netError) t("offline") else t("online"), if (m.netError) C.danger else C.emerald)
        }
        Box(Modifier.weight(1f)) {
            when (m.tab) {
                Tab.Wallet -> WalletTab(m)
                Tab.Activity -> ActivityTab(m)
                Tab.Settings -> SettingsTab(m)
            }
        }
        // bottom navigation
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(C.card)
            .border(1.dp, C.line, RoundedCornerShape(24.dp)).padding(6.dp)) {
            NavItem(Icons.Filled.AccountBalanceWallet, t("tab_wallet"), m.tab == Tab.Wallet) { m.tab = Tab.Wallet }
            NavItem(Icons.Filled.ReceiptLong, t("tab_activity"), m.tab == Tab.Activity) { m.tab = Tab.Activity }
            NavItem(Icons.Filled.Settings, t("tab_settings"), m.tab == Tab.Settings) { m.tab = Tab.Settings }
        }
    }
    if (switcher) WalletSwitcher(m) { switcher = false }
    m.openTx?.let { TxDetail(m, it) { m.openTx = null } }
    BioOfferDialog(m)
}

@Composable
private fun RowScope.NavItem(icon: ImageVector, label: String, sel: Boolean, onClick: () -> Unit) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (sel) C.emerald.copy(alpha = 0.16f) else Color.Transparent)
        .clickable(onClick = onClick).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (sel) C.emeraldSoft else C.muted)
        Text(label, color = if (sel) C.emeraldSoft else C.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Pill(text: String, color: Color) {
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.12f)).border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
}

@Composable
private fun BioOfferDialog(m: AppModel) {
    if (!m.offerBio) return
    AlertDialog(onDismissRequest = { m.offerBio = false }, title = { Text(t("bio_offer_title")) }, text = { Text(t("bio_offer")) },
        confirmButton = { TextButton({ m.offerBio = false; m.pinReset++; m.route = Route.PinForBio }) { Text(t("bio_yes")) } },
        dismissButton = { TextButton({ m.offerBio = false }) { Text(t("bio_no")) } })
}

// ================================================================= Wallet tab
@Composable
fun WalletTab(m: AppModel) {
    val w = m.active ?: return
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var tokenSheet by remember { mutableStateOf<com.tguard.wallet.core.Token?>(null) }
    var p2p by remember { mutableStateOf(false) }
    val p = m.price?.usd
    val usdt = m.usdtBalance(); val trx = m.trxBalance()
    TabColumn {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0E3B2E), Color(0xFF0B1A2E)))).border(1.dp, C.emerald.copy(alpha = 0.3f), RoundedCornerShape(26.dp)).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("usdt_total"), color = C.emeraldSoft, fontSize = 13.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = { m.hidden = !m.hidden }) { Icon(if (m.hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, t("hide"), tint = C.gold) }
                IconButton(onClick = { scope.launch { m.refreshAll() } }, enabled = !m.refreshing) {
                    if (m.refreshing) CircularProgressIndicator(Modifier.size(18.dp), color = C.emerald, strokeWidth = 2.dp) else Icon(Icons.Filled.Refresh, t("refresh"), tint = C.emeraldSoft)
                }
            }
            Ltr {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(m.mask(usdt.fmt(2)), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                    Text("  USDT", color = C.emeraldSoft, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            if (m.netError) Text(t("net_err"), color = C.gold, fontSize = 12.sp)
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("trx_gas"), color = C.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Ltr { Text(m.mask(trx.fmt(2)) + " TRX", color = C.gold, fontWeight = FontWeight.ExtraBold) }
            }
            Spacer(Modifier.height(10.dp))
            val r = m.resources
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ResBar("Bandwidth", r?.bwFree ?: 0, r?.bwLimit ?: 0, Modifier.weight(1f))
                ResBar("Energy", r?.energyFree ?: 0, r?.energyLimit ?: 0, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x55000000)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("your_address"), color = C.muted, fontSize = 12.sp)
                Ltr { Text(short(w.address), color = C.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), textAlign = TextAlign.Center) }
                Text(if (copied) t("copied") else t("copy"), color = C.emeraldSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(C.emerald.copy(alpha = 0.15f)).clickable { clip.setText(AnnotatedString(w.address)); copied = true }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(Icons.Filled.Send, t("send"), true, Modifier.weight(1f)) { m.openSend(true) }
            ActionTile(Icons.Filled.Download, t("receive"), false, Modifier.weight(1f)) { m.route = Route.Receive }
            ActionTile(Icons.Filled.SwapHoriz, t("swap"), false, Modifier.weight(1f)) { m.openSwap() }
        }
        Spacer(Modifier.height(14.dp))
        Card {
            AssetRow("USDT", "Tether · TRC20", m.mask(usdt.fmt(2)), m.mask(usdt.toDouble().usd())) { m.openSend(true) }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            AssetRow("TRX", if (p != null) "TRON · ${"$"}${BigDecimal.valueOf(p).setScale(4, RoundingMode.HALF_UP)}" else "TRON",
                m.mask(trx.fmt(2)), if (p != null) m.mask((trx.toDouble() * p).usd()) else "—") { m.openSend(false) }
            CustomTokenRows(m) { tokenSheet = it }
        }
        P2PEntry(m) { p2p = true }
        Spacer(Modifier.height(10.dp))
    }
    tokenSheet?.let { tk -> TokenSheet(m, tk) { tokenSheet = null } }
    if (p2p) P2PSheet(m) { p2p = false }
    if (m.comingSoon) AlertDialog(onDismissRequest = { m.comingSoon = false }, text = { Text(t("coming_soon")) },
        confirmButton = { TextButton({ m.comingSoon = false }) { Text("OK") } })
}

@Composable
fun TabColumn(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScrollSafe().padding(horizontal = 16.dp, vertical = 6.dp), content = content)

@Composable
fun Modifier.verticalScrollSafe(): Modifier = this.then(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()))

@Composable
private fun ResBar(label: String, free: Long, limit: Long, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x55000000)).padding(10.dp)) {
        Text(label, color = C.muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
        Ltr { Text("$free / $limit", color = C.emeraldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { if (limit > 0) (free.toFloat() / limit).coerceIn(0f, 1f) else 0f }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = C.emerald, trackColor = C.cardHi)
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(22.dp))
        .background(if (primary) Brush.verticalGradient(listOf(C.emerald, C.emeraldDeep)) else Brush.verticalGradient(listOf(C.card, C.card)))
        .border(1.dp, if (primary) Color.Transparent else C.line, RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (primary) Color.White else C.gold)
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (primary) Color.White else C.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

// ================================================================= wallet switcher
@Composable
private fun WalletSwitcher(m: AppModel, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val d = m.data ?: return
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = close, containerColor = C.card) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
            Text(t("wallets"), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            d.wallets.forEach { w ->
                val sel = w.id == d.activeId
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(if (sel) C.emerald.copy(alpha = 0.14f) else C.cardHi)
                    .clickable { scope.launch { m.switchWallet(w.id) }; close() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.name, color = C.text, fontWeight = FontWeight.Bold)
                        Ltr { Text(short(w.address), color = C.muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                    }
                    if (sel) Icon(Icons.Filled.CheckCircle, null, tint = C.emerald)
                    else if (d.wallets.size > 1) IconButton(onClick = { confirmDelete = w.id }) { Icon(Icons.Filled.DeleteOutline, t("delete"), tint = C.muted) }
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(t("add_create")) { close(); m.startAddWallet(true) }
            Spacer(Modifier.height(8.dp))
            SecondaryButton(t("add_import")) { close(); m.startAddWallet(false) }
        }
    }
    confirmDelete?.let { id ->
        AlertDialog(onDismissRequest = { confirmDelete = null }, title = { Text(t("delete_wallet")) }, text = { Text(t("delete_wallet_msg")) },
            confirmButton = { TextButton({ scope.launch { m.deleteWallet(id) }; confirmDelete = null }) { Text(t("delete"), color = C.danger) } },
            dismissButton = { TextButton({ confirmDelete = null }) { Text(t("cancel")) } })
    }
}

// ================================================================= Activity tab
@Composable
fun ActivityTab(m: AppModel) {
    val w = m.active ?: return
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<Contact?>(null) }
    var addingContact by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(m.csv().toByteArray()) } } catch (_: Exception) {}
    }
    LaunchedEffect(w.id) { if (m.history.isEmpty()) m.loadHistory() }
    val pr = m.price
    TabColumn {
        Card {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(t("trx_price"), color = C.muted, fontSize = 13.sp)
                    Ltr { Text(pr?.let { "$" + BigDecimal.valueOf(it.usd).setScale(4, RoundingMode.HALF_UP) } ?: "—", color = C.gold, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold) }
                    pr?.let { val up = it.change24h >= 0
                        Ltr { Text((if (up) "+" else "") + "%.2f%%".format(Locale.US, it.change24h), color = if (up) C.emerald else C.danger, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(t("trx_value"), color = C.muted, fontSize = 13.sp)
                    Ltr { Text(m.mask(pr?.let { (m.trxBalance().toDouble() * it.usd).usd() } ?: "—"), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("24h High", pr?.let { "$" + BigDecimal.valueOf(it.high).setScale(4, RoundingMode.HALF_UP) } ?: "—", C.emerald, Modifier.weight(1f))
                Stat("24h Low", pr?.let { "$" + BigDecimal.valueOf(it.low).setScale(4, RoundingMode.HALF_UP) } ?: "—", C.danger, Modifier.weight(1f))
                Stat("24h Vol", pr?.let { "$" + BigDecimal.valueOf(it.volume / 1e6).setScale(1, RoundingMode.HALF_UP) + "M" } ?: "—", C.gold, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        // contacts
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = C.gold); Spacer(Modifier.width(6.dp))
                Text(t("contacts") + "  " + m.contacts.size, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text("+ " + t("add"), color = C.emeraldSoft, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(C.emerald.copy(alpha = 0.14f)).clickable { addingContact = true }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            if (m.contacts.isEmpty()) Text(t("no_contacts"), color = C.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            m.contacts.forEach { c ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(C.cardHi), contentAlignment = Alignment.Center) { Text(c.name.take(1).uppercase(), color = C.emeraldSoft, fontWeight = FontWeight.Bold) }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(c.name, color = C.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Ltr { Text(short(c.address), color = C.muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                    }
                    IconButton(onClick = { m.sendToContact(c) }) { Icon(Icons.Filled.Send, t("send"), tint = C.emeraldSoft) }
                    IconButton(onClick = { editing = c }) { Icon(Icons.Filled.Edit, null, tint = C.muted) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("history"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Text(t("export_csv"), color = C.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(C.gold.copy(alpha = 0.12f)).clickable { export.launch("TGuard-Transactions.csv") }.padding(horizontal = 10.dp, vertical = 6.dp))
            Spacer(Modifier.width(8.dp))
            if (m.historyLoading) CircularProgressIndicator(Modifier.size(20.dp), color = C.emerald, strokeWidth = 2.dp)
            else IconButton(onClick = { scope.launch { m.loadHistory() } }) { Icon(Icons.Filled.Refresh, t("refresh"), tint = C.emeraldSoft) }
        }
        val visible = m.history.filter { m.showDust || !it.dust }
        val dustCount = m.history.count { it.dust }
        if (!m.historyLoading && m.history.isEmpty()) Text(t("no_history"), color = C.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
        visible.forEach { x -> TxRow(m, x) }
        if (dustCount > 0) Text((if (m.showDust) t("hide_dust") else t("show_dust")).replace("{n}", "$dustCount"), color = C.muted, fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().clickable { m.showDust = !m.showDust }.padding(vertical = 12.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
    }
    if (addingContact) ContactDialog(m, null) { addingContact = false }
    editing?.let { ContactDialog(m, it) { editing = null } }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.cardHi).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = C.muted, fontSize = 12.sp)
        Ltr { Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp) }
    }
}

private val df = SimpleDateFormat("d MMM · HH:mm", Locale.getDefault())

@Composable
private fun TxRow(m: AppModel, x: Tron.Tx) {
    val name = m.contacts.firstOrNull { it.address == x.peer }?.name
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(18.dp))
        .clickable { m.openTx = x }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background((if (x.incoming) C.emerald else C.danger).copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(if (x.incoming) Icons.Filled.SouthWest else Icons.Filled.NorthEast, null, tint = if (x.incoming) C.emerald else C.danger)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text((if (x.incoming) t("received") else t("sent")) + " " + x.token, color = C.text, fontWeight = FontWeight.Bold)
                if (!x.ok) { Spacer(Modifier.width(6.dp)); Pill(t("failed"), C.danger) }
                if (x.dust) { Spacer(Modifier.width(6.dp)); Pill(t("suspicious"), C.gold) }
            }
            Text(df.format(Date(x.ts)) + " · " + (name ?: short(x.peer)), color = C.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Ltr { Text(m.mask((if (x.incoming) "+" else "-") + x.amount.setScale(2, RoundingMode.DOWN).toPlainString()), color = if (x.incoming) C.emerald else C.text, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun TxDetail(m: AppModel, x: Tron.Tx, close: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var save by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = close, containerColor = C.card) { SheetWindowFix();
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
            Text((if (x.incoming) t("received") else t("sent")) + " " + x.token, color = C.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Ltr { Text((if (x.incoming) "+" else "-") + x.amount.stripTrailingZeros().toPlainString() + " " + x.token, color = if (x.incoming) C.emerald else C.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(8.dp))
            if (x.dust) { Warning(t("dust_warn")); Spacer(Modifier.height(8.dp)) }
            Line(t("date"), SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(x.ts)))
            Line(t("status"), if (x.ok) t("success") else t("failed"), color = if (x.ok) C.emerald else C.danger)
            Line(t("network"), if (x.token == "TRX") "TRON" else "TRON (TRC20)")
            x.feeTrx?.takeIf { it.signum() > 0 }?.let { Line(t("network_fee"), it.stripTrailingZeros().toPlainString() + " TRX") }
            CopyRow(if (x.incoming) t("from") else t("to"), x.peer) { clip.setText(AnnotatedString(x.peer)) }
            CopyRow(t("res_txid"), x.id) { clip.setText(AnnotatedString(x.id)) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(t("view_tronscan"), Modifier.weight(1f)) { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://tronscan.org/#/transaction/${x.id}"))) }
                Row(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(C.gold, Color(0xFFF59E0B))))
                    .clickable { try { Receipt.share(ctx, x) } catch (_: Exception) { m.toast = t("rc_fail") } },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Filled.Share, null, tint = C.bg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("rc_share_btn"), color = C.bg, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (!x.dust && m.contacts.none { it.address == x.peer }) { Spacer(Modifier.height(8.dp)); SecondaryButton(t("save_contact"), color = C.gold) { save = true } }
        }
    }
    if (save) ContactDialog(m, Contact("", x.peer)) { save = false }
}

@Composable
private fun CopyRow(label: String, value: String, onCopy: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.muted, fontSize = 13.sp)
            Ltr { Text(value, color = C.text, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
        }
        IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, t("copy"), tint = C.emeraldSoft) }
    }
}

@Composable
fun ContactDialog(m: AppModel, c: Contact?, close: () -> Unit) {
    val isEdit = c != null && c.name.isNotEmpty()
    var name by remember { mutableStateOf(c?.name ?: "") }
    var addr by remember { mutableStateOf(c?.address ?: "") }
    val valid = name.isNotBlank() && Tron.isValid(addr)
    AlertDialog(onDismissRequest = close, containerColor = C.card,
        title = { Text(if (isEdit) t("edit_contact") else t("add_contact")) },
        text = {
            Column {
                OutlinedTextField(name, { name = it.take(30) }, label = { Text(t("contact_name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Ltr { OutlinedTextField(addr, { addr = it.trim() }, label = { Text("T…") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp), isError = addr.isNotEmpty() && !Tron.isValid(addr)) }
            }
        },
        confirmButton = { TextButton({ m.saveContact(Contact(name.trim(), addr), c?.address); close() }, enabled = valid) { Text(t("save")) } },
        dismissButton = {
            Row {
                if (isEdit) TextButton({ m.deleteContact(c!!.address); close() }) { Text(t("delete"), color = C.danger) }
                TextButton(close) { Text(t("cancel")) }
            }
        })
}

// ================================================================= Settings tab
@Composable
fun SettingsTab(m: AppModel) {
    val w = m.active ?: return
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var askWipe by remember { mutableStateOf(false) }
    var askServer by remember { mutableStateOf(false) }
    var lockMenu by remember { mutableStateOf(false) }
    var notifNote by remember { mutableStateOf(false) }
    var askShots by remember { mutableStateOf(false) }
    val backedUp = m.data?.backupConfirmed?.contains(w.id) == true
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scope.launch { m.setNotifications(true) } else m.toast = t("notif_perm")
    }
    LaunchedEffect(Unit) { m.checkServer() }
    fun lockLabel(ms: Long) = when (ms) { 10_000L -> t("al_0"); 30_000L -> t("al_30s"); 60_000L -> t("al_1"); 120_000L -> t("al_2"); 300_000L -> t("al_5"); else -> t("al_15") }

    TabColumn {
        // ---- notifications
        if (Push.available()) {
            Card {
                Text(t("notif_section"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                SettingSwitch(t("notif"), if (m.notifOn) t("notif_on") else t("notif_hint"), m.notifOn, busy = m.notifBusy) { on ->
                    if (on) notifNote = true else scope.launch { m.setNotifications(false) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        // ---- security preferences
        Card {
            Text(t("security_prefs"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(t("change_pin"), color = C.text, fontWeight = FontWeight.Bold); Text(t("change_pin_hint"), color = C.muted, fontSize = 12.sp) }
                Text(t("change"), color = C.gold, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(C.gold.copy(alpha = 0.12f)).clickable { m.startChangePin() }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(t("autolock"), color = C.text, fontWeight = FontWeight.Bold); Text(t("autolock_hint"), color = C.muted, fontSize = 12.sp) }
                BrandChip(lockLabel(m.autoLockMs), Icons.Filled.Timer) { lockMenu = true }
            }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            SettingSwitch(t("hide_on_open"), t("hide_on_open_hint"), m.hideOnOpen) { m.changeHideOnOpen(it) }
            HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
            SettingSwitch(t("shots_block"), t("shots_block_hint"), m.blockScreens) { on -> if (on) m.enableScreenBlock() else askShots = true }
            if (m.bio.available() || m.bioOn) {
                HorizontalDivider(color = C.line, modifier = Modifier.padding(vertical = 8.dp))
                SettingSwitch(t("bio_setting"), t("bio_hint"), m.bioOn) { on -> if (on) { m.message = null; m.pinReset++; m.route = Route.PinForBio } else { m.bio.disable(); m.bioOn = false } }
            }
        }
        Spacer(Modifier.height(12.dp))
        // ---- security check
        Card {
            Text(t("security_check"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            StatusLine(true, t("chk_pin"))
            StatusLine(true, t("chk_keystore"))
            StatusLine(m.autoLockMs <= 300_000L, if (m.autoLockMs <= 300_000L) t("chk_autolock_ok") else t("chk_autolock_long"))
            StatusLine(backedUp, if (backedUp) t("backup_ok") else t("backup_warn"))
            StatusLine(m.notifOn, if (m.notifOn) t("chk_notif_on") else t("chk_notif_off"))
            StatusLine(m.bioOn, if (m.bioOn) t("chk_bio_on") else t("chk_bio_off"))
            StatusLine(m.blockScreens, if (m.blockScreens) t("chk_shots_on") else t("chk_shots_off"))
            StatusLine(m.engineOk, if (m.engineOk) t("engine_ok") else t("engine_missing"))
            if (!backedUp) { Spacer(Modifier.height(10.dp)); Warning(t("backup_nag")); Spacer(Modifier.height(8.dp)); SecondaryButton(t("backup_confirm_btn"), color = C.gold) { m.startBackup() } }
        }
        Spacer(Modifier.height(12.dp))
        // ---- backup entry
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(24.dp)).clickable { m.startBackup() }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(C.gold.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Lock, null, tint = C.gold) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(if (w.kind == com.tguard.wallet.core.WalletKind.MNEMONIC) t("backup_title") else t("key_title"), color = C.text, fontWeight = FontWeight.ExtraBold)
                Text(t("backup_hint"), color = C.muted, fontSize = 12.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = C.gold)
        }
        Spacer(Modifier.height(12.dp))
        // ---- help & support
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(24.dp)).clickable { m.route = Route.Help }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(C.emerald.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.SupportAgent, null, tint = C.emeraldSoft) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(t("help_row"), color = C.text, fontWeight = FontWeight.ExtraBold)
                Text(t("help_row_hint"), color = C.muted, fontSize = 12.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = C.gold)
        }
        Spacer(Modifier.height(12.dp))
        // ---- wallet & network info
        Card {
            Text(t("info_title"), color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Line(t("info_tokens"), "USDT, TRX, TRC20", color = C.emeraldSoft)
            Line(t("info_server"), when (m.serverStatus) { null -> "…"; "ok" -> t("server_ok"); else -> m.serverStatus!! }, color = if (m.serverStatus == "ok") C.emeraldSoft else C.danger)
            Row(Modifier.fillMaxWidth().clickable { m.route = Route.Privacy }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("info_privacy"), color = C.muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(t("view"), color = C.emeraldSoft, fontWeight = FontWeight.Bold)
            }
            Line(t("info_version"), "T-Guard " + com.tguard.wallet.BuildConfig.VERSION_NAME)
        }
        Spacer(Modifier.height(12.dp))
        if (Push.available()) {
            Text(t("server_delete"), color = C.text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.card).border(1.dp, C.line, RoundedCornerShape(18.dp)).clickable { askServer = true }.padding(14.dp))
            Spacer(Modifier.height(10.dp))
        }
        Text(t("wipe"), color = C.danger, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, C.danger.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).clickable { askWipe = true }.padding(14.dp))
        Spacer(Modifier.height(10.dp))
        if (com.tguard.wallet.BuildConfig.ALLOW_SCREENSHOTS) Warning(t("phase_note"), C.emeraldSoft)
        Spacer(Modifier.height(10.dp))
    }
    if (lockMenu) ChoiceSheet(t("autolock"), m.autoLockOptions.map { Choice(it, lockLabel(it), hint = if (it == 120_000L) t("recommended") else null) }, m.autoLockMs,
        icon = Icons.Filled.Timer, onPick = { m.changeAutoLock(it) }, onClose = { lockMenu = false })
    if (notifNote) AlertDialog(onDismissRequest = { notifNote = false }, title = { Text(t("notif")) }, text = { Text(t("notif_moved")) },
        confirmButton = { TextButton({
            notifNote = false
            if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else scope.launch { m.setNotifications(true) }
        }) { Text(t("enable")) } },
        dismissButton = { TextButton({ notifNote = false }) { Text(t("cancel")) } })
    if (askShots) AlertDialog(onDismissRequest = { askShots = false }, containerColor = C.card, title = { Text(t("shots_off_title")) }, text = { Text(t("shots_off_msg")) },
        confirmButton = { TextButton({ askShots = false; m.askAllowScreenshots() }) { Text(t("continue"), color = C.gold) } },
        dismissButton = { TextButton({ askShots = false }) { Text(t("cancel")) } })
    if (askServer) AlertDialog(onDismissRequest = { askServer = false }, title = { Text(t("server_delete")) }, text = { Text(t("server_delete_msg")) },
        confirmButton = { TextButton({ askServer = false; scope.launch { m.deleteServerData() } }) { Text(t("delete"), color = C.danger) } },
        dismissButton = { TextButton({ askServer = false }) { Text(t("cancel")) } })
    if (askWipe) AlertDialog(onDismissRequest = { askWipe = false }, title = { Text(t("wipe")) }, text = { Text(t("wipe_confirm")) },
        confirmButton = { TextButton({ askWipe = false; m.wipe() }) { Text(t("wipe_yes"), color = C.danger) } },
        dismissButton = { TextButton({ askWipe = false }) { Text(t("cancel")) } })
}

@Composable
fun SettingSwitch(title: String, hint: String?, on: Boolean, busy: Boolean = false, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.text, fontWeight = FontWeight.Bold)
            if (hint != null) Text(hint, color = C.muted, fontSize = 12.sp)
        }
        // thumb on the right when ON, like the first version of the app
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = C.emerald, strokeWidth = 2.dp)
        else Ltr { Switch(on, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = C.emerald)) }
    }
}
