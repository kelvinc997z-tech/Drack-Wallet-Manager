package com.example.moneymanager.defi


import com.example.moneymanager.tr
import org.bouncycastle.crypto.digests.SHA512Digest
import org.bouncycastle.crypto.macs.HMac
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.web3j.crypto.MnemonicUtils
import java.io.ByteArrayOutputStream
import java.math.BigInteger

/**
 * Dompet Solana (non-kustodian), kompatibel dengan Phantom/Solflare/Backpack:
 * seed phrase BIP39 → SLIP-0010 Ed25519 jalur m/44'/501'/{akun}'/0'.
 * Kriptografi: BouncyCastle (Ed25519, HMAC-SHA512) + web3j (BIP39) — tanpa kripto buatan sendiri.
 * Diverifikasi terhadap SDK resmi @solana/web3.js (lihat docs/defi-wallet.md).
 */
object SolanaWallet {
    const val DECIMALS = 9 // 1 SOL = 1.000.000.000 lamport
    const val SIGNATURE_FEE_LAMPORTS = 5_000L
    private val SYSTEM_PROGRAM = ByteArray(32) // 11111111111111111111111111111111

    fun path(account: Int) = "m/44'/501'/$account'/0'"

    /** SLIP-0010 (ed25519, semua indeks hardened). Mengembalikan 32 byte seed kunci privat. */
    fun deriveSeed(bip39Seed: ByteArray, path: IntArray): ByteArray {
        var i = hmac("ed25519 seed".toByteArray(Charsets.US_ASCII), bip39Seed)
        for (index in path) {
            val data = ByteArray(37)
            data[0] = 0
            System.arraycopy(i, 0, data, 1, 32)
            val hardened = index or HARDENED
            data[33] = (hardened ushr 24).toByte(); data[34] = (hardened ushr 16).toByte()
            data[35] = (hardened ushr 8).toByte(); data[36] = hardened.toByte()
            val chain = i.copyOfRange(32, 64)
            i.fill(0)
            i = hmac(chain, data)
            chain.fill(0); data.fill(0)
        }
        return i.copyOfRange(0, 32).also { i.fill(0) }
    }

    private const val HARDENED = 0x80000000.toInt()

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray {
        val mac = HMac(SHA512Digest())
        mac.init(KeyParameter(key))
        mac.update(data, 0, data.size)
        return ByteArray(64).also { mac.doFinal(it, 0) }
    }

    /** Seed kunci untuk akun ke-[account] dari seed phrase (sudah dinormalisasi). */
    fun keySeed(phrase: String, account: Int): ByteArray {
        val seed = MnemonicUtils.generateSeed(phrase, "")
        return try { deriveSeed(seed, intArrayOf(44, 501, account, 0)) } finally { seed.fill(0) }
    }

    fun publicKey(keySeed: ByteArray): ByteArray = Ed25519PrivateKeyParameters(keySeed, 0).generatePublicKey().encoded

    fun address(phrase: String, account: Int): String {
        val s = keySeed(phrase, account)
        return try { Base58.encode(publicKey(s)) } finally { s.fill(0) }
    }

    /** null bila valid; selain itu pesan kesalahan. */
    fun checkAddress(input: String): String? {
        val s = input.trim()
        if (s.length !in 32..44) return tr("Alamat Solana berisi 32–44 karakter Base58.")
        val bytes = try { Base58.decode(s) } catch (_: IllegalArgumentException) { return tr("Alamat mengandung karakter yang tidak valid.") }
        if (bytes.size != 32) return tr("Alamat Solana tidak valid.")
        if (bytes.all { it == 0.toByte() }) return tr("Alamat program sistem tidak bisa menerima transfer.")
        return null
    }

    private fun shortVec(out: ByteArrayOutputStream, value: Int) {
        var v = value
        while (true) {
            var b = v and 0x7f
            v = v ushr 7
            if (v == 0) { out.write(b); return }
            b = b or 0x80
            out.write(b)
        }
    }

