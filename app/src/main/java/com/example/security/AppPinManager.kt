package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/**
 * PIN aplikasi 6 digit (alternatif/pendamping sidik jari).
 *
 * - PIN tidak pernah disimpan: yang disimpan hanya PBKDF2-HMAC-SHA256 (salt acak, 150.000 iterasi)
 *   yang lalu di-HMAC dengan kunci rahasia di Android Keystore ("pepper"). Salinan data aplikasi
 *   tanpa perangkatnya tidak bisa dipakai untuk menebak PIN secara offline.
 * - Percobaan salah dibatasi: setiap 5 kali salah aplikasi menunggu makin lama (30 dtk → 1 jam).
 * - Perbandingan hash memakai waktu konstan.
 */
object AppPinManager {
    const val PIN_LENGTH = 6
    private const val PREFS = "drack_app_pin"
    private const val KEY_HASH = "hash"
    private const val KEY_SALT = "salt"
    private const val KEY_ITER = "iter"
    private const val KEY_FAILS = "fails"
    private const val KEY_LOCK_UNTIL = "lock_until"
    private const val ITERATIONS = 150_000
    private const val PEPPER_ALIAS = "drack_app_pin_pepper_v1"
    private val LOCK_STEPS_MS = longArrayOf(30_000, 60_000, 5 * 60_000, 15 * 60_000, 60 * 60_000)

    sealed interface Result {
        object Ok : Result
        data class Wrong(val attemptsBeforeLock: Int) : Result
        data class Locked(val remainingMs: Long) : Result
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isSet(c: Context): Boolean = prefs(c).contains(KEY_HASH)

    /** PIN mudah ditebak (angka sama semua, berurutan, atau pola umum). */
    fun isWeak(pin: String): Boolean {
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) return true
        if (pin.all { it == pin[0] }) return true
        val asc = (0 until PIN_LENGTH - 1).all { pin[it + 1] - pin[it] == 1 }
        val desc = (0 until PIN_LENGTH - 1).all { pin[it] - pin[it + 1] == 1 }
        return asc || desc || pin in setOf("123123", "121212", "112233", "000111", "696969", "101010", "123321", "147258", "159753")
    }

    suspend fun setPin(c: Context, pin: String) = withContext(Dispatchers.Default) {
        require(pin.length == PIN_LENGTH && pin.all { it.isDigit() })
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt, ITERATIONS)
        val ok = prefs(c).edit()
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putInt(KEY_ITER, ITERATIONS)
            .putInt(KEY_FAILS, 0)
            .putLong(KEY_LOCK_UNTIL, 0)
            .commit()
        check(ok) { "Gagal menyimpan PIN" }
    }

    /** Sisa waktu tunggu (ms) bila sedang dikunci karena terlalu banyak salah. */
    fun lockRemainingMs(c: Context): Long = (prefs(c).getLong(KEY_LOCK_UNTIL, 0) - System.currentTimeMillis()).coerceAtLeast(0)

    suspend fun verify(c: Context, pin: String): Result = withContext(Dispatchers.Default) {
        val p = prefs(c)
        lockRemainingMs(c).takeIf { it > 0 }?.let { return@withContext Result.Locked(it) }
        val stored = p.getString(KEY_HASH, null) ?: return@withContext Result.Wrong(5)
        val salt = Base64.decode(p.getString(KEY_SALT, "") ?: "", Base64.NO_WRAP)
        val iter = p.getInt(KEY_ITER, ITERATIONS)
        val ok = MessageDigest.isEqual(derive(pin, salt, iter), Base64.decode(stored, Base64.NO_WRAP))
        if (ok) {
            p.edit().putInt(KEY_FAILS, 0).putLong(KEY_LOCK_UNTIL, 0).commit()
            Result.Ok
        } else {
            val fails = p.getInt(KEY_FAILS, 0) + 1
            val edit = p.edit().putInt(KEY_FAILS, fails)
            if (fails % 5 == 0) {
                val wait = LOCK_STEPS_MS[(fails / 5 - 1).coerceAtMost(LOCK_STEPS_MS.size - 1)]
                edit.putLong(KEY_LOCK_UNTIL, System.currentTimeMillis() + wait).commit()
                Result.Locked(wait)
            } else {
                edit.commit()
                Result.Wrong(5 - fails % 5)
            }
        }
    }

    /** Menghapus PIN (panggil setelah PIN lama diverifikasi atau saat keluar akun/reset). */
    fun clear(c: Context) {
        prefs(c).edit().clear().commit()
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val pinBytes = pin.toByteArray(Charsets.UTF_8)
        val gen = PKCS5S2ParametersGenerator(SHA256Digest())
        gen.init(pinBytes, salt, iterations)
        val stretched = (gen.generateDerivedMacParameters(256) as KeyParameter).key
        pinBytes.fill(0)
        return try {
            Mac.getInstance("HmacSHA256").run { init(pepperKey()); doFinal(stretched) }
        } finally {
            stretched.fill(0)
        }
    }

    /** Kunci HMAC di Android Keystore (tidak bisa diekspor). */
    private fun pepperKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(PEPPER_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(PEPPER_ALIAS, KeyProperties.PURPOSE_SIGN).build())
        return gen.generateKey()
    }
}
