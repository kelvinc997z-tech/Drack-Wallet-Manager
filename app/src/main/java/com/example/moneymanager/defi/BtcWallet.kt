package com.example.moneymanager.defi

import com.example.moneymanager.tr
import org.bouncycastle.crypto.digests.RIPEMD160Digest
import org.web3j.crypto.Bip32ECKeyPair
import org.web3j.crypto.MnemonicUtils
import java.math.BigDecimal
import java.math.BigInteger
import java.security.MessageDigest

/**
 * Dompet Bitcoin native (SegWit P2WPKH, BIP84) dari seed phrase BIP39 yang sama:
 * jalur m/84'/0'/{akun}'/0/0, alamat bech32 "bc1q…" (BIP173) dari HASH160 kunci publik terkompresi.
 * Kunci privat tidak pernah keluar dari HP.
 */
object BtcWallet {
    const val DECIMALS = 8 // 1 BTC = 100.000.000 satoshi
    private const val H = Bip32ECKeyPair.HARDENED_BIT
    private const val CHARSET = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"
    private const val HRP = "bc"

    fun path(account: Int) = "m/84'/0'/$account'/0/0"

    fun address(phrase: String, account: Int): String {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        val kp = try {
            val master = Bip32ECKeyPair.generateKeyPair(seed)
            Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(84 or H, 0 or H, account or H, 0, 0))
        } finally { seed.fill(0) }
        return encodeAddress(hash160(XrplWallet.compressedPublicKey(kp)))
    }

    fun encodeAddress(program20: ByteArray): String {
        require(program20.size == 20)
        val data = byteArrayOf(0) + convertBits(program20, 8, 5, true)!!
        return HRP + "1" + data.map { CHARSET[it.toInt()] }.joinToString("") + checksumChars(data)
    }

    /** Program witness 20 byte (P2WPKH) dari alamat bc1q…, atau null bila tidak valid. */
    fun decodeAddress(address: String): ByteArray? {
        val a = address.trim()
        if (a != a.lowercase() && a != a.uppercase()) return null // huruf besar-kecil campur dilarang BIP173
        val s = a.lowercase()
        val pos = s.lastIndexOf('1')
        if (pos != HRP.length || s.substring(0, pos) != HRP || s.length != 42) return null
        val values = s.substring(pos + 1).map { c -> CHARSET.indexOf(c).also { if (it < 0) return null } }.map { it.toByte() }.toByteArray()
        if (polymod(hrpExpand() + values) != 1) return null
        val payload = values.copyOfRange(0, values.size - 6)
        if (payload[0].toInt() != 0) return null
        return convertBits(payload.copyOfRange(1, payload.size), 5, 8, false)?.takeIf { it.size == 20 }
    }

    /** null bila valid; selain itu pesan kesalahan. Hanya bc1q (P2WPKH) yang didukung. */
    fun checkAddress(address: String): String? {
        val a = address.trim()
        if (a.isEmpty()) return tr("Alamat kosong.")
        if (!a.lowercase().startsWith("bc1q")) return tr("Alamat Bitcoin harus diawali bc1q (SegWit).")
        return if (decodeAddress(a) == null) tr("Alamat Bitcoin tidak valid (checksum salah atau ada huruf yang tertukar).") else null
    }

    fun parseAmount(text: String): Long? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty() || t.count { it == '.' } > 1) return null
        return try {
            val v = BigDecimal(t)
            if (v.signum() <= 0 || v.scale() > DECIMALS) null else v.movePointRight(DECIMALS).longValueExact()
        } catch (_: Exception) { null }
    }

    fun format(sats: Long, maxFraction: Int = 8): String = EvmWallet.format(BigInteger.valueOf(sats), DECIMALS, maxFraction)

    // ------------------------------------------------------------------ bech32

    private fun hrpExpand(): ByteArray = ByteArray(HRP.length * 2 + 1).also { out ->
        HRP.forEachIndexed { i, c -> out[i] = (c.code shr 5).toByte(); out[i + HRP.length + 1] = (c.code and 31).toByte() }
    }

    private fun polymod(values: ByteArray): Int {
        val gen = intArrayOf(0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3)
        var chk = 1
        for (v in values) {
            val top = chk ushr 25
            chk = ((chk and 0x1ffffff) shl 5) xor v.toInt()
            for (i in 0 until 5) if ((top shr i) and 1 == 1) chk = chk xor gen[i]
        }
        return chk
    }

    private fun checksumChars(data: ByteArray): String {
        val mod = polymod(hrpExpand() + data + ByteArray(6)) xor 1
        return (0 until 6).map { CHARSET[(mod shr (5 * (5 - it))) and 31] }.joinToString("")
    }

    private fun convertBits(data: ByteArray, from: Int, to: Int, pad: Boolean): ByteArray? {
        var acc = 0; var bits = 0
        val out = java.io.ByteArrayOutputStream()
        val max = (1 shl to) - 1
        for (b in data) {
            val v = b.toInt() and 0xff
            if (v ushr from != 0) return null
            acc = (acc shl from) or v; bits += from
            while (bits >= to) { bits -= to; out.write((acc shr bits) and max) }
            acc = acc and ((1 shl bits) - 1)
        }
        if (pad) { if (bits > 0) out.write((acc shl (to - bits)) and max) }
        else if (bits >= from || ((acc shl (to - bits)) and max) != 0) return null
        return out.toByteArray()
    }

    private fun hash160(b: ByteArray): ByteArray {
        val sha = MessageDigest.getInstance("SHA-256").digest(b)
        val d = RIPEMD160Digest().apply { update(sha, 0, sha.size) }
        return ByteArray(20).also { d.doFinal(it, 0) }
    }
}
