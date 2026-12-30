package com.example.moneymanager.defi

import com.example.moneymanager.tr
import java.math.BigInteger
import org.web3j.crypto.Credentials
import org.web3j.crypto.ECKeyPair
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.SignedRawTransaction
import org.web3j.crypto.TransactionDecoder
import org.web3j.crypto.TransactionEncoder
import org.web3j.utils.Numeric

// Issuer registry https://docs.idrx.co/introduction/supported-chain-and-contract-address. Never resolve by symbol or accept an arbitrary contract.
internal enum class Idrx(val chainId: Long, val contract: String, val decimals: Int) {
    BSC(56L, "0x649a2da7b28e0d54c13d5eff95d3a660652742cc", 0),
    POLYGON(137L, "0x649a2da7b28e0d54c13d5eff95d3a660652742cc", 0),
    BASE(8453L, "0x18bc5bcc660cf2b9ce3cd51a404afe1a0cbd3c22", 2);

    fun parse(value: String): BigInteger? {
        if (!value.matches(Regex(if (decimals == 0) "[0-9]{1,40}" else "[0-9]{1,40}([.,][0-9]{1,2})?"))) return null
        return EvmWallet.parseAmount(value,decimals)
    }

    companion object {
        fun on(chainId: Long?) = values().firstOrNull { it.chainId == chainId }
        fun word(address: String): String {
            val valid = EvmWallet.checkAddress(address) as? EvmWallet.AddressCheck.Valid
            return requireNotNull(valid).checksummed.substring(2).lowercase().padStart(64,'0')
        }
        fun transfer(to: String, units: BigInteger): String {
            require(units.signum() > 0 && units.bitLength() <= 256)
            val dest = word(to)
            require(values().none { word(it.contract) == dest } && BigInteger(dest,16) > BigInteger.valueOf(65535)) {
                tr("Gunakan alamat dompet penerima.")
            }
            return "0xa9059cbb" + dest + units.toString(16).padStart(64,'0')
        }
    }

    fun sign(key: ECKeyPair, from: String, nonce: BigInteger, to: String, units: BigInteger, gas: EvmWallet.GasQuote): String {
        require(!gas.eip1559 && nonce.signum() >= 0 && EvmWallet.addressOf(key).equals(from,true))
        val data = transfer(to,units)
        val raw = RawTransaction.createTransaction(nonce,gas.maxFeePerGas,gas.gasLimit,contract,BigInteger.ZERO,data)
        val hex = Numeric.toHexString(TransactionEncoder.signMessage(raw,chainId,Credentials.create(key)))
        val decoded = TransactionDecoder.decode(hex) as SignedRawTransaction
        check(decoded.chainId == chainId && decoded.from.equals(from,true) && decoded.to.equals(contract,true))
        check(decoded.value == BigInteger.ZERO && Numeric.cleanHexPrefix(decoded.data) == data.drop(2))
        check(decoded.nonce == nonce && decoded.gasPrice == gas.maxFeePerGas && decoded.gasLimit == gas.gasLimit)
        return hex
    }
}
