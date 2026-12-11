package com.example.moneymanager

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Enkripsi file cadangan dengan kata sandi (.drack).
 *
 * Format biner (big-endian):
 *   "DRACKENC" (8 byte) | versi (1) | iterasi PBKDF2 (4) | salt (16) | IV (12) | ciphertext AES-256-GCM (+ tag 16 byte)
 * Header (magic..IV) dipakai sebagai AAD, jadi perubahan header ikut menggagalkan dekripsi.
 * Kunci: PBKDF2WithHmacSHA256 dari kata sandi. File .json lama (tanpa header ini) tetap bisa dipulihkan.
 */
object BackupCrypto {
    private val MAGIC = "DRACKENC".toByteArray(Charsets.US_ASCII)
    private const val VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    const val DEFAULT_ITERATIONS = 210_000
    private const val MAX_ITERATIONS = 2_000_000
    private const val HEADER_LEN = 8 + 1 + 4 + SALT_LEN + IV_LEN
    const val MIN_PASSWORD = 8

    class WrongPasswordException : Exception("Kata sandi salah atau file rusak.")
    class UnsupportedFormatException(msg: String) : Exception(msg)

    /** True bila [data] berawalan header file terenkripsi DRACK. */
    fun isEncrypted(data: ByteArray): Boolean =
        data.size >= MAGIC.size && MAGIC.indices.all { data[it] == MAGIC[it] }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        try {
            val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(raw, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun encrypt(plain: ByteArray, password: CharArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(rnd::nextBytes)
        val iv = ByteArray(IV_LEN).also(rnd::nextBytes)
        val header = ByteBuffer.allocate(HEADER_LEN)
            .put(MAGIC).put(VERSION).putInt(iterations).put(salt).put(iv).array()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    /** @throws WrongPasswordException kata sandi salah / data diubah; [UnsupportedFormatException] bila versi tak dikenal. */
    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        if (!isEncrypted(data) || data.size < HEADER_LEN + TAG_BITS / 8) throw UnsupportedFormatException("File cadangan terenkripsi rusak atau terpotong.")
        val buf = ByteBuffer.wrap(data)
        buf.position(MAGIC.size)
        val version = buf.get()
        if (version != VERSION) throw UnsupportedFormatException("Versi file cadangan ini lebih baru. Perbarui aplikasi DRACK.")
        val iterations = buf.getInt()
        if (iterations !in 1..MAX_ITERATIONS) throw UnsupportedFormatException("File cadangan terenkripsi rusak.")
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(data, 0, HEADER_LEN)
        return try {
            cipher.doFinal(data, HEADER_LEN, data.size - HEADER_LEN)
        } catch (_: AEADBadTagException) {
            throw WrongPasswordException()
        }
    }
}
