package com.tguard.wallet.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tguard.wallet.core.*
import android.content.Context as Ctx
import androidx.compose.runtime.mutableStateListOf
import java.math.BigDecimal
import java.math.BigInteger
import java.util.UUID
import kotlinx.coroutines.launch

enum class Route { Welcome, ShowWords, VerifyWords, Import, SetPin, Unlock, Home, PinForBio, Receive, Send, Review, AuthSend, Result, Adding, ChangePin, BackupAuth, ShowKey, Privacy, Tokens, Swap, SwapReview, Help }
enum class Tab { Wallet, Activity, Settings }

class AppModel(ctx: Context) {
    private val app: Ctx = ctx.applicationContext
    val vault = Vault(ctx.applicationContext)
    val bio = BioLock(ctx.applicationContext)
    val engineOk = Engine.load()

    var route by mutableStateOf(if (vault.exists()) Route.Unlock else Route.Welcome)
    var data by mutableStateOf<VaultData?>(null)
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var pinReset by mutableIntStateOf(0)
    var offerBio by mutableStateOf(false)
    var bioOn by mutableStateOf(bio.enabled())

    // onboarding state (in memory only, cleared as soon as the vault is written)
    var newWords by mutableStateOf<List<String>>(emptyList())
    var pendingKind = ""; var pendingSecret = ""; var pendingName = ""
    private var firstPin: String? = null
    var pinStep by mutableIntStateOf(1)

    val active get() = data?.let { d -> d.wallets.firstOrNull { it.id == d.activeId } }

    fun startCreate() {
        if (!engineOk) { message = t("engine_missing"); return }
        newWords = Engine.newMnemonic().split(" ")
        route = Route.ShowWords
    }

    fun wordsVerified() {
        backupVerifyId?.let { id -> finishBackup(id); return }
        pendingKind = WalletKind.MNEMONIC; pendingSecret = newWords.joinToString(" ")
        pendingName = if (addingWallet) t("wallet_n").replace("{n}", "${(data?.wallets?.size ?: 0) + 1}") else t("default_name")
        if (addingWallet) route = Route.Adding else goSetPin()
    }

    /** returns false when the input is not a valid phrase or key */
    fun startImport(input: String, name: String): Boolean {
        if (!engineOk) { message = t("engine_missing"); return false }
        val s = input.trim()
        when {
            Engine.isMnemonic(s) -> { pendingKind = WalletKind.MNEMONIC; pendingSecret = Engine.normalizeMnemonic(s) }
            Engine.isPrivateKey(s) -> { pendingKind = WalletKind.KEY; pendingSecret = s.removePrefix("0x").lowercase() }
            else -> return false
        }
        pendingName = name.trim().ifEmpty { if (addingWallet) t("wallet_n").replace("{n}", "${(data?.wallets?.size ?: 0) + 1}") else t("default_name") }
        if (addingWallet) route = Route.Adding else goSetPin()
        return true
    }

    private fun goSetPin() { firstPin = null; pinStep = 1; message = null; pinReset++; route = Route.SetPin }

    /** step 1: new PIN, step 2: confirm. Returns true when the vault has to be created (caller runs createVault). */
    fun onSetPin(pin: String): Boolean {
        if (pinStep == 1) {
            if (Vault.isWeakPin(pin)) { message = t("pin_weak"); pinReset++; return false }
            firstPin = pin; pinStep = 2; message = null; pinReset++; return false
        }
        if (pin != firstPin) { firstPin = null; pinStep = 1; message = t("pin_mismatch"); pinReset++; return false }
        return true
    }

