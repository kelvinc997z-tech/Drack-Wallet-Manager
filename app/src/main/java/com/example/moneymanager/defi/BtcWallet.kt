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

    private fun keyPair(phrase: String, account: Int): Bip32ECKeyPair {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        return try {
            val master = Bip32ECKeyPair.generateKeyPair(seed)
            Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(84 or H, 0 or H, account or H, 0, 0))
        } finally { seed.fill(0) }
    }

    fun address(phrase: String, account: Int): String =
        encodeAddress(hash160(XrplWallet.compressedPublicKey(keyPair(phrase, account))))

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

    // ------------------------------------------------------------------ transaksi P2WPKH (BIP143)

    class Utxo(val txid: String, val vout: Int, val value: Long)
    /** Rencana kirim: UTXO yang dipakai, nominal ke tujuan, kembalian (0 = tanpa), biaya. */
    class Plan(val inputs: List<Utxo>, val amount: Long, val change: Long, val fee: Long)
    class Signed(val rawHex: String, val txid: String)

    private const val DUST = 294L // batas dust P2WPKH
    private fun vsize(inputs: Int, outputs: Int) = 11 + 68 * inputs + 31 * outputs

    /**
     * Memilih UTXO (terbesar dulu). [max] = kirim semua (tanpa kembalian). Mengembalikan pesan kesalahan bila tidak mungkin.
     * [feeRate] dalam sat/vB.
     */
    fun plan(utxos: List<Utxo>, amount: Long, max: Boolean, feeRate: Double): Result<Plan> {
        if (utxos.isEmpty()) return Result.failure(IllegalStateException(tr("Belum ada saldo terkonfirmasi untuk dikirim.")))
        if (feeRate.isNaN() || feeRate < 1.0 || feeRate > 500.0) return Result.failure(IllegalStateException(tr("Tarif biaya tidak wajar, transaksi dibatalkan")))
        val sorted = utxos.sortedByDescending { it.value }
        if (max) {
            val total = sorted.sumOf { it.value }
            val fee = Math.ceil(feeRate * vsize(sorted.size, 1)).toLong()
            val send = total - fee
            if (send < DUST) return Result.failure(IllegalStateException(tr("Saldo tidak cukup untuk biaya jaringan.")))
            return Result.success(Plan(sorted, send, 0, fee))
        }
        if (amount < DUST) return Result.failure(IllegalStateException(tr("Nominal terlalu kecil (minimal {0} BTC).", format(DUST))))
        val chosen = ArrayList<Utxo>(); var sum = 0L
        for (u in sorted) {
            chosen += u; sum += u.value
            val feeWithChange = Math.ceil(feeRate * vsize(chosen.size, 2)).toLong()
            val feeNoChange = Math.ceil(feeRate * vsize(chosen.size, 1)).toLong()
            if (sum >= amount + feeWithChange + DUST) return Result.success(Plan(chosen, amount, sum - amount - feeWithChange, feeWithChange))
            if (sum >= amount + feeNoChange) return Result.success(Plan(chosen, amount, 0, sum - amount)) // sisa kecil jadi biaya
        }
        return Result.failure(IllegalStateException(tr("Saldo tidak cukup untuk nominal + biaya.")))
    }

    private fun le(v: Long, n: Int) = ByteArray(n) { ((v shr (8 * it)) and 0xff).toByte() }
    private fun varint(n: Int): ByteArray = if (n < 0xfd) byteArrayOf(n.toByte()) else byteArrayOf(0xfd.toByte()) + le(n.toLong(), 2)
    private fun dsha(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").let { it.digest(it.digest(b)) }
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun unhex(h: String) = ByteArray(h.length / 2) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    private fun p2wpkhScript(h20: ByteArray) = byteArrayOf(0x00, 0x14) + h20

    /** BIP143: hash yang ditandatangani untuk input [index] (SIGHASH_ALL). [txidsInternal] = txid urutan byte internal (dibalik dari hex). */
    internal fun sighash(
        version: Long, txidsInternal: List<ByteArray>, vouts: List<Int>, sequences: List<Long>, outputsSer: ByteArray,
        index: Int, pubKeyHash: ByteArray, amount: Long, lockTime: Long
    ): ByteArray {
        val outpoints = txidsInternal.indices.fold(ByteArray(0)) { acc, i -> acc + txidsInternal[i] + le(vouts[i].toLong(), 4) }
        val hashPrevouts = dsha(outpoints)
        val hashSequence = dsha(sequences.fold(ByteArray(0)) { acc, q -> acc + le(q, 4) })
        val hashOutputs = dsha(outputsSer)
        val scriptCode = byteArrayOf(0x19, 0x76, 0xa9.toByte(), 0x14) + pubKeyHash + byteArrayOf(0x88.toByte(), 0xac.toByte())
        val pre = le(version, 4) + hashPrevouts + hashSequence + txidsInternal[index] + le(vouts[index].toLong(), 4) +
            scriptCode + le(amount, 8) + le(sequences[index], 4) + hashOutputs + le(lockTime, 4) + le(1, 4)
        return dsha(pre)
    }

    private fun derSig(r: BigInteger, s: BigInteger): ByteArray {
        fun enc(v: BigInteger): ByteArray = v.toByteArray() // dua-komplemen: awalan 0x00 bila bit tinggi menyala
        val rb = enc(r); val sb = enc(s)
        val body = byteArrayOf(0x02, rb.size.toByte()) + rb + byteArrayOf(0x02, sb.size.toByte()) + sb
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    /** Menyusun & menandatangani transaksi. Kunci privat hanya ada selama pemanggilan ini. */
    fun sign(phrase: String, account: Int, plan: Plan, toAddress: String, changeAddress: String): Signed {
        val dest = decodeAddress(toAddress) ?: throw IllegalArgumentException(tr("Alamat Bitcoin tidak valid."))
        val chg = decodeAddress(changeAddress) ?: throw IllegalArgumentException("alamat kembalian")
        val kp = keyPair(phrase, account)
        val pub = XrplWallet.compressedPublicKey(kp)
        val myHash = hash160(pub)
        require(encodeAddress(myHash) == changeAddress) { "Alamat tidak cocok dengan seed phrase" }
        val outs = ArrayList<Pair<ByteArray, Long>>().apply {
            add(p2wpkhScript(dest) to plan.amount)
            if (plan.change > 0) add(p2wpkhScript(chg) to plan.change)
        }
        val outputsSer = outs.fold(ByteArray(0)) { acc, (script, v) -> acc + le(v, 8) + varint(script.size) + script }
        val txids = plan.inputs.map { unhex(it.txid).reversedArray() }
        val vouts = plan.inputs.map { it.vout }
        val seqs = plan.inputs.map { 0xfffffffdL } // RBF
        val witnesses = plan.inputs.indices.map { i ->
            val h = sighash(2, txids, vouts, seqs, outputsSer, i, myHash, plan.inputs[i].value, 0)
            val sig = org.web3j.crypto.Sign.signMessage(h, kp, false) // ECDSA deterministik (RFC6979), S rendah
            val der = derSig(BigInteger(1, sig.r), BigInteger(1, sig.s)) + byteArrayOf(0x01)
            byteArrayOf(0x02) + varint(der.size) + der + varint(pub.size) + pub
        }
        val inputsSer = plan.inputs.indices.fold(ByteArray(0)) { acc, i -> acc + txids[i] + le(vouts[i].toLong(), 4) + byteArrayOf(0x00) + le(seqs[i], 4) }
        val core = varint(plan.inputs.size) + inputsSer + varint(outs.size) + outputsSer
        val txid = hex(dsha(le(2, 4) + core + le(0, 4)).reversedArray())
        val raw = le(2, 4) + byteArrayOf(0x00, 0x01) + core + witnesses.fold(ByteArray(0)) { a, w -> a + w } + le(0, 4)
        return Signed(hex(raw), txid)
    }

    /** Verifikasi tanda tangan DER (tanpa byte sighash) terhadap hash & kunci publik; dipakai tes. */
    internal fun verify(hash: ByteArray, r: BigInteger, s: BigInteger, pub33: ByteArray): Boolean {
        val spec = org.bouncycastle.asn1.sec.SECNamedCurves.getByName("secp256k1")
        val ec = org.bouncycastle.crypto.params.ECDomainParameters(spec.curve, spec.g, spec.n, spec.h)
        val signer = org.bouncycastle.crypto.signers.ECDSASigner()
        signer.init(false, org.bouncycastle.crypto.params.ECPublicKeyParameters(spec.curve.decodePoint(pub33), ec))
        return signer.verifySignature(hash, r, s)
    }
}
