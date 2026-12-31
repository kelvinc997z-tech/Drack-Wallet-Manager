package com.example.moneymanager.defi

import com.example.moneymanager.tr
import org.web3j.crypto.Credentials
import org.web3j.crypto.ECKeyPair
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.SignedRawTransaction
import org.web3j.crypto.TransactionDecoder
import org.web3j.crypto.TransactionEncoder
import org.web3j.utils.Numeric
import java.math.BigInteger

internal const val BSC_USDT = "0x55d398326f99059ff775485246999027b3197955"

/** Transfer USDT (BEP-20) di BNB Smart Chain. Kontrak dan chain ID tetap, tidak pernah dari server. */
internal object BscUsdt {
    const val CHAIN_ID = 56L
    const val DECIMALS = 18
    /** 10 gwei; di atas ini hampir pasti node bermasalah. */
    val MAX_GAS_PRICE: BigInteger = BigInteger.valueOf(10_000_000_000L)

    /** Alamat dompet yang sah, bukan kontrak USDT, alamat nol, precompile, atau alamat bakar. */
    fun validRecipient(address: String): Boolean {
        if (address != address.trim() || EvmWallet.checkAddress(address) !is EvmWallet.AddressCheck.Valid) return false
        val value = BigInteger(address.substring(2), 16)
        return !address.equals(BSC_USDT, true) && value > BigInteger.valueOf(0xfffff) && value != BigInteger.valueOf(0xdead)
    }

    fun word(address: String) = address.substring(2).lowercase().padStart(64, '0')

    /** [tag] = penanda tagihan DRACK Pay, ditambahkan setelah argumen transfer dan diabaikan kontrak USDT. */
    fun transferData(to: String, units: BigInteger, tag: String? = null): String {
        require(validRecipient(to) && units.signum() > 0 && units.bitLength() <= 256)
        require(tag == null || tag.matches(DrackPayClient.paymentTag))
        return "0xa9059cbb" + word(to) + units.toString(16).padStart(64, '0') + tag.orEmpty()
    }

    /** Menandatangani transfer lalu mendekode hasilnya untuk memastikan tidak ada yang berubah. */
    fun sign(key: ECKeyPair, nonce: BigInteger, gas: EvmWallet.GasQuote, to: String, units: BigInteger, tag: String? = null): String {
        val creds = Credentials.create(key)
        val tx = RawTransaction.createTransaction(nonce, gas.maxFeePerGas, gas.gasLimit, BSC_USDT, BigInteger.ZERO, transferData(to, units, tag))
        val raw = Numeric.toHexString(TransactionEncoder.signMessage(tx, CHAIN_ID, creds))
        val decoded = TransactionDecoder.decode(raw)
        check(pays(raw, creds.address, to, units, tag) && decoded.nonce == nonce && decoded.gasLimit == gas.gasLimit && decoded.gasPrice == gas.maxFeePerGas) {
            tr("Transaksi berubah saat penandatanganan")
        }
        return raw
    }

    /** Benar bila [raw] adalah transfer USDT dari [from] ke [to] sebesar tepat [units] di BNB Smart Chain. */
    fun pays(raw: String, from: String, to: String, units: BigInteger, tag: String? = null): Boolean {
        val tx = TransactionDecoder.decode(raw) as? SignedRawTransaction ?: return false
        return tx.chainId == CHAIN_ID && tx.from.equals(from, true) && tx.to.equals(BSC_USDT, true) && tx.value.signum() == 0 &&
            Numeric.cleanHexPrefix(tx.data) == transferData(to, units, tag).substring(2)
    }
}