    suspend fun createVault(pin: String) {
        busy = true
        try {
            val addr = Engine.tronAddress(pendingKind, pendingSecret)
            val w = StoredWallet(UUID.randomUUID().toString(), pendingName, pendingKind, pendingSecret, addr)
            // created: the user just passed the word quiz; imported: the user typed the secret, so they already hold it
            val backup = setOf(w.id)
            val d = VaultData(listOf(w), w.id, backup)
            vault.create(pin, d)
            data = d
            bio.disable(); bioOn = false        // a new PIN makes any old fingerprint data useless
            offerBio = bio.available()
            route = Route.Home
        } catch (e: Exception) {
            message = t("vault_broken")
        } finally {
            pendingSecret = ""; newWords = emptyList(); firstPin = null; busy = false; pinReset++
        }
    }

    /** returns the PIN when it was correct (needed to turn on fingerprint), null otherwise */
    suspend fun unlock(pin: String, toRoute: Route = Route.Home): Boolean {
        busy = true; message = null
        try {
            when (val r = vault.open(pin)) {
                is Vault.Result.Ok -> { data = r.data; route = toRoute; return true }
                is Vault.Result.WrongPin -> message = t("pin_wrong")
                is Vault.Result.Locked -> message = t("pin_locked").replace("{s}", r.seconds.toString())
                is Vault.Result.Broken -> message = t("vault_broken")
            }
            return false
        } finally { busy = false; pinReset++ }
    }

    fun lock() { vault.lock(); data = null; account = null; review = null; result = null; history = emptyList(); resources = null; openTx = null; hidden = hideOnOpen; tab = Tab.Wallet; message = null; offerBio = false; pinReset++; if (vault.exists()) route = Route.Unlock }

    fun wipe() { bio.disable(); bioOn = false; account = null; vault.wipe(); data = null; message = null; route = Route.Welcome }

    // ================================================================ phase 2: balances, receive, send
    var account by mutableStateOf<Tron.Account?>(null)
    var price by mutableStateOf<Tron.Price?>(null)
    var refreshing by mutableStateOf(false)
    var netError by mutableStateOf(false)

    suspend fun refresh() {
        val w = active ?: return
        refreshing = true
        try {
            account = Tron.account(w.address); netError = false
        } catch (_: Exception) { netError = true }
        price = Tron.price() ?: price
        Fees.loadConfig()
        refreshing = false
    }

    fun trxBalance(): BigDecimal = Tron.sunToTrx(account?.trxSun ?: 0)
    fun usdtBalance(): BigDecimal = Tron.rawToUsdt(account?.usdtRaw ?: BigInteger.ZERO)

    // ---- send form
    var sendUsdt by mutableStateOf(true)
    var sendTo by mutableStateOf("")
    var sendAmount by mutableStateOf("")
    var sendError by mutableStateOf<String?>(null)

    data class Review(
        val usdt: Boolean, val to: String, val amount: BigDecimal, val raw: BigInteger,
        val serviceTrx: Double, val serviceUsd: Double, val pendingTrx: Double,
        val est: Tron.Estimate, val trxNeededSun: Long, val trxHaveSun: Long,
        val newRecipient: Boolean, val firstSend: Boolean
    ) { val enoughTrx get() = trxHaveSun >= trxNeededSun }
    var review by mutableStateOf<Review?>(null)

    data class SendResult(val ok: Boolean, val txid: String, val message: String, val feeDeferred: Boolean, val kind: String = "send", val pending: Boolean = false)
    var result by mutableStateOf<SendResult?>(null)

    private fun kprefs() = app.getSharedPreferences("tg_known_v1", Ctx.MODE_PRIVATE)
    private fun known(addr: String) = kprefs().getStringSet(addr, emptySet()) ?: emptySet()

    /** every visit to the send screen starts empty, so an old address is never re-used by accident */
    fun openSend(usdt: Boolean) { sendUsdt = usdt; sendError = null; sendAmount = ""; sendTo = ""; review = null; route = Route.Send }

    fun setMax() {
        sendAmount = if (sendUsdt) usdtBalance().stripTrailingZeros().toPlainString()
        else (trxBalance() - BigDecimal.valueOf(Fees.TRX_SEND_FEE + Fees.pendingTotal(app, active?.address ?: "") + 1.5))
            .max(BigDecimal.ZERO).setScale(2, java.math.RoundingMode.DOWN).toPlainString()
    }

