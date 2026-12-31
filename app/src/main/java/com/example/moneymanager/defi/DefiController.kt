package com.example.moneymanager.defi


import com.example.moneymanager.tr
import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Status DeFi Wallet: jaringan terpilih, alamat per ekosistem (EVM / Solana / Kaspa / XRP Ledger),
 * saldo semua jaringan, harga Rupiah, dan riwayat kirim.
 */
@Stable
internal class DefiController(context: Context, private val scope: CoroutineScope, val uid: String) {
    private val appContext = context.applicationContext
    /** Perbarui alamat publik di akun (untuk dasbor web, mode pantau). Tidak pernah menyertakan kunci. */
    private fun syncPublic() = WalletAddressSync.push(appContext)
    init { DefiAccounts.claimLegacy(context, uid) }
    val vault = SecureVault(context, uid)
    val store = DefiStore(context, uid)
    var hasWallet by mutableStateOf(vault.hasWallet)
    /** Alamat EVM (sama untuk semua jaringan EVM). */
    var address by mutableStateOf(vault.address)
    var chain by mutableStateOf(Chains.byId(store.networkId))
        private set
    var kaspa by mutableStateOf(store.kaspaAddresses(vault.address))
    var kaspaBalances by mutableStateOf<Map<String, Long>>(emptyMap())
    var solAddress by mutableStateOf(store.solanaAddress(vault.address, vault.accountIndex))
    var xrpAddress by mutableStateOf(store.xrpAddress(vault.address, vault.accountIndex))
    var btcAddress by mutableStateOf(store.btcAddress(vault.address, vault.accountIndex))
    var trxAddress by mutableStateOf(store.trxAddress(vault.address, vault.accountIndex))
    val idrxBalances = mutableStateMapOf<String, BigInteger>()
    val balances = mutableStateMapOf<String, BigInteger>()
    val errors = mutableStateMapOf<String, String>()
    var tokens by mutableStateOf<List<SplToken>>(emptyList())
    /** Saldo USDT (TRC-20, 6 desimal) di alamat TRON; null = belum dimuat. */
    var usdtTrc20 by mutableStateOf<BigInteger?>(null)
    /** Saldo USDT (BEP-20, 18 desimal) di BNB Chain; null = belum dimuat. */
    var usdtBep20 by mutableStateOf<BigInteger?>(null)
    var loading by mutableStateOf(false)
    var prices by mutableStateOf<Map<String, Double>>(emptyMap())
    var history by mutableStateOf(store.history())
    var hideBalance by mutableStateOf(store.hideBalance)
    var showTestnets by mutableStateOf(store.showTestnets)
    var seedBackedUp by mutableStateOf(store.seedBackedUp(vault.address))
    var kaspaVerified by mutableStateOf(store.kaspaVerified(vault.address, kaspa?.primary))

    init { syncPublic() }

    fun markSeedBackedUp() { val o = address ?: return; store.setSeedBackedUp(o); seedBackedUp = true }
    fun markKaspaVerified() { val o = address ?: return; val p = kaspa?.primary ?: return; store.setKaspaVerified(o, p); kaspaVerified = true }

    // --- kompatibilitas halaman EVM/Kaspa yang sudah ada ---
    val network: EvmNetwork get() = chain.evm ?: EvmNetworks.all.first()
    val kaspaMode: Boolean get() = chain.kind == ChainKind.KASPA
    val rpc get() = EvmRpc(network)
    var balance: BigInteger?
        get() = balances[chain.id]
        set(v) { if (v == null) balances.remove(chain.id) else balances[chain.id] = v }
    val kaspaBalance: Long? get() = balances[KASPA_ID]?.toLong()
    val balanceError: String? get() = errors[chain.id]

    fun addressOf(ch: Chain): String? = when (ch.kind) {
        ChainKind.EVM -> address
        ChainKind.SOLANA -> solAddress
        ChainKind.KASPA -> kaspa?.primary
        ChainKind.XRPL -> xrpAddress
        ChainKind.BITCOIN -> btcAddress
        ChainKind.TRON -> trxAddress
    }

    val visibleChains: List<Chain> get() = Chains.all.filter { showTestnets || !it.isTestnet || it.id == chain.id }

    fun select(ch: Chain) {
        val changed = ch.id != chain.id
        chain = ch
        store.networkId = ch.id
        if (changed) tokens = emptyList()
        refresh()
    }

    fun selectNetwork(n: EvmNetwork) = select(Chains.byId(n.id))
    fun selectKaspa() = select(Chains.byId(KASPA_ID))

