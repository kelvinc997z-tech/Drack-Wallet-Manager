package com.example.moneymanager.defi


import com.example.moneymanager.tr
import org.bouncycastle.crypto.digests.RIPEMD160Digest
import org.web3j.crypto.Bip32ECKeyPair
import org.web3j.crypto.ECKeyPair
import org.web3j.crypto.MnemonicUtils
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.BigInteger
import java.security.MessageDigest

/**
 * Dompet XRP Ledger dari seed phrase BIP39 yang sama:
 * - jalur m/44'/144'/{akun}'/0/0 (sama dengan Xaman/XUMM, Ledger, Trust Wallet), kunci secp256k1;
 * - alamat klasik "r…" = Base58 (alfabet Ripple) dari RIPEMD160(SHA256(kunci publik terkompresi));
 * - transaksi Payment XRP diserialisasi biner sesuai spesifikasi XRPL, ditandatangani di HP (ECDSA, S rendah).
 */
object XrplWallet {
    const val DECIMALS = 6 // 1 XRP = 1.000.000 drop
    private const val H = Bip32ECKeyPair.HARDENED_BIT
    private const val ALPHABET = "rpshnaf39wBUDNEGHJKLM4PQRST7VWXYZ2bcdeCg65jkm8oFqi1tuvAxyz"

    fun path(account: Int) = "m/44'/144'/$account'/0/0"

    private fun keyPair(phrase: String, account: Int): Bip32ECKeyPair {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        return try {
            val master = Bip32ECKeyPair.generateKeyPair(seed)
            Bip32ECKeyPair.deriveKeyPair(master, intArrayOf(44 or H, 144 or H, account or H, 0, 0))
        } finally { seed.fill(0) }
    }

    /** Kunci publik secp256k1 terkompresi (33 byte). */
    fun compressedPublicKey(kp: ECKeyPair): ByteArray {
        val pub = kp.publicKey // x || y tanpa awalan 04
        val raw = pub.toByteArray().let { if (it.size > 64) it.copyOfRange(it.size - 64, it.size) else ByteArray(64 - it.size) + it }
        val x = raw.copyOfRange(0, 32)
        val yOdd = raw[63].toInt() and 1 == 1
        return byteArrayOf(if (yOdd) 0x03 else 0x02) + x
    }

    fun accountId(pubKey33: ByteArray): ByteArray = ripemd160(sha256(pubKey33))

    fun address(phrase: String, account: Int): String = encodeAddress(accountId(compressedPublicKey(keyPair(phrase, account))))

    fun encodeAddress(accountId: ByteArray): String {
        require(accountId.size == 20)
        val payload = byteArrayOf(0x00) + accountId
        return base58(payload + sha256(sha256(payload)).copyOfRange(0, 4))
    }

    /** AccountID 20 byte dari alamat klasik "r…", atau null bila tidak valid (checksum, versi, panjang). */
    fun decodeAddress(address: String): ByteArray? {
        val a = address.trim()
        if (!a.startsWith("r") || a.length !in 25..35) return null
        val bytes = unbase58(a) ?: return null
        if (bytes.size != 25 || bytes[0] != 0.toByte()) return null
        val body = bytes.copyOfRange(0, 21)
        if (!sha256(sha256(body)).copyOfRange(0, 4).contentEquals(bytes.copyOfRange(21, 25))) return null
        return bytes.copyOfRange(1, 21)
    }

    /** null bila alamat valid; selain itu pesan kesalahan yang bisa ditampilkan. */
    fun checkAddress(address: String): String? {
        val a = address.trim()
        if (a.isEmpty()) return tr("Alamat kosong.")
        if (a.startsWith("X") || a.startsWith("T")) return tr("Alamat-X belum didukung. Minta alamat klasik (diawali r) dan Destination Tag-nya.")
        if (!a.startsWith("r")) return tr("Alamat XRP diawali huruf r.")
        return if (decodeAddress(a) == null) tr("Alamat XRP tidak valid (checksum salah atau ada huruf yang tertukar).") else null
    }

