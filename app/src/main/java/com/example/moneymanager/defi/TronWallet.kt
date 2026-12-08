package com.example.moneymanager.defi

import com.example.moneymanager.tr
import org.web3j.crypto.Bip32ECKeyPair
import org.web3j.crypto.Keys
import org.web3j.crypto.MnemonicUtils
import java.math.BigDecimal
import java.math.BigInteger
import java.security.MessageDigest

/**
 * Dompet TRON dari seed phrase BIP39 yang sama: jalur m/44'/195'/{akun}'/0/0 (sama dengan TronLink, Ledger, Trust Wallet),
 * alamat "T…" = Base58Check(0x41 + 20 byte terakhir Keccak256 kunci publik). Kunci privat tidak keluar dari HP.
 */
object TronWallet {
    const val DECIMALS = 6 // 1 TRX = 1.000.000 sun
    private const val H = Bip32ECKeyPair.HARDENED_BIT
    private const val ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    fun path(account: Int) = "m/44'/195'/$account'/0/0"

    fun address(phrase: String, account: Int): String {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        val kp = try {
            val master = Bip32ECKeyPair.generateKeyPair(seed)
            Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(44 or H, 195 or H, account or H, 0, 0))
        } finally { seed.fill(0) }
        return encode(org.web3j.utils.Numeric.hexStringToByteArray(Keys.getAddress(kp.publicKey)))
    }

    fun encode(addr20: ByteArray): String {
        require(addr20.size == 20)
        val payload = byteArrayOf(0x41) + addr20
        return base58(payload + sha256(sha256(payload)).copyOfRange(0, 4))
    }

    fun decode(address: String): ByteArray? {
        val a = address.trim()
        if (!a.startsWith("T") || a.length != 34) return null
        val bytes = unbase58(a) ?: return null
        if (bytes.size != 25 || bytes[0] != 0x41.toByte()) return null
        if (!sha256(sha256(bytes.copyOfRange(0, 21))).copyOfRange(0, 4).contentEquals(bytes.copyOfRange(21, 25))) return null
        return bytes.copyOfRange(1, 21)
    }

    fun checkAddress(address: String): String? {
        val a = address.trim()
        if (a.isEmpty()) return tr("Alamat kosong.")
        if (!a.startsWith("T")) return tr("Alamat TRON diawali huruf T.")
        return if (decode(a) == null) tr("Alamat TRON tidak valid (checksum salah atau ada huruf yang tertukar).") else null
    }

    fun format(sun: Long, maxFraction: Int = 6): String = EvmWallet.format(BigInteger.valueOf(sun), DECIMALS, maxFraction)

    fun parseAmount(text: String): Long? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty() || t.count { it == '.' } > 1) return null
        return try {
            val v = BigDecimal(t)
            if (v.signum() <= 0 || v.scale() > DECIMALS) null else v.movePointRight(DECIMALS).longValueExact()
        } catch (_: Exception) { null }
    }

    private fun sha256(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b)

    private fun base58(input: ByteArray): String {
        var n = BigInteger(1, input)
        val sb = StringBuilder()
        val base = BigInteger.valueOf(58)
        while (n.signum() > 0) { val (q, r) = n.divideAndRemainder(base); sb.append(ALPHABET[r.toInt()]); n = q }
        for (b in input) { if (b.toInt() == 0) sb.append(ALPHABET[0]) else break }
        return sb.reverse().toString()
    }

    private fun unbase58(s: String): ByteArray? {
        var n = BigInteger.ZERO
        for (c in s) { val i = ALPHABET.indexOf(c); if (i < 0) return null; n = n.multiply(BigInteger.valueOf(58)).add(BigInteger.valueOf(i.toLong())) }
        val raw = n.toByteArray().let { if (it.size > 1 && it[0].toInt() == 0) it.copyOfRange(1, it.size) else it }
        val zeros = s.takeWhile { it == ALPHABET[0] }.length
        return ByteArray(zeros) + raw
    }
}