    fun toggleHide() { hideBalance = !hideBalance; store.hideBalance = hideBalance }
    fun toggleTestnets() { showTestnets = !showTestnets; store.showTestnets = showTestnets; if (showTestnets) refresh() }

    fun reloadWallet() {
        hasWallet = vault.hasWallet
        address = vault.address
        kaspa = store.kaspaAddresses(vault.address)
        solAddress = store.solanaAddress(vault.address, vault.accountIndex)
        xrpAddress = store.xrpAddress(vault.address, vault.accountIndex)
        btcAddress = store.btcAddress(vault.address, vault.accountIndex)
        trxAddress = store.trxAddress(vault.address, vault.accountIndex)
        balances.clear(); idrxBalances.clear(); errors.clear(); tokens = emptyList()
        kaspaBalances = emptyMap(); usdtBep20 = null
        history = store.history()
        seedBackedUp = store.seedBackedUp(vault.address)
        kaspaVerified = store.kaspaVerified(vault.address, kaspa?.primary)
        syncPublic()
    }

    fun saveKaspa(a: DefiStore.KaspaAddresses) {
        val owner = address ?: return
        store.saveKaspaAddresses(owner, a)
        kaspa = a
        kaspaVerified = store.kaspaVerified(owner, a.primary)
        syncPublic()
        refresh()
    }

    /** Membuat alamat Solana dari seed phrase (dipanggil tepat setelah autentikasi berhasil). */
    fun ensureSolanaAddress() {
        if (solAddress != null || !vault.hasWallet) return
        val owner = vault.address ?: return
        val idx = vault.accountIndex
        val addr = vault.withPhrase { SolanaWallet.address(it, idx) }
        store.saveSolanaAddress(owner, idx, addr)
        solAddress = addr
        syncPublic()
    }

    /** Membuat alamat XRP Ledger dari seed phrase (dipanggil tepat setelah autentikasi berhasil). */
    fun ensureXrpAddress() {
        if (xrpAddress != null || !vault.hasWallet) return
        val owner = vault.address ?: return
        val idx = vault.accountIndex
        val addr = vault.withPhrase { XrplWallet.address(it, idx) }
        store.saveXrpAddress(owner, idx, addr)
        xrpAddress = addr
    }

    /** Membuat alamat Bitcoin (BIP84) dari seed phrase, dalam jendela autentikasi. */
    fun ensureBtcAddress() {
        if (btcAddress != null || !vault.hasWallet) return
        val owner = vault.address ?: return
        val idx = vault.accountIndex
        val addr = vault.withPhrase { BtcWallet.address(it, idx) }
        store.saveBtcAddress(owner, idx, addr)
        btcAddress = addr
        syncPublic()
    }

    fun ensureTrxAddress() {
        if (trxAddress != null || !vault.hasWallet) return
        val owner = vault.address ?: return
        val idx = vault.accountIndex
        val addr = vault.withPhrase { TronWallet.address(it, idx) }
        store.saveTrxAddress(owner, idx, addr)
        trxAddress = addr
        syncPublic()
    }

    suspend fun refreshKaspaBalances(): Map<String, Long> {
        val k = kaspa ?: return emptyMap()
        val b = KaspaApi.balances(k.all)
        kaspaBalances = b
        balances[KASPA_ID] = BigInteger.valueOf(b.values.sum())
        return b
    }

    /** Saldo native (unit terkecil) satu jaringan; null bila alamatnya belum ada. */
    private suspend fun fetchBalance(ch: Chain): BigInteger? = when (ch.kind) {
        ChainKind.EVM -> address?.let { EvmRpc(ch.evm!!).balance(it) }
        ChainKind.SOLANA -> solAddress?.let { BigInteger.valueOf(SolanaApi(ch.sol!!).balance(it)) }
        ChainKind.KASPA -> if (kaspa == null) null else { refreshKaspaBalances(); balances[KASPA_ID] }
        ChainKind.XRPL -> xrpAddress?.let { BigInteger.valueOf(XrplApi.account(it).drops) }
        ChainKind.BITCOIN -> btcAddress?.let { BigInteger.valueOf(BtcApi.balance(it)) }
        ChainKind.TRON -> trxAddress?.let { BigInteger.valueOf(TronApi.balance(it)) }
    }

