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

    private fun keyPair(phrase: String, account: Int): Bip32ECKeyPair {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        return try {
            val master = Bip32ECKeyPair.generateKeyPair(seed)
            Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(44 or H, 195 or H, account or H, 0, 0))
        } finally { seed.fill(0) }
    }

    private fun addr20(kp: Bip32ECKeyPair) = org.web3j.utils.Numeric.hexStringToByteArray(Keys.getAddress(kp.publicKey))

    fun address(phrase: String, account: Int): String = encode(addr20(keyPair(phrase, account)))

    private fun varint(v: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream(); var x = v
        while (x >= 0x80) { out.write(((x and 0x7f) or 0x80).toInt()); x = x ushr 7 }
        out.write(x.toInt()); return out.toByteArray()
    }

    private fun hexOf(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun contains(hay: ByteArray, needle: ByteArray): Boolean {
        outer@ for (i in 0..hay.size - needle.size) { for (j in needle.indices) if (hay[i + j] != needle[j]) continue@outer; return true }
        return false
    }

    /**
     * Server TronGrid tidak dipercaya buta: pastikan txID = SHA256(raw_data) dan raw_data memuat PERSIS
     * pengirim, penerima, dan nominal yang kita minta (TransferContract). Mengembalikan null bila cocok, atau alasan penolakan.
     */
    fun verifyTransfer(rawDataHex: String, txId: String, from: String, to: String, amountSun: Long): String? {
        val raw = runCatching { org.web3j.utils.Numeric.hexStringToByteArray(rawDataHex) }.getOrNull() ?: return "raw_data tidak valid"
        if (!hexOf(sha256(raw)).equals(txId, ignoreCase = true)) return "txID tidak cocok dengan isi transaksi"
        val f = decode(from) ?: return "alamat pengirim"; val t = decode(to) ?: return "alamat tujuan"
        if (!contains(raw, byteArrayOf(0x0a, 0x15, 0x41) + f)) return "pengirim berbeda"
        if (!contains(raw, byteArrayOf(0x12, 0x15, 0x41) + t)) return "penerima berbeda"
        if (!contains(raw, byteArrayOf(0x18) + varint(amountSun))) return "nominal berbeda"
        return null
    }

    /** Tanda tangan 65 byte (r‖s‖v, v = 0/1) hex atas txID. */
    fun sign(phrase: String, account: Int, txId: String): String {
        val kp = keyPair(phrase, account)
        val sig = org.web3j.crypto.Sign.signMessage(org.web3j.utils.Numeric.hexStringToByteArray(txId), kp, false)
        val v = (sig.v[0].toInt() and 0xff).let { if (it >= 27) it - 27 else it }
        return hexOf(sig.r) + hexOf(sig.s) + "%02x".format(v)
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
