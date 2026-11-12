package com.example.moneymanager.defi


import com.example.moneymanager.tr
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.security.keystore.UserNotAuthenticatedException
import android.util.Base64
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class VaultException(message: String, val needsAuth: Boolean = false, val invalidated: Boolean = false) : Exception(message)

/**
 * Brankas seed phrase.
 *
 * - Seed phrase dienkripsi AES-256-GCM dengan kunci di Android Keystore (hardware/TEE,
 *   StrongBox bila tersedia). Kunci tidak bisa diekspor dan hanya bisa dipakai setelah
 *   pengguna membuka dengan sidik jari/PIN/pola (berlaku [AUTH_VALIDITY_SECONDS] detik).
 * - Kunci hanya bisa dipakai saat perangkat tidak terkunci, dan hilang bila kunci layar dihapus.
 * - Ciphertext diikat ke alamat dompet lewat AAD; file dikecualikan dari backup/transfer perangkat.
 * - Tidak ada yang dikirim ke server, Firestore, maupun website.
 * - Satu brankas per akun DRACK ([uid]): data & kunci Keystore akun lain tidak bisa dipakai.
 */
class SecureVault(context: Context, private val uid: String) {
    private val app = context.applicationContext
    private val prefs = ScopedPrefs(app.getSharedPreferences(PREFS, Context.MODE_PRIVATE), DefiAccounts.prefix(uid))
    /** Kunci Keystore akun ini (dompet hasil migrasi tetap memakai kunci lama). */
    private val alias: String get() = prefs.getString(KEY_ALIAS, null) ?: newAlias
    private val newAlias: String get() = "drack_defi_vault_v2_$uid"

    val hasWallet: Boolean get() = prefs.contains(KEY_CT) && prefs.contains(KEY_ADDRESS)
    val address: String? get() = prefs.getString(KEY_ADDRESS, null)
    val accountIndex: Int get() = prefs.getInt(KEY_INDEX, 0)

    /** Wajib: perangkat punya kunci layar (PIN/pola/sandi) agar Keystore bisa mengikat autentikasi. */
    fun isDeviceSecure(): Boolean = (app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun existingKey(): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

    private fun newKey(): SecretKey {
        fun spec(strongBox: Boolean) = KeyGenParameterSpec.Builder(newAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setUserAuthenticationParameters(AUTH_VALIDITY_SECONDS, KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL)
                } else {
                    @Suppress("DEPRECATION")
                    setUserAuthenticationValidityDurationSeconds(AUTH_VALIDITY_SECONDS)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    setUnlockedDeviceRequired(true)
                    if (strongBox) setIsStrongBoxBacked(true)
                }
            }
            .build()
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                gen.init(spec(strongBox = true))
                return gen.generateKey()
            } catch (_: StrongBoxUnavailableException) {
                // Tidak ada chip StrongBox → TEE biasa
            } catch (_: java.security.ProviderException) {
                // Beberapa perangkat melempar ProviderException untuk StrongBox
            }
        }
        gen.init(spec(strongBox = false))
        return gen.generateKey()
    }

    private inline fun <T> keystoreOp(block: () -> T): T = try {
        block()
    } catch (e: UserNotAuthenticatedException) {
        throw VaultException(tr("Verifikasi sidik jari/PIN dulu."), needsAuth = true)
    } catch (e: KeyPermanentlyInvalidatedException) {
        throw VaultException(tr("Kunci keamanan perangkat berubah (mis. kunci layar diganti). Demi keamanan, impor ulang seed phrase."), invalidated = true)
    }

    /** Menyimpan seed phrase terenkripsi. Panggil SETELAH autentikasi berhasil. */
    fun save(phrase: String, index: Int, address: String) = keystoreOp {
        // Kunci baru untuk setiap dompet baru (hapus kunci lama akun ini, termasuk kunci hasil migrasi)
        keyStore().apply { deleteEntry(alias); deleteEntry(newAlias) }
        val key = newKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(address.lowercase().toByteArray(Charsets.US_ASCII))
        val plain = phrase.toByteArray(Charsets.UTF_8)
        val ct = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        val ok = prefs.edit()
            .putString(KEY_CT, Base64.encodeToString(ct, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_ADDRESS, address)
            .putInt(KEY_INDEX, index)
            .putLong(KEY_CREATED, System.currentTimeMillis())
            .putString(KEY_ALIAS, newAlias)
            .commit()
        if (!ok) throw VaultException(tr("Gagal menyimpan dompet ke penyimpanan perangkat."))
    }

    /**
     * Membuka seed phrase sebentar untuk [block] (menandatangani / menampilkan).
     * Buffer byte dihapus setelah selesai. Panggil SETELAH autentikasi berhasil.
     */
    fun <T> withPhrase(block: (String) -> T): T {
        val chars = decrypt()
        try { return block(String(chars.array(), 0, chars.limit())) } finally { wipe(chars) }
    }

    /** Sama seperti [withPhrase], untuk operasi suspend (SDK Kaspa). */
    suspend fun <T> withPhraseSuspend(block: suspend (String) -> T): T {
        val chars = decrypt()
        try { return block(String(chars.array(), 0, chars.limit())) } finally { wipe(chars) }
    }

    private fun decrypt(): CharBuffer = keystoreOp {
        val key = existingKey() ?: throw VaultException(tr("Dompet tidak ditemukan di perangkat ini."), invalidated = true)
        val ct = Base64.decode(prefs.getString(KEY_CT, null) ?: throw VaultException(tr("Dompet tidak ditemukan.")), Base64.NO_WRAP)
        val iv = Base64.decode(prefs.getString(KEY_IV, null) ?: throw VaultException(tr("Dompet rusak.")), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD((address ?: "").lowercase().toByteArray(Charsets.US_ASCII))
        val plain = try { cipher.doFinal(ct) } catch (e: javax.crypto.AEADBadTagException) {
            throw VaultException(tr("Data dompet tidak utuh (gagal verifikasi). Impor ulang seed phrase."), invalidated = true)
        }
        try { Charsets.UTF_8.decode(ByteBuffer.wrap(plain)) } finally { plain.fill(0) }
    }

    private fun wipe(buf: CharBuffer) { if (buf.hasArray()) buf.array().fill('\u0000') }

    /** Menghapus dompet dari perangkat (kunci Keystore + ciphertext). Tidak bisa dibatalkan. */
    fun delete() {
        val a = alias
        prefs.edit().clear().commit() // hanya data akun ini
        try { keyStore().deleteEntry(a) } catch (_: Exception) { }
    }

    companion object {
        const val AUTH_VALIDITY_SECONDS = 30
        private const val KEYSTORE = "AndroidKeyStore"
        /** Kunci Keystore dompet sebelum dompet per akun (dipakai dompet hasil migrasi). */
        const val LEGACY_ALIAS = "drack_defi_vault_v1"
        const val KEY_ALIAS = "alias"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val PREFS = "drack_defi_vault"
        private const val KEY_CT = "ct"
        private const val KEY_IV = "iv"
        private const val KEY_ADDRESS = "address"
        private const val KEY_INDEX = "index"
        private const val KEY_CREATED = "created"
    }
}