    /** "12,5" → 12500000 drop; null bila tidak valid atau lebih dari 6 desimal. */
    fun parseAmount(text: String): Long? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty() || t.count { it == '.' } > 1) return null
        return try {
            val v = BigDecimal(t)
            if (v.signum() <= 0 || v.scale() > DECIMALS) null else v.movePointRight(DECIMALS).longValueExact()
        } catch (_: Exception) { null }
    }

    fun format(drops: Long, maxFraction: Int = 6): String = EvmWallet.format(BigInteger.valueOf(drops), DECIMALS, maxFraction)

    // ------------------------------------------------------------------ transaksi Payment

    class Signed(val blobHex: String, val hash: String)

    /**
     * Membuat dan menandatangani Payment XRP. Semua field wajib: Account, Destination, Amount, Fee, Sequence,
     * LastLedgerSequence (transaksi kedaluwarsa bila tidak masuk ledger sebelum indeks ini), DestinationTag opsional.
     */
    fun signPayment(
        phrase: String, account: Int, destination: String, drops: Long, feeDrops: Long,
        sequence: Long, lastLedgerSequence: Long, destinationTag: Long?
    ): Signed {
        val kp = keyPair(phrase, account)
        val pub = compressedPublicKey(kp)
        val from = accountId(pub)
        val to = decodeAddress(destination) ?: error(tr("Alamat tujuan tidak valid"))
        val unsigned = serializePayment(from, to, drops, feeDrops, sequence, lastLedgerSequence, destinationTag, pub, null)
        val digest = sha512Half(hex("53545800") + unsigned)
        val sig = kp.sign(digest) // web3j: tanda tangan kanonis (S rendah)
        val der = derEncode(sig.r, sig.s)
        val signed = serializePayment(from, to, drops, feeDrops, sequence, lastLedgerSequence, destinationTag, pub, der)
        val hash = sha512Half(hex("54584E00") + signed)
        return Signed(signed.toHex().uppercase(), hash.toHex().uppercase())
    }

    /** Serialisasi biner kanonis: field diurutkan menurut (kode tipe, kode field). */
    fun serializePayment(
        from: ByteArray, to: ByteArray, drops: Long, feeDrops: Long, sequence: Long, lastLedgerSequence: Long,
        destinationTag: Long?, pubKey: ByteArray, signature: ByteArray?
    ): ByteArray {
        require(drops in 1..100_000_000_000_000_000L && feeDrops in 1..1_000_000_000L)
        val o = ByteArrayOutputStream()
        // UInt16 (tipe 1)
        o.fieldId(1, 2); o.u16(0) // TransactionType = Payment
        // UInt32 (tipe 2)
        o.fieldId(2, 2); o.u32(0x80000000L) // Flags = tfFullyCanonicalSig
        o.fieldId(2, 4); o.u32(sequence)
        destinationTag?.let { o.fieldId(2, 14); o.u32(it) }
        o.fieldId(2, 27); o.u32(lastLedgerSequence)
        // Amount (tipe 6)
        o.fieldId(6, 1); o.nativeAmount(drops)
        o.fieldId(6, 8); o.nativeAmount(feeDrops)
        // Blob (tipe 7)
        o.fieldId(7, 3); o.vl(pubKey) // SigningPubKey
        signature?.let { o.fieldId(7, 4); o.vl(it) } // TxnSignature
        // AccountID (tipe 8)
        o.fieldId(8, 1); o.vl(from) // Account
        o.fieldId(8, 3); o.vl(to) // Destination
        return o.toByteArray()
    }

    private fun ByteArrayOutputStream.fieldId(type: Int, field: Int) {
        when {
            type < 16 && field < 16 -> write((type shl 4) or field)
            type < 16 -> { write(type shl 4); write(field) }
            field < 16 -> { write(field); write(type) }
            else -> { write(0); write(type); write(field) }
        }
    }
    private fun ByteArrayOutputStream.u16(v: Int) { write((v shr 8) and 0xFF); write(v and 0xFF) }
    private fun ByteArrayOutputStream.u32(v: Long) { for (s in intArrayOf(24, 16, 8, 0)) write(((v shr s) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.nativeAmount(drops: Long) {
        val v = drops or 0x4000000000000000L // bit "positif", bukan IOU
        for (s in 56 downTo 0 step 8) write(((v shr s) and 0xFF).toInt())
    }
    private fun ByteArrayOutputStream.vl(b: ByteArray) {
        require(b.size <= 192) // cukup untuk kunci publik, tanda tangan DER, dan AccountID
        write(b.size); write(b)
    }

    private fun derEncode(r: BigInteger, s: BigInteger): ByteArray {
        fun int(x: BigInteger): ByteArray { val b = x.toByteArray(); return byteArrayOf(0x02, b.size.toByte()) + b }
        val body = int(r) + int(s)
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    // ------------------------------------------------------------------ util

    fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
    fun sha512Half(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-512").digest(b).copyOfRange(0, 32)
    private fun ripemd160(b: ByteArray): ByteArray = RIPEMD160Digest().run { update(b, 0, b.size); ByteArray(20).also { doFinal(it, 0) } }
    fun hex(s: String): ByteArray = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun base58(input: ByteArray): String {
        var n = BigInteger(1, input)
        val sb = StringBuilder()
        val base = BigInteger.valueOf(58)
        while (n.signum() > 0) { val qr = n.divideAndRemainder(base); sb.append(ALPHABET[qr[1].toInt()]); n = qr[0] }
        for (b in input) { if (b.toInt() == 0) sb.append(ALPHABET[0]) else break }
        return sb.reverse().toString()
    }

    private fun unbase58(s: String): ByteArray? {
        var n = BigInteger.ZERO
        for (ch in s) { val i = ALPHABET.indexOf(ch); if (i < 0) return null; n = n.multiply(BigInteger.valueOf(58)).add(BigInteger.valueOf(i.toLong())) }
        var bytes = n.toByteArray()
        if (bytes.size > 1 && bytes[0].toInt() == 0) bytes = bytes.copyOfRange(1, bytes.size)
        val zeros = s.takeWhile { it == ALPHABET[0] }.length
        return ByteArray(zeros) + bytes
    }
}