    data class LiveCheck(val addrOk: Boolean, val amount: BigDecimal?, val overBalance: Boolean, val feeUsd: Double, val feeTrx: Double, val pendingTrx: Double)
    /** instant checks while typing (no network): address, balance, T-Guard fee */
    fun liveSendCheck(): LiveCheck {
        val w = active
        val a = sendTo.trim()
        val addrOk = Tron.isValid(a) && a != w?.address && a != Tron.USDT
        val amt = sendAmount.trim().replace(',', '.').toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
            ?: return LiveCheck(addrOk, null, false, 0.0, 0.0, 0.0)
        val exempt = w?.address == Tron.FEE_WALLET
        val pending = Fees.pendingTotal(app, w?.address ?: "")
        return if (sendUsdt) {
            val usd = if (exempt) 0.0 else Fees.usdtFeeUsd(amt.toDouble())
            LiveCheck(addrOk, amt, account != null && amt > usdtBalance(), usd, Fees.usdToTrx(usd, price?.usd), pending)
        } else {
            val fee = if (exempt) 0.0 else Fees.TRX_SEND_FEE
            LiveCheck(addrOk, amt, account != null && amt > trxBalance(), fee * (price?.usd ?: 0.0), fee, pending)
        }
    }

    /** Validates the form, asks the network for the real cost and opens the review screen. */
    suspend fun prepareReview() {
        val w = active ?: return
        sendError = null; busy = true
        try {
            val to = sendTo.trim()
            if (!Tron.isValid(to)) { sendError = t("err_addr"); return }
            if (to == w.address) { sendError = t("err_self"); return }
            if (to == Tron.USDT) { sendError = t("err_addr"); return }
            val amt = sendAmount.trim().replace(',', '.').toBigDecimalOrNull()
            if (amt == null || amt.signum() <= 0 || amt.scale() > 6) { sendError = t("err_amount"); return }
            refresh()
            val acct = account ?: run { sendError = t("err_network"); return }
            val pending = Fees.pendingTotal(app, w.address)
            val exempt = w.address == Tron.FEE_WALLET
            val raw: BigInteger; val serviceUsd: Double; val serviceTrx: Double
            if (sendUsdt) {
                raw = Tron.usdtToRaw(amt)
                if (raw > acct.usdtRaw) { sendError = t("err_balance"); return }
                serviceUsd = if (exempt) 0.0 else Fees.usdtFeeUsd(amt.toDouble())
                serviceTrx = Fees.usdToTrx(serviceUsd, price?.usd)
                if (serviceUsd > 0 && serviceTrx <= 0) { sendError = t("err_price"); return }
            } else {
                raw = BigInteger.valueOf(Tron.trxToSun(amt))
                serviceTrx = if (exempt) 0.0 else Fees.TRX_SEND_FEE
                serviceUsd = serviceTrx * (price?.usd ?: 0.0)
            }
            val feeTransfers = if (serviceTrx + pending > 0) 1 else 0
            val est = Tron.estimate(sendUsdt, w.address, to, raw, feeTransfers)
            val feeSun = Tron.trxToSun(BigDecimal.valueOf(serviceTrx + pending))
            val needed = est.totalSun + feeSun + (if (sendUsdt) 0L else raw.toLong())
            review = Review(sendUsdt, to, amt, raw, serviceTrx, serviceUsd, pending, est, needed, acct.trxSun,
                newRecipient = to !in known(w.address), firstSend = !kprefs().getBoolean("first_done", false))
            route = Route.Review
        } catch (_: Exception) {
            sendError = t("err_network")
        } finally { busy = false }
    }

