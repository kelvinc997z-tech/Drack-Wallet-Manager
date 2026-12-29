package com.example.moneymanager.defi


import com.example.moneymanager.tr
enum class ChainKind { EVM, SOLANA, KASPA, XRPL, BITCOIN, TRON }

/** Satu jaringan yang bisa dipilih di DeFi Wallet (EVM, Solana, Kaspa, atau XRP Ledger). */
data class Chain(
    val id: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val color: Long,
    val kind: ChainKind,
    val coingeckoId: String?,
    val isTestnet: Boolean,
    val evm: EvmNetwork? = null,
    val sol: SolanaCluster? = null,
) {
    val ecosystem: String get() = when (kind) { ChainKind.EVM -> "EVM"; ChainKind.SOLANA -> "Solana"; ChainKind.KASPA -> "Kaspa"; ChainKind.XRPL -> tr("XRP Ledger"); ChainKind.BITCOIN -> "Bitcoin"; ChainKind.TRON -> "TRON" }

    /** Penanda jaringan di riwayat kirim (chainId EVM atau kode negatif untuk non-EVM). */
    val historyId: Long get() = when (kind) {
        ChainKind.EVM -> evm!!.chainId
        ChainKind.KASPA -> KASPA_CHAIN_ID
        ChainKind.XRPL -> XRP_HISTORY_ID
        ChainKind.BITCOIN -> BTC_HISTORY_ID
        ChainKind.TRON -> TRX_HISTORY_ID
        ChainKind.SOLANA -> if (sol == SolanaCluster.DEVNET) SOL_DEVNET_HISTORY_ID else SOL_HISTORY_ID
    }

    fun txUrl(hash: String): String = when (kind) {
        ChainKind.EVM -> evm!!.txUrl(hash)
        ChainKind.KASPA -> KaspaApi.txUrl(hash)
        ChainKind.XRPL -> XrplApi.txUrl(hash)
        ChainKind.BITCOIN -> BtcApi.txUrl(hash)
        ChainKind.TRON -> TronApi.txUrl(hash)
        ChainKind.SOLANA -> sol!!.txUrl(hash)
    }

    fun addressUrl(address: String): String = when (kind) {
        ChainKind.EVM -> evm!!.addressUrl(address)
        ChainKind.KASPA -> KaspaApi.addressUrl(address)
        ChainKind.XRPL -> XrplApi.addressUrl(address)
        ChainKind.BITCOIN -> BtcApi.addressUrl(address)
        ChainKind.TRON -> TronApi.addressUrl(address)
        ChainKind.SOLANA -> sol!!.addressUrl(address)
    }
}

const val SOL_HISTORY_ID = -501L
const val SOL_DEVNET_HISTORY_ID = -502L
const val XRP_HISTORY_ID = -144L
const val XRP_ID = "xrp"
const val BTC_HISTORY_ID = -840L
const val BTC_ID = "btc"
const val TRX_HISTORY_ID = -195L
const val TRX_ID = "trx"

/** Riwayat kirim USDT (TRC-20) memakai id sendiri agar tidak tercampur dengan TRX; jaringannya tetap TRON. */
const val USDT_TRC20_HISTORY_ID = -196L

/** Riwayat kirim USDT (BEP-20) di BNB Chain, terpisah dari BNB; desimalnya sama-sama 18. */
const val USDT_BEP20_HISTORY_ID = -56L

object Chains {
    private fun evm(n: EvmNetwork) = Chain(n.id, n.name.removeSuffix(tr(" (uji coba)")), n.symbol, 18, n.color, ChainKind.EVM, n.coingeckoId, n.isTestnet, evm = n)

    val all: List<Chain> = buildList {
        add(Chain(BTC_ID, "Bitcoin", "BTC", BtcWallet.DECIMALS, 0xFFF7931A, ChainKind.BITCOIN, "bitcoin", false))
        add(Chain(TRX_ID, "TRON", "TRX", TronWallet.DECIMALS, 0xFFEB0029, ChainKind.TRON, "tron", false))
        add(Chain("sol", "Solana", "SOL", SolanaWallet.DECIMALS, 0xFF9945FF, ChainKind.SOLANA, "solana", false, sol = SolanaCluster.MAINNET))
        EvmNetworks.all.filter { !it.isTestnet }.forEach { add(evm(it)) }
        add(Chain(KASPA_ID, "Kaspa", "KAS", KaspaApi.DECIMALS, 0xFF49EACB, ChainKind.KASPA, "kaspa", false))
        add(Chain(XRP_ID, tr("XRP Ledger"), "XRP", XrplWallet.DECIMALS, 0xFF23292F, ChainKind.XRPL, "ripple", false))
        add(Chain("sol-dev", tr("Solana Devnet"), "SOL", SolanaWallet.DECIMALS, 0xFF14F195, ChainKind.SOLANA, null, true, sol = SolanaCluster.DEVNET))
        EvmNetworks.all.filter { it.isTestnet }.forEach { add(evm(it)) }
    }

    fun byId(id: String?): Chain = all.firstOrNull { it.id == id } ?: all.first()

    fun byHistoryId(id: Long): Chain? = all.firstOrNull { it.historyId == id }
}
