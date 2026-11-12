package com.example.moneymanager.defi


import com.example.moneymanager.tr
/**
 * Jaringan EVM yang didukung. RPC publik HTTPS (publicnode.com, tanpa kunci API).
 * Koin native saja (ETH/POL/BNB) — token ERC-20 belum didukung agar alur kirim tetap sederhana & aman.
 */
data class EvmNetwork(
    val id: String,
    val name: String,
    val chainId: Long,
    val symbol: String,
    val rpcUrl: String,
    val explorer: String,
    val color: Long,
    val coingeckoId: String?,
    val isTestnet: Boolean = false,
    /** Cadangan untuk biaya data L1 (rollup OP Stack) yang ditagih di luar gasLimit × maxFee. */
    val l1FeeBufferWei: java.math.BigInteger = java.math.BigInteger.ZERO,
) {
    fun txUrl(hash: String) = "$explorer/tx/$hash"
    fun addressUrl(address: String) = "$explorer/address/$address"
}

object EvmNetworks {
    private val OP_BUFFER = java.math.BigInteger.valueOf(20_000_000_000_000L) // 0,00002 ETH

    val all = listOf(
        EvmNetwork("eth", "Ethereum", 1, "ETH", "https://ethereum-rpc.publicnode.com", "https://etherscan.io", 0xFF627EEA, "ethereum"),
        EvmNetwork("base", "Base", 8453, "ETH", "https://base-rpc.publicnode.com", "https://basescan.org", 0xFF2151F5, "ethereum", l1FeeBufferWei = OP_BUFFER),
        EvmNetwork("arb", tr("Arbitrum One"), 42161, "ETH", "https://arbitrum-one-rpc.publicnode.com", "https://arbiscan.io", 0xFF28A0F0, "ethereum"),
        EvmNetwork("op", "Optimism", 10, "ETH", "https://optimism-rpc.publicnode.com", "https://optimistic.etherscan.io", 0xFFFF0420, "ethereum", l1FeeBufferWei = OP_BUFFER),
        EvmNetwork("polygon", "Polygon", 137, "POL", "https://polygon-bor-rpc.publicnode.com", "https://polygonscan.com", 0xFF8247E5, "polygon-ecosystem-token"),
        EvmNetwork("bsc", tr("BNB Chain"), 56, "BNB", "https://bsc-rpc.publicnode.com", "https://bscscan.com", 0xFFF3BA2F, "binancecoin"),
        EvmNetwork("sepolia", tr("Sepolia (uji coba)"), 11155111, "ETH", "https://ethereum-sepolia-rpc.publicnode.com", "https://sepolia.etherscan.io", 0xFF94A3B8, null, isTestnet = true),
    )

    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: all.first()
    fun byChainId(chainId: Long) = all.firstOrNull { it.chainId == chainId }
}