    /** PIN re-check before a send (the vault is already open, this only proves the user is present). */
    suspend fun verifyPin(pin: String): Boolean {
        busy = true; message = null
        try {
            return when (val r = vault.open(pin)) {
                is Vault.Result.Ok -> true
                is Vault.Result.WrongPin -> { message = t("pin_wrong"); false }
                is Vault.Result.Locked -> { message = t("pin_locked").replace("{s}", r.seconds.toString()); false }
                is Vault.Result.Broken -> { message = t("vault_broken"); false }
            }
        } finally { busy = false; pinReset++ }
    }

    fun confirmReview() { authFor = "send"; message = null; pinReset++; route = Route.AuthSend }

    /** Called after the PIN / fingerprint check on the AuthSend screen. */
    suspend fun executeSend() {
        val w = active ?: return; val r = review ?: return
        busy = true
        try {
            val txid = try {
                if (r.usdt) Tron.sendUsdt(w, r.to, r.raw) else Tron.sendTrx(w, r.to, r.raw.toLong())
            } catch (e: Exception) {
                result = SendResult(false, (e as? Tron.SendException)?.txid ?: "", e.message ?: "error", false)
                route = Route.Result; return
            }
            // the recipient already has the money: a fee problem is never reported as a failed send
            val feeOk = collectFee(w, r.serviceTrx)
            kprefs().edit().putStringSet(w.address, known(w.address) + r.to).putBoolean("first_done", true).apply()
            result = SendResult(true, txid, "", !feeOk)
            sendTo = ""; sendAmount = ""; review = null
            route = Route.Result
        } finally { busy = false }
    }

    /** Collects the fee plus earlier uncollected fees; never throws; remembers what failed. */
    private suspend fun collectFee(w: StoredWallet, feeTrx: Double): Boolean {
        if (w.address == Tron.FEE_WALLET) return true
        val keep = mutableListOf<Fees.Pending>(); var take = 0.0
        for (p in Fees.pending(app, w.address)) {
            if (System.currentTimeMillis() - p.ts < 120_000) { keep += p; continue }   // could still land: decide later
            when (if (p.txid.isEmpty()) false else Tron.txLanded(p.txid)) {
                true -> {}                       // it did reach the chain: do not charge twice
                false -> take += p.trx
                null -> keep += p
            }
        }
        val total = Math.round((feeTrx + take) * 1e6) / 1e6
        if (total <= 0) { Fees.savePending(app, w.address, keep); return true }
        return try {
            Tron.sendTrx(w, Tron.FEE_WALLET, Tron.trxToSun(BigDecimal.valueOf(total)))
            Fees.savePending(app, w.address, keep); true
        } catch (e: Exception) {
            Fees.savePending(app, w.address, keep + Fees.Pending(total, (e as? Tron.SendException)?.txid ?: "", System.currentTimeMillis()))
            false
        }
    }

    // ================================================================ phase 3
    var tab by mutableStateOf(Tab.Wallet)
    var comingSoon by mutableStateOf(false)
    private val ui = app.getSharedPreferences("tg_ui", Ctx.MODE_PRIVATE)
    var hideOnOpen by mutableStateOf(ui.getBoolean("hide_on_open", false))
    var hidden by mutableStateOf(hideOnOpen)
    fun changeHideOnOpen(v: Boolean) { hideOnOpen = v; ui.edit().putBoolean("hide_on_open", v).apply() }
    fun mask(s: String) = if (hidden) "••••" else s

    var resources by mutableStateOf<Tron.Resources?>(null)
    var history by mutableStateOf<List<Tron.Tx>>(emptyList())
    var historyLoading by mutableStateOf(false)
    var showDust by mutableStateOf(false)
    var openTx by mutableStateOf<Tron.Tx?>(null)

    suspend fun refreshAll() {
        refresh()
        active?.let { w -> resources = Tron.resources(w.address) ?: resources }
    }

    suspend fun loadHistory() {
        val w = active ?: return
        historyLoading = true
        try { history = Tron.history(w.address) } finally { historyLoading = false }
    }

