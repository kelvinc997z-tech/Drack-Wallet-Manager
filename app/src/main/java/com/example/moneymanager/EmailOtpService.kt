package com.example.moneymanager

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Verifikasi OTP 6 digit yang dikirim ke email yang didaftarkan.
 *
 * Alur:
 * 1. Akun dibuat lebih dulu lewat [MainViewModel.signUpWithEmail] (logika lama, tidak diubah),
 *    sehingga pengguna sudah terautentikasi saat OTP dikirim.
 * 2. [sendOtp] membuat kode acak (SecureRandom), menyimpan HANYA hash-nya (SHA-256 + salt)
 *    beserta masa berlaku & jumlah percobaan di `users/{uid}/private/emailOtp`,
 *    lalu mengantrekan email ke koleksi `mail` dengan format ekstensi resmi Firebase
 *    "Trigger Email from Firestore" → email terkirim ke alamat yang didaftarkan.
 * 3. [verify] mencocokkan hash, mengecek kedaluwarsa & batas percobaan, lalu menandai
 *    profil `users/{uid}` sebagai `emailOtpVerified = true`.
 *
 * Bila layanan Firebase tidak tersedia di perangkat (mis. build tanpa konfigurasi Firebase),
 * service jatuh ke [Delivery.Demo]: kode ditampilkan lewat notifikasi in-app supaya alur
 * tetap bisa diuji. Mode ini diberi label jelas di UI.
 */
class EmailOtpService(private val context: Context) {

    sealed interface Delivery {
        /** Email berisi kode telah diantrekan ke alamat tujuan. */
        data class Sent(val email: String) : Delivery
        /** Firebase tidak tersedia: kode ditampilkan langsung (hanya untuk pengujian). */
        data class Demo(val code: String) : Delivery
    }

    sealed interface VerifyResult {
        object Success : VerifyResult
        data class Wrong(val attemptsLeft: Int) : VerifyResult
        object Expired : VerifyResult
        object TooManyAttempts : VerifyResult
        data class Error(val message: String) : VerifyResult
    }

    private val random = SecureRandom()

    // State lokal: dipakai untuk mode demo dan sebagai cadangan bila pembacaan Firestore gagal sementara.
    private var localHash: String? = null
    private var localSalt: String? = null
    private var localExpiresAt: Long = 0L
    private var localAttempts: Int = 0