    /** Pesan transaksi (legacy) berisi satu instruksi SystemProgram.transfer. */
    fun transferMessage(from: ByteArray, to: ByteArray, lamports: Long, recentBlockhash: ByteArray): ByteArray {
        require(from.size == 32 && to.size == 32 && recentBlockhash.size == 32)
        require(!from.contentEquals(to)) { tr("Tidak bisa mengirim ke alamat sendiri") }
        require(lamports > 0)
        val out = ByteArrayOutputStream()
        out.write(1); out.write(0); out.write(1)          // header: 1 penanda tangan, 0 ro-signed, 1 ro-unsigned (program)
        shortVec(out, 3)
        out.write(from); out.write(to); out.write(SYSTEM_PROGRAM)
        out.write(recentBlockhash)
        shortVec(out, 1)                                  // 1 instruksi
        out.write(2)                                      // programIdIndex = SystemProgram
        shortVec(out, 2); out.write(0); out.write(1)      // akun: from (signer, writable), to (writable)
        val data = ByteArray(12)
        data[0] = 2                                       // SystemInstruction::Transfer (u32 LE)
        for (k in 0 until 8) data[4 + k] = (lamports ushr (8 * k)).toByte()
        shortVec(out, data.size); out.write(data)
        return out.toByteArray()
    }

    data class Signed(val raw: ByteArray, val signature: String, val message: ByteArray)

    /** Menandatangani transfer SOL; tanda tangan diverifikasi ulang sebelum dikembalikan. */
    fun signTransfer(phrase: String, account: Int, expectedFrom: String, to: String, lamports: Long, recentBlockhash: String): Signed {
        val seed = keySeed(phrase, account)
        try {
            val priv = Ed25519PrivateKeyParameters(seed, 0)
            val pub = priv.generatePublicKey().encoded
            check(Base58.encode(pub) == expectedFrom) { tr("Kunci tidak cocok dengan alamat dompet") }
            val msg = transferMessage(pub, Base58.decode(to), lamports, Base58.decode(recentBlockhash))
            val signer = Ed25519Signer().apply { init(true, priv); update(msg, 0, msg.size) }
            val sig = signer.generateSignature()
            val verifier = Ed25519Signer().apply { init(false, Ed25519PublicKeyParameters(pub, 0)); update(msg, 0, msg.size) }
            check(verifier.verifySignature(sig)) { tr("Verifikasi tanda tangan gagal") }
            val tx = ByteArrayOutputStream().apply { shortVec(this, 1); write(sig); write(msg) }.toByteArray()
            return Signed(tx, Base58.encode(sig), msg)
        } finally {
            seed.fill(0)
        }
    }

    fun parseAmount(input: String): Long? = EvmWallet.parseAmount(input, DECIMALS)?.takeIf { it.bitLength() < 63 }?.toLong()
    fun format(lamports: Long, maxFraction: Int = 6) = EvmWallet.format(BigInteger.valueOf(lamports), DECIMALS, maxFraction)
}

/** Base58 (alfabet Bitcoin) untuk alamat, blockhash, dan tanda tangan Solana. */
object Base58 {
    private const val ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val INDEX = IntArray(128) { -1 }.also { idx -> ALPHABET.forEachIndexed { i, c -> idx[c.code] = i } }

    fun encode(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val zeros = input.takeWhile { it == 0.toByte() }.size
        var n = BigInteger(1, input)
        val sb = StringBuilder()
        val base = BigInteger.valueOf(58)
        while (n.signum() > 0) {
            val (q, r) = n.divideAndRemainder(base)
            sb.append(ALPHABET[r.toInt()])
            n = q
        }
        repeat(zeros) { sb.append('1') }
        return sb.reverse().toString()
    }

    fun decode(input: String): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        var n = BigInteger.ZERO
        val base = BigInteger.valueOf(58)
        for (c in input) {
            val d = if (c.code < 128) INDEX[c.code] else -1
            require(d >= 0) { tr("Karakter Base58 tidak valid: {0}", c) }
            n = n.multiply(base).add(BigInteger.valueOf(d.toLong()))
        }
        val bytes = n.toByteArray().let { if (it.size > 1 && it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
        val zeros = input.takeWhile { it == '1' }.length
        val body = if (n.signum() == 0) ByteArray(0) else bytes
        return ByteArray(zeros) + body
    }
}