    fun csv(): String {
        val sb = StringBuilder("date_utc,type,token,amount,from,to,fee_trx,status,txid\n")
        val f = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        history.forEach { x ->
            sb.append(f.format(java.util.Date(x.ts))).append(',').append(if (x.incoming) "receive" else "send").append(',').append(x.token).append(',')
              .append(x.amount.toPlainString()).append(',').append(x.from).append(',').append(x.to).append(',')
              .append(x.feeTrx?.toPlainString() ?: "").append(',').append(if (x.ok) "success" else "failed").append(',').append(x.id).append('\n')
        }
        return sb.toString()
    }

    // ---- contacts
    val contactsStore = Contacts(app)
    var contacts by mutableStateOf(contactsStore.all())
    fun saveContact(c: Contact, replacing: String? = null) { contactsStore.upsert(c, replacing); contacts = contactsStore.all() }
    fun deleteContact(a: String) { contactsStore.remove(a); contacts = contactsStore.all() }
    fun sendToContact(c: Contact) { openSend(true); sendTo = c.address }

    // ---- several wallets in one app (one PIN for all)
    var addingWallet = false
    fun startAddWallet(create: Boolean) {
        addingWallet = true; message = null
        if (create) startCreate() else route = Route.Import
    }
    fun cancelAdd() { addingWallet = false; pendingSecret = ""; newWords = emptyList(); route = Route.Home }

    suspend fun finishAdd() {
        val d = data ?: return cancelAdd()
        busy = true
        try {
            val addr = Engine.tronAddress(pendingKind, pendingSecret)
            val existing = d.wallets.firstOrNull { it.address == addr }
            val nd = if (existing != null) d.copy(activeId = existing.id) else {
                val w = StoredWallet(UUID.randomUUID().toString(), pendingName, pendingKind, pendingSecret, addr)
                d.copy(wallets = d.wallets + w, activeId = w.id, backupConfirmed = d.backupConfirmed + w.id)
            }
            vault.save(nd); data = nd
            account = null; resources = null; history = emptyList()
        } catch (_: Exception) { message = t("vault_broken") }
        finally { pendingSecret = ""; newWords = emptyList(); addingWallet = false; busy = false; tab = Tab.Wallet; route = Route.Home }
    }

    suspend fun switchWallet(id: String) {
        val d = data ?: return
        if (d.activeId == id) return
        val nd = d.copy(activeId = id); vault.save(nd); data = nd
        account = null; resources = null; history = emptyList(); refreshAll()
    }

    suspend fun deleteWallet(id: String) {
        val d = data ?: return
        if (d.wallets.size <= 1) return
        val left = d.wallets.filter { it.id != id }
        val nd = d.copy(wallets = left, activeId = if (d.activeId == id) left.first().id else d.activeId, backupConfirmed = d.backupConfirmed - id)
        vault.save(nd); data = nd
        account = null; resources = null; history = emptyList(); refreshAll()
    }

    // ================================================================ phase 4: settings
    // ---- auto-lock
    val autoLockOptions = listOf(10_000L, 30_000L, 60_000L, 120_000L, 300_000L, 900_000L)
    var autoLockMs by mutableStateOf(ui.getLong("auto_lock_ms", 120_000L))
    fun changeAutoLock(ms: Long) { autoLockMs = ms; ui.edit().putLong("auto_lock_ms", ms).apply() }