    private val auth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }

    private val db: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        } catch (_: Exception) {
            null
        }

    val isFirebaseAvailable: Boolean get() = auth != null && db != null

    suspend fun sendOtp(email: String, displayName: String): Result<Delivery> = runCatching {
        val code = (0 until OTP_LENGTH).joinToString("") { random.nextInt(10).toString() }
        val salt = ByteArray(16).also { random.nextBytes(it) }.toHex()
        val hash = sha256("$salt:$code")
        val expiresAt = System.currentTimeMillis() + OTP_TTL_MS

        localHash = hash
        localSalt = salt
        localExpiresAt = expiresAt
        localAttempts = 0

        val user = auth?.currentUser
        val firestore = db
        if (user == null || firestore == null) {
            return@runCatching Delivery.Demo(code)
        }

        // Pakai email dari akun Firebase (sudah dinormalisasi) agar cocok dengan aturan keamanan `mail`.
        val recipient = user.email ?: email

        withTimeout(NETWORK_TIMEOUT_MS) {
            firestore.collection("users").document(user.uid)
                .collection("private").document("emailOtp")
                .set(
                    mapOf(
                        "codeHash" to hash,
                        "salt" to salt,
                        "expiresAt" to expiresAt,
                        "attempts" to 0,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()

            firestore.collection("mail").add(
                mapOf(
                    "to" to recipient,
                    "message" to mapOf(
                        "subject" to "Kode Verifikasi DRACK Wallet: $code",
                        "text" to buildText(displayName, code),
                        "html" to buildHtml(displayName, code)
                    )
                )
            ).await()
        }
        Delivery.Sent(recipient)
    }

    suspend fun verify(input: String): VerifyResult {
        val user = auth?.currentUser
        val firestore = db

        if (user == null || firestore == null) return verifyLocal(input)

        return try {
            withTimeout(NETWORK_TIMEOUT_MS) {
                val ref = firestore.collection("users").document(user.uid)
                    .collection("private").document("emailOtp")
                val snap = ref.get().await()
                if (!snap.exists()) return@withTimeout verifyLocal(input)

                val hash = snap.getString("codeHash").orEmpty()
                val salt = snap.getString("salt").orEmpty()
                val expiresAt = snap.getLong("expiresAt") ?: 0L
                val attempts = (snap.getLong("attempts") ?: 0L).toInt()

                when {
                    attempts >= MAX_ATTEMPTS -> VerifyResult.TooManyAttempts
                    System.currentTimeMillis() > expiresAt -> VerifyResult.Expired
                    MessageDigest.isEqual(sha256("$salt:$input").toByteArray(), hash.toByteArray()) -> {
                        ref.delete().await()
                        firestore.collection("users").document(user.uid)
                            .set(
                                mapOf(
                                    "email" to (user.email ?: ""),
                                    "emailOtpVerified" to true,
                                    "emailOtpVerifiedAt" to System.currentTimeMillis()
                                ),
                                SetOptions.merge()
                            ).await()
                        VerifyResult.Success
                    }
                    else -> {
                        ref.update("attempts", attempts + 1).await()
                        VerifyResult.Wrong(attemptsLeft = (MAX_ATTEMPTS - attempts - 1).coerceAtLeast(0))
                    }
                }
            }
        } catch (e: Exception) {
            VerifyResult.Error(e.localizedMessage ?: "Gagal memverifikasi kode. Periksa koneksi internet Anda.")
        }
    }

    private fun verifyLocal(input: String): VerifyResult {
        val hash = localHash ?: return VerifyResult.Expired
        val salt = localSalt ?: return VerifyResult.Expired
        return when {
            localAttempts >= MAX_ATTEMPTS -> VerifyResult.TooManyAttempts
            System.currentTimeMillis() > localExpiresAt -> VerifyResult.Expired
            sha256("$salt:$input") == hash -> {
                localHash = null
                VerifyResult.Success
            }
            else -> {
                localAttempts++
                VerifyResult.Wrong(attemptsLeft = (MAX_ATTEMPTS - localAttempts).coerceAtLeast(0))
            }
        }
    }

    private fun buildText(name: String, code: String) = """
        Halo ${name.ifBlank { "Pengguna DRACK" }},

        Kode verifikasi akun DRACK Wallet Anda adalah: $code

        Kode berlaku selama ${OTP_TTL_MS / 60_000} menit. Jangan bagikan kode ini kepada siapa pun,
        termasuk pihak yang mengaku dari DRACK Wallet.

        Jika Anda tidak merasa mendaftar, abaikan email ini.
    """.trimIndent()

    private fun buildHtml(name: String, code: String): String {
        val safeName = name.ifBlank { "Pengguna DRACK" }
            .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        return """
            <div style="font-family:Arial,sans-serif;max-width:420px;margin:auto;padding:24px;background:#0E1A2E;border-radius:18px;color:#ffffff">
              <h2 style="margin:0 0 8px">DRACK Wallet</h2>
              <p style="color:#C3D3E6">Halo $safeName, gunakan kode berikut untuk memverifikasi email Anda:</p>
              <div style="font-size:32px;letter-spacing:10px;font-weight:bold;text-align:center;padding:16px;background:#14263F;border-radius:14px;color:#5BE6A8">$code</div>
              <p style="color:#C3D3E6;font-size:12px">Berlaku ${OTP_TTL_MS / 60_000} menit. Jangan bagikan kode ini kepada siapa pun.</p>
            </div>
        """.trimIndent()
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    companion object {
        const val OTP_LENGTH = 6
        const val OTP_TTL_MS = 10 * 60_000L
        const val MAX_ATTEMPTS = 5
        const val RESEND_COOLDOWN_S = 60
        private const val NETWORK_TIMEOUT_MS = 15_000L
    }
}