    /** Memuat saldo jaringan terpilih dulu, lalu semua jaringan lain (untuk portofolio & pemilih jaringan). */
    fun refresh() {
        if (address == null) return
        scope.launch {
            loading = true
            try {
                val selected = chain
                val owner = address
                loadOne(selected)
                if (owner != null && Idrx.on(selected.evm?.chainId) != null) {
                    val value = try { EvmRpc(requireNotNull(selected.evm)).idrxBalance(owner) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { null }
                    if (address == owner) {
                        if (value == null) idrxBalances.remove(selected.id) else idrxBalances[selected.id] = value
                    }
                }
                if (selected.kind == ChainKind.TRON) {
                    usdtTrc20 = try { trxAddress?.let { TronApi.trc20Balance(it) } } catch (_: Exception) { usdtTrc20 }
                }
                if (selected.id == "bsc") bscFunds()
                if (selected.kind == ChainKind.SOLANA) {
                    tokens = try { solAddress?.let { SolanaApi(selected.sol!!).tokens(it) } ?: emptyList() } catch (_: Exception) { emptyList() }
                }
            } finally { loading = false }
            coroutineScope {
                visibleChains.filter { it.id != chain.id }.map { ch -> async { loadOne(ch) } }.awaitAll()
            }
            val ids = Chains.all.mapNotNull { it.coingeckoId }.toSet()
            EvmRpc.idrPrices(ids).takeIf { it.isNotEmpty() }?.let { prices = it }
            pollPending()
        }
    }

    /** Saldo USDT dan BNB di BNB Chain untuk membayar tagihan DRACK Pay; null bila node tidak menjawab. */
    suspend fun bscFunds(): BscFunds? {
        val owner = address ?: return null
        val rpc = EvmRpc(EvmNetworks.byId("bsc"))
        return try {
            BscFunds(rpc.usdtBalance(owner), rpc.balance(owner)).also { usdtBep20 = it.usdt; balances["bsc"] = it.bnb }
        } catch (_: RpcException) { null }
    }

    private suspend fun loadOne(ch: Chain) {
        try {
            val b = fetchBalance(ch)
            if (b != null) balances[ch.id] = b
            errors.remove(ch.id)
        } catch (e: Exception) {
            // Gangguan jaringan apa pun tidak boleh menutup paksa aplikasi
            errors[ch.id] = e.message ?: tr("Gagal memuat saldo")
        }
    }

    private suspend fun pollPending() {
        for (tx in history.filter { it.status == "pending" }) {
            try {
                val ch = tx.chain ?: continue
                val st: Boolean? = when (ch.kind) {
                    ChainKind.KASPA -> KaspaApi.accepted(tx.hash)
                    ChainKind.SOLANA -> SolanaApi(ch.sol!!).status(tx.hash)
                    ChainKind.EVM -> EvmRpc(ch.evm!!).let { if (tx.idrx) it.idrxReceipt(tx) else it.receiptStatus(tx.hash) }
                    ChainKind.XRPL -> XrplApi.status(tx.hash)
                    ChainKind.BITCOIN -> BtcApi.confirmed(tx.hash)
                    ChainKind.TRON -> TronApi.confirmed(tx.hash)
                }
                if (st != null) store.setStatus(tx.hash, if (st) "success" else "failed")
            } catch (_: Exception) { }
        }
        history = store.history()
    }

    // --- harga & format ---
    fun fiatOf(ch: Chain, amount: BigInteger): Double? {
        val p = ch.coingeckoId?.let { prices[it] } ?: return null
        return BigDecimal(amount).movePointLeft(ch.decimals).multiply(BigDecimal.valueOf(p)).toDouble()
    }

    fun formatIdr(v: Double): String = "Rp " + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(BigDecimal.valueOf(v).setScale(0, RoundingMode.HALF_UP))

    fun idrOf(ch: Chain, amount: BigInteger): String? = fiatOf(ch, amount)?.let { "≈ " + formatIdr(it) }

    fun idrValue(wei: BigInteger, net: EvmNetwork = network): String? = idrOf(Chains.byId(net.id), wei)

    fun idrKas(sompi: Long): String? = idrOf(Chains.byId(KASPA_ID), BigInteger.valueOf(sompi))

    fun formatAmount(ch: Chain, amount: BigInteger, maxFraction: Int = 6): String = EvmWallet.format(amount, ch.decimals, maxFraction)

    /** Total nilai Rupiah semua jaringan utama yang saldonya sudah termuat. */
    val portfolioIdr: Double?
        get() {
            val parts = Chains.all.filter { !it.isTestnet }.mapNotNull { ch -> balances[ch.id]?.let { fiatOf(ch, it) } }
            return if (parts.isEmpty()) null else parts.sum()
        }
}