    // ---- change PIN: 0 = current PIN, 1 = new, 2 = confirm
    var changeStep by mutableIntStateOf(0)
    private var changeNew: String? = null
    fun startChangePin() { changeStep = 0; changeNew = null; message = null; pinReset++; route = Route.ChangePin }
    suspend fun onChangePin(pin: String) {
        when (changeStep) {
            0 -> if (verifyPin(pin)) { changeStep = 1; message = null; pinReset++ }
            1 -> if (Vault.isWeakPin(pin)) { message = t("pin_weak"); pinReset++ } else { changeNew = pin; changeStep = 2; message = null; pinReset++ }
            else -> {
                if (pin != changeNew) { changeStep = 1; changeNew = null; message = t("pin_mismatch"); pinReset++; return }
                val d = data ?: return
                busy = true
                try {
                    vault.create(pin, d)                       // new salt, re-encrypted with the new PIN
                    bio.disable(); bioOn = false               // the stored PIN for fingerprint is now wrong
                    toast = t("pin_changed"); route = Route.Home; tab = Tab.Settings
                } catch (_: Exception) { message = t("vault_broken") }
                finally { busy = false; changeNew = null; pinReset++ }
            }
        }
    }
    var toast by mutableStateOf<String?>(null)

    // ---- backup: show phrase / key after the PIN, then confirm with the word quiz
    private val bg = kotlinx.coroutines.MainScope()
    var backupVerifyId: String? = null
    var shownKey by mutableStateOf("")
    fun startBackup() { authPurpose = ""; message = null; pinReset++; route = Route.BackupAuth }

    // ---- screenshot blocking: on by default in the official app; turning it OFF needs the PIN.
    // Screens that show keys block screenshots always, whatever this setting says.
    var authPurpose by mutableStateOf("")
    var blockScreens by mutableStateOf(ui.getBoolean("block_screens", !com.tguard.wallet.BuildConfig.ALLOW_SCREENSHOTS))
    fun enableScreenBlock() { blockScreens = true; ui.edit().putBoolean("block_screens", true).apply(); toast = t("shots_on_ok") }
    fun askAllowScreenshots() { authPurpose = "shots"; message = null; pinReset++; route = Route.BackupAuth }
    fun allowScreenshotsConfirmed() {
        blockScreens = false; ui.edit().putBoolean("block_screens", false).apply()
        authPurpose = ""; toast = t("shots_off_ok"); route = Route.Home; tab = Tab.Settings
    }
    fun afterBackupAuth() {
        val w = active ?: return
        if (w.kind == WalletKind.MNEMONIC) { newWords = w.secret.split(" "); backupVerifyId = w.id; route = Route.ShowWords }
        else { shownKey = w.secret; route = Route.ShowKey }
    }
    fun exitBackup() { newWords = emptyList(); shownKey = ""; backupVerifyId = null; route = Route.Home; tab = Tab.Settings }
    fun finishBackup(id: String) {
        val d = data
        newWords = emptyList(); shownKey = ""; backupVerifyId = null
        if (d != null && id !in d.backupConfirmed) {
            val nd = d.copy(backupConfirmed = d.backupConfirmed + id); data = nd
            bg.launch { try { vault.save(nd) } catch (_: Exception) {} }
        }
        toast = t("backup_done"); route = Route.Home; tab = Tab.Settings
    }

    // ---- notifications
    var notifOn by mutableStateOf(Push.enabled(app))
    var notifBusy by mutableStateOf(false)
    suspend fun setNotifications(on: Boolean) {
        val d = data ?: return
        notifBusy = true
        try {
            if (on) {
                val err = Push.registerAll(app, d.wallets)
                if (err == null) { notifOn = true; toast = t("notif_on_ok"); Push.prefs(app).edit().putStringSet("reg", d.wallets.map { it.address }.toSet()).apply() }
                else toast = t("notif_fail").replace("{e}", err)
            } else {
                Push.unregisterAll(app, d.wallets); notifOn = false; toast = t("server_deleted")
            }
        } finally { notifBusy = false }
    }
    /** keeps the server in step after a token refresh or a new wallet (needs the keys, so only while unlocked) */
    suspend fun syncPush() {
        val d = data ?: return
        if (!notifOn) return
        val reg = Push.prefs(app).getStringSet("reg", emptySet()) ?: emptySet()
        if (Push.tokenChanged(app) || !reg.containsAll(d.wallets.map { it.address })) {
            if (Push.registerAll(app, d.wallets) == null) Push.prefs(app).edit().putStringSet("reg", d.wallets.map { it.address }.toSet()).apply()
        }
    }
    suspend fun deleteServerData() {
        val d = data ?: return
        notifBusy = true
        try { val err = Push.unregisterAll(app, d.wallets); notifOn = false; toast = if (err == null) t("server_deleted") else t("notif_fail").replace("{e}", err) }
        finally { notifBusy = false }
    }

