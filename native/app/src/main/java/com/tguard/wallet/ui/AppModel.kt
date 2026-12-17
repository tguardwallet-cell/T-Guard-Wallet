package com.tguard.wallet.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tguard.wallet.core.*
import java.util.UUID

enum class Route { Welcome, ShowWords, VerifyWords, Import, SetPin, Unlock, Home, PinForBio }

class AppModel(ctx: Context) {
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
        pendingKind = WalletKind.MNEMONIC; pendingSecret = newWords.joinToString(" "); pendingName = t("default_name")
        goSetPin()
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
        pendingName = name.trim().ifEmpty { t("default_name") }
        goSetPin(); return true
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

    fun lock() { vault.lock(); data = null; message = null; offerBio = false; pinReset++; if (vault.exists()) route = Route.Unlock }

    fun wipe() { bio.disable(); bioOn = false; vault.wipe(); data = null; message = null; route = Route.Welcome }
}
