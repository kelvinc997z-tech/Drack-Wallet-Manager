package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Kunci enkripsi database lokal. 32 byte acak, disimpan hanya dalam bentuk terbungkus (AES-GCM) dengan kunci
 * Android Keystore yang tidak bisa diekspor. Salinan berkas aplikasi tanpa perangkatnya tidak bisa dibuka.
 *
 * Mengembalikan null (bukan melempar) bila Keystore bermasalah; pemanggil lalu memakai jalur lama tanpa enkripsi.
 * Kunci terbungkus yang sudah ada TIDAK PERNAH ditimpa: kegagalan sementara tidak boleh membuang kunci yang sehat.
 */
object DbKeyStore {
    private const val PREFS = "drack_db_key"
    private const val WRAP_ALIAS = "drack_db_wrap_v1"
    private const val K_IV = "iv"
    private const val K_CT = "ct"

    /** Passphrase mentah untuk SQLCipher dalam bentuk x'<64 hex>' (tanpa PBKDF2 per pembukaan). */
    fun passphrase(c: Context): ByteArray? = runCatching {
        val p = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ct = p.getString(K_CT, null)
        val raw: ByteArray = if (ct != null) {
            val iv = Base64.decode(p.getString(K_IV, "") ?: "", Base64.NO_WRAP)
            unwrap(iv, Base64.decode(ct, Base64.NO_WRAP))
        } else {
            val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val (iv, wrapped) = wrap(fresh)
            val ok = p.edit()
                .putString(K_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(K_CT, Base64.encodeToString(wrapped, Base64.NO_WRAP))
                .commit()
            check(ok) { "Kunci database gagal disimpan" }
            fresh
        }
        toPassphrase(raw)
    }.getOrNull()

    internal fun toPassphrase(raw: ByteArray): ByteArray {
        require(raw.size == 32)
        val sb = StringBuilder("x'")
        raw.forEach { sb.append("%02x".format(it)) }
        return sb.append('\'').toString().toByteArray(Charsets.US_ASCII)
    }

    private fun wrapKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(WRAP_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(WRAP_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun wrap(raw: ByteArray): Pair<ByteArray, ByteArray> {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrapKey()) }
        return c.iv to c.doFinal(raw)
    }

    private fun unwrap(iv: ByteArray, ct: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, wrapKey(), GCMParameterSpec(128, iv)) }
        return c.doFinal(ct)
    }
}