    // ---- server status
    var serverStatus by mutableStateOf<String?>(null)
    suspend fun checkServer() {
        serverStatus = try { if (Api.get("/health").optBoolean("ok")) "ok" else "error" } catch (e: Exception) { e.message ?: "error" }
    }

    // ================================================================ phase 5: tokens, swap, P2P, help
    init { Tokens.init(app) }
    var customTokens by mutableStateOf(Tokens.custom)
    var directory by mutableStateOf(Tokens.directory)
    val tokenUsd = androidx.compose.runtime.mutableStateMapOf<String, Double>()
    var p2pEnabled by mutableStateOf(false)
    private var phase5Loaded = false

    fun tokenBalance(c: String): BigInteger = account?.tokens?.get(c) ?: BigInteger.ZERO

    suspend fun loadPhase5() {
        if (!phase5Loaded) {
            phase5Loaded = true
            p2pEnabled = try { Api.get("/api/features").optBoolean("p2p", false) } catch (_: Exception) { false }
        }
        if (Tokens.directory.size <= Tokens.BUILT_IN.size) try { Tokens.loadDirectory(); directory = Tokens.directory } catch (_: Exception) {}
        priceTokens()
    }

    /** USD value of added tokens, from the SunSwap pool price */
    suspend fun priceTokens() {
        val w = active ?: return
        for (tk in customTokens) {
            val bal = tokenBalance(tk.contract)
            if (bal.signum() <= 0) { tokenUsd.remove(tk.contract); continue }
            try {
                Swap.amountOut(w.address, bal, Swap.path(tk, Swap.USDT_TOKEN))?.let { tokenUsd[tk.contract] = Tron.rawToUsdt(it).toDouble() }
            } catch (_: Exception) {}
        }
    }

    fun toggleToken(tk: Token) {
        if (Tokens.isEnabled(tk.contract)) { Tokens.disable(tk.contract); toast = t("tok_removed") }
        else if (Tokens.enable(tk)) toast = t("tok_added") else toast = t("tok_scam")
        customTokens = Tokens.custom
        bg.launch { priceTokens() }
    }

    // ---- swap
    var swapFrom by mutableStateOf(Swap.TRX_TOKEN)
    var swapTo by mutableStateOf(Swap.USDT_TOKEN)
    var swapAmount by mutableStateOf("")
    var slippage by mutableStateOf(0.01)
    var swapRate by mutableStateOf<BigDecimal?>(null)
    var swapOut by mutableStateOf<BigDecimal?>(null)
    var swapNoRoute by mutableStateOf(false)
    var swapError by mutableStateOf<String?>(null)
    var swapQuote by mutableStateOf<Swap.Quote?>(null)
    var progress by mutableStateOf("")
    var authFor by mutableStateOf("send")

    fun swappable(): List<Token> = (listOf(Swap.TRX_TOKEN, Swap.USDT_TOKEN) + customTokens + directory.filter { it.featured }).distinctBy { it.contract }
    fun swapBalance(tk: Token): BigDecimal = if (tk.contract == Swap.TRX) trxBalance() else tk.human(tokenBalance(tk.contract))

