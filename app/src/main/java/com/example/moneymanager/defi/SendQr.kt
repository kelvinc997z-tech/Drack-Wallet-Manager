package com.example.moneymanager.defi

/** Only prefill a destination for the currently selected network. No signing or network switches. */
internal data class SendQr(val address: String, val tag: String = "") {
    companion object {
        fun parse(raw: String, chain: Chain): SendQr? {
            val text = raw.trim()
            if (text.length !in 14..512 || '#' in text || text.any { it.isWhitespace() }) return null
            val target = text.substringBefore('?')
            val query = text.substringAfter('?', "")
            val scheme = target.substringBefore(':', "").lowercase()
            val value = target.substringAfter(':')
            var tag = ""
            if (query.isNotEmpty()) {
                val keys = mutableSetOf<String>()
                for (item in query.split('&')) {
                    val key = item.substringBefore('=')
                    val param = item.substringAfter('=', "")
                    if (!keys.add(key) || param.isEmpty()) return null
                    when {
                        key == "dt" && chain.kind == ChainKind.XRPL -> {
                            if (!param.matches(Regex("[0-9]{1,10}")) || param.toLong() > 4294967295L) return null
                            tag = param
                        }
                        key == "amount" && chain.kind != ChainKind.EVM ->
                            if (!param.matches(Regex("[0-9]+([.][0-9]+)?"))) return null
                        key == "value" && chain.kind == ChainKind.EVM && scheme == "ethereum" ->
                            if (!param.matches(Regex("[0-9]+"))) return null
                        key in setOf("label","message") && chain.kind != ChainKind.EVM -> Unit
                        else -> return null
                    }
                }
            }
            val address = when (chain.kind) {
                ChainKind.EVM -> {
                    if (scheme !in setOf("", "ethereum")) return null
                    if (scheme.isEmpty() && '@' in value) return null
                    if ('@' in value && value.substringAfter('@') != chain.evm?.chainId.toString()) return null
                    if (scheme == "ethereum" && '@' !in value && chain.evm?.chainId != 1L) return null
                    val dest = value.substringBefore('@')
                    if (EvmWallet.checkAddress(dest) !is EvmWallet.AddressCheck.Valid) return null
                    dest
                }
                ChainKind.KASPA -> {
                    if (scheme != "kaspa" || !value.matches(Regex("[a-z0-9]{61,63}"))) return null
                    "kaspa:$value"
                }
                ChainKind.BITCOIN -> value.takeIf { scheme in setOf("", "bitcoin") && BtcWallet.checkAddress(it) == null }
                ChainKind.TRON -> value.takeIf { scheme in setOf("", "tron") && TronWallet.checkAddress(it) == null }
                ChainKind.SOLANA -> value.takeIf { scheme in setOf("", "solana") && SolanaWallet.checkAddress(it) == null }
                ChainKind.XRPL -> value.takeIf { scheme in setOf("", "ripple", "xrpl", "xrp") && XrplWallet.checkAddress(it) == null }
            } ?: return null
            return SendQr(address, tag)
        }
    }
}
