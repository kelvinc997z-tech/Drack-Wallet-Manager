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
    /** Pembaca protobuf minimal: daftar (nomor field, tipe wire, nilai). Null bila bentuknya rusak. */
    private class Field(val num: Int, val wire: Int, val varint: Long, val bytes: ByteArray)

    private fun parse(b: ByteArray): List<Field>? {
        val out = ArrayList<Field>(); var i = 0
        fun readVarint(): Long? {
            var r = 0L; var shift = 0
            while (i < b.size && shift < 64) { val x = b[i++].toInt() and 0xff; r = r or ((x and 0x7f).toLong() shl shift); if (x and 0x80 == 0) return r; shift += 7 }
            return null
        }
        while (i < b.size) {
            val tag = readVarint() ?: return null
            val num = (tag ushr 3).toInt(); val wire = (tag and 7).toInt()
            when (wire) {
                0 -> out += Field(num, 0, readVarint() ?: return null, ByteArray(0))
                2 -> { val len = readVarint() ?: return null; if (len < 0 || i + len > b.size) return null; out += Field(num, 2, 0, b.copyOfRange(i, i + len.toInt())); i += len.toInt() }
                else -> return null // wire type lain tidak dipakai transfer TRX
            }
        }
        return out
    }

    private const val TRANSFER_URL = "type.googleapis.com/protocol.TransferContract"

    /**
     * Server TronGrid tidak dipercaya buta. raw_data di-parse ketat sebagai protobuf dan HARUS persis satu
     * TransferContract (pengirim, penerima, nominal sama dengan permintaan) tanpa field tambahan apa pun
     * (tidak ada memo/data, kontrak ganda, izin, atau jenis kontrak lain), dan txID = SHA256(raw_data).
     * Mengembalikan null bila cocok, atau alasan penolakan.
     */
    fun verifyTransfer(rawDataHex: String, txId: String, from: String, to: String, amountSun: Long): String? {
        val raw = runCatching { org.web3j.utils.Numeric.hexStringToByteArray(rawDataHex) }.getOrNull() ?: return "raw_data tidak valid"
        if (!hexOf(sha256(raw)).equals(txId, ignoreCase = true)) return "txID tidak cocok dengan isi transaksi"
        val f = decode(from) ?: return "alamat pengirim"; val t = decode(to) ?: return "alamat tujuan"
        val top = parse(raw) ?: return "raw_data rusak"
        // Hanya field tetap: 1 ref_block_bytes, 4 ref_block_hash, 8 expiration, 11 contract, 14 timestamp
        if (top.any { it.num !in setOf(1, 4, 8, 11, 14) }) return "ada field tambahan di transaksi"
        if (top.groupBy { it.num }.any { it.value.size > 1 }) return "field ganda di transaksi"
        val contracts = top.filter { it.num == 11 }
        if (contracts.size != 1 || contracts[0].wire != 2) return "harus tepat satu kontrak"
        val c = parse(contracts[0].bytes) ?: return "kontrak rusak"
        if (c.any { it.num !in setOf(1, 2) } || c.groupBy { it.num }.any { it.value.size > 1 }) return "kontrak berisi field tambahan"
        val type = c.firstOrNull { it.num == 1 }; val param = c.firstOrNull { it.num == 2 }
        if (type == null || type.wire != 0 || type.varint != 1L) return "bukan kontrak transfer TRX"
        if (param == null || param.wire != 2) return "parameter kontrak hilang"
        val any = parse(param.bytes) ?: return "parameter rusak"
        if (any.any { it.num !in setOf(1, 2) } || any.groupBy { it.num }.any { it.value.size > 1 }) return "parameter berisi field tambahan"
        val url = any.firstOrNull { it.num == 1 }; val value = any.firstOrNull { it.num == 2 }
        if (url == null || !url.bytes.contentEquals(TRANSFER_URL.toByteArray())) return "jenis kontrak bukan TransferContract"
        if (value == null || value.wire != 2) return "isi transfer hilang"
        val v = parse(value.bytes) ?: return "isi transfer rusak"
        if (v.any { it.num !in setOf(1, 2, 3) } || v.groupBy { it.num }.any { it.value.size > 1 }) return "transfer berisi field tambahan"
        val owner = v.firstOrNull { it.num == 1 }; val dest = v.firstOrNull { it.num == 2 }; val amt = v.firstOrNull { it.num == 3 }
        if (owner == null || !owner.bytes.contentEquals(byteArrayOf(0x41) + f)) return "pengirim berbeda"
        if (dest == null || !dest.bytes.contentEquals(byteArrayOf(0x41) + t)) return "penerima berbeda"
        if (amt == null || amt.wire != 0 || amt.varint != amountSun) return "nominal berbeda"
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