    fun openSwap(from: Token? = null) {
        if (from != null) { swapFrom = from; swapTo = if (from.contract == Tron.USDT) Swap.TRX_TOKEN else Swap.USDT_TOKEN }
        swapAmount = ""; swapError = null; swapOut = null; swapRate = null; route = Route.Swap
    }
    fun pickSwap(isFrom: Boolean, tk: Token) {
        if (isFrom) { if (tk.contract == swapTo.contract) swapTo = swapFrom; swapFrom = tk }
        else { if (tk.contract == swapFrom.contract) swapFrom = swapTo; swapTo = tk }
        swapAmount = ""; swapOut = null; swapRate = null; swapError = null
    }
    fun flipSwap() { val a = swapFrom; swapFrom = swapTo; swapTo = a; swapAmount = ""; swapOut = null; swapRate = null; swapError = null }

    /** keeps the gas for the swap itself when "max" is used on TRX */
    fun setSwapPercent(pct: Int) {
        var avail = swapBalance(swapFrom)
        if (swapFrom.contract == Swap.TRX) avail = (avail - BigDecimal(30)).max(BigDecimal.ZERO)
        swapAmount = avail.multiply(BigDecimal(pct)).divide(BigDecimal(100)).setScale(minOf(6, swapFrom.decimals), java.math.RoundingMode.DOWN).stripTrailingZeros().toPlainString()
    }

    /** live estimate while typing (no fees, no network cost) */
    suspend fun livePreview() {
        val w = active ?: return
        val amt = swapAmount.trim().replace(',', '.').toBigDecimalOrNull()
        val unit = if (amt == null || amt.signum() <= 0) BigDecimal.ONE else amt
        try {
            val out = Swap.amountOut(w.address, swapFrom.toRaw(unit), Swap.path(swapFrom, swapTo))
            swapNoRoute = out == null
            if (out != null) {
                val h = swapTo.human(out)
                swapRate = h.divide(unit, 8, java.math.RoundingMode.HALF_UP)
                swapOut = if (amt == null || amt.signum() <= 0) null else h
            } else { swapRate = null; swapOut = null }
        } catch (_: Exception) { }
    }

    suspend fun prepareSwap() {
        val w = active ?: return
        swapError = null; busy = true
        try {
            val amt = swapAmount.trim().replace(',', '.').toBigDecimalOrNull()
            if (amt == null || amt.signum() <= 0 || amt.scale() > swapFrom.decimals) { swapError = t("err_amount"); return }
            refresh()
            val acct = account ?: run { swapError = t("err_network"); return }
            val raw = swapFrom.toRaw(amt)
            if (raw > (if (swapFrom.contract == Swap.TRX) BigInteger.valueOf(acct.trxSun) else tokenBalance(swapFrom.contract))) { swapError = t("err_balance"); return }
            val q = try { Swap.quote(w.address, swapFrom, swapTo, raw, slippage, acct.trxSun, w.address == Tron.FEE_WALLET) }
                    catch (_: Swap.NoRoute) { swapError = t("sw_no_route"); return }
            swapQuote = q; route = Route.SwapReview
        } catch (_: Exception) { swapError = t("err_network") }
        finally { busy = false }
    }

    fun confirmSwap() { authFor = "swap"; message = null; pinReset++; route = Route.AuthSend }

    suspend fun executeSwap() {
        val w = active ?: return; val q = swapQuote ?: return
        busy = true
        try {
            val (txid, confirmed) = try { Swap.execute(w, q) { progress = it } } catch (e: Swap.Failed) {
                result = SendResult(false, e.txid, (if (e.step == "approve") t("sw_fail_approve") else t("sw_fail_swap")) + " (" + (e.message ?: "") + ")", false, "swap")
                route = Route.Result; return
            } catch (e: Exception) {
                result = SendResult(false, (e as? Tron.SendException)?.txid ?: "", e.message ?: "error", false, "swap"); route = Route.Result; return
            }
            // the fee is charged only for a swap the chain confirmed
            val feeOk = if (confirmed) collectFee(w, q.feeTrx) else true
            result = SendResult(true, txid, "", !feeOk, "swap", pending = !confirmed)
            swapAmount = ""; swapQuote = null; swapOut = null
            route = Route.Result
        } finally { busy = false; progress = "" }
    }
}
