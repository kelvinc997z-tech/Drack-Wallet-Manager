package com.example.moneymanager

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Verifikasi OTP 6 digit yang dikirim ke email yang didaftarkan.
 *
 * Alur utama (server OTP di Cloudflare Worker `otp-worker/`, kode dikirim lewat Resend):
 * - [sendOtp] → POST {OTP_API_URL}/otp/request dengan ID token Firebase: kode dibuat & di-hash di server, lalu dikirim email.
 * - [verify] → POST {OTP_API_URL}/otp/verify: bila benar, server menandai akun `emailVerified = true` (Firebase Auth admin),
 *   sehingga verifikasi tidak bisa dipalsukan dari aplikasi. Kode tidak pernah disimpan di perangkat.
 *
 * Alur lama:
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
        /** Email berisi kode telah diantrekan ke koleksi `mail` (dokumen [mailDocId]). */
        data class Sent(val email: String, val mailDocId: String) : Delivery
        /**
         * Antrean OTP tidak bisa dipakai (mis. aturan Firestore belum di-deploy), jadi dikirim
         * email verifikasi bawaan Firebase berisi tautan — tidak butuh ekstensi/SMTP apa pun.
         */
        data class LinkSent(val email: String) : Delivery
        /** Firebase tidak tersedia: kode ditampilkan langsung (hanya untuk pengujian). */
        data class Demo(val code: String) : Delivery
    }

    /** Status pengiriman email OTP oleh ekstensi Trigger Email. */
    enum class MailStatus { Delivered, Failed, Unknown }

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

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).callTimeout(35, TimeUnit.SECONDS).build()
    }

    /** Hasil panggilan server OTP: kode HTTP + isi JSON. */
    private class ServerReply(val status: Int, val body: JSONObject) {
        val errorMessage: String? get() = body.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
    }

    /** POST ke Worker OTP dengan ID token Firebase pengguna. */
    private suspend fun postServer(path: String, payload: JSONObject = JSONObject()): ServerReply {
        val user = auth?.currentUser ?: throw IllegalStateException(tr("Sesi pendaftaran berakhir. Silakan masuk lagi."))
        val idToken = withTimeout(NETWORK_TIMEOUT_MS) { user.getIdToken(false).await() }.token
            ?: throw IllegalStateException(tr("Sesi tidak valid. Silakan masuk lagi."))
        return withContext(Dispatchers.IO) {
            val req = Request.Builder().url(OTP_API_URL.trimEnd('/') + path)
                .header("Authorization", "Bearer $idToken")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            try {
                http.newCall(req).execute().use { res ->
                    val text = res.body?.string().orEmpty()
                    ServerReply(res.code, runCatching { JSONObject(text) }.getOrDefault(JSONObject()))
                }
            } catch (e: java.io.IOException) {
                throw IllegalStateException(tr("Server verifikasi tidak terjangkau. Periksa koneksi internet Anda."))
            }
        }
    }

    /** Kirim OTP lewat server (Resend). */
    private suspend fun sendViaServer(fallbackEmail: String): Delivery {
        val r = postServer("/otp/request")
        if (r.status != 200) throw IllegalStateException(r.errorMessage ?: tr("Gagal mengirim kode verifikasi (HTTP {0}).", r.status))
        val to = r.body.optString("email").ifBlank { fallbackEmail }
        return if (r.body.optBoolean("alreadyVerified")) Delivery.LinkSent(to) else Delivery.Sent(to, SERVER_SENT)
    }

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

        // Utama: OTP dari server (Cloudflare Worker) lewat Resend
        if (EMAIL_VERIFICATION_ENABLED) return@runCatching sendViaServer(recipient)

        val otpRef = firestore.collection("users").document(user.uid).collection("private").document("emailOtp")
        try {
            val mailId = withTimeout(NETWORK_TIMEOUT_MS) {
                // createdAt = waktu server: aturan Firestore membatasi 1 kode per 60 detik
                otpRef.set(
                    mapOf(
                        "codeHash" to hash,
                        "salt" to salt,
                        "expiresAt" to expiresAt,
                        "attempts" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "used" to false
                    )
                ).await()
                val createdAt = otpRef.get(Source.SERVER).await().getTimestamp("createdAt")
                    ?: throw IllegalStateException(tr("Waktu server tidak tersedia"))
                val millis = createdAt.seconds * 1000 + createdAt.nanoseconds / 1_000_000
                // Satu email per kode; isi email tetap (hanya kode yang berubah) sesuai aturan keamanan
                val id = "${user.uid}_$millis"
                firestore.collection("mail").document(id).set(
                    mapOf(
                        "to" to recipient,
                        "message" to mapOf(
                            "subject" to tr("Kode Verifikasi DRACK Wallet: {0}", code),
                            "html" to OTP_HTML_PREFIX + code + OTP_HTML_SUFFIX
                        )
                    )
                ).await()
                id
            }
            Delivery.Sent(recipient, mailId)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && recentlySent(otpRef)) {
                throw IllegalStateException(tr("Tunggu 1 menit sebelum meminta kode baru."))
            }
            withTimeout(NETWORK_TIMEOUT_MS) { user.sendEmailVerification().await() }
            Delivery.LinkSent(recipient)
        } catch (e: Exception) {
            // Firestore menolak/gagal (aturan belum di-deploy, database salah, offline, dll.):
            // pakai email verifikasi bawaan Firebase supaya pengguna tetap bisa menyelesaikan pendaftaran.
            withTimeout(NETWORK_TIMEOUT_MS) { user.sendEmailVerification().await() }
            Delivery.LinkSent(recipient)
        }
    }

    /** true bila kode sebelumnya dibuat kurang dari 60 detik lalu (dibatasi aturan Firestore). */
    private suspend fun recentlySent(ref: com.google.firebase.firestore.DocumentReference): Boolean = try {
        val ts = withTimeout(NETWORK_TIMEOUT_MS) { ref.get().await() }.getTimestamp("createdAt")
        ts != null && System.currentTimeMillis() - ts.toDate().time < 60_000
    } catch (_: Exception) { false }

    /**
     * Menunggu ekstensi "Trigger Email" memproses email OTP. Ekstensi menulis `delivery.state`
     * (SUCCESS / ERROR) ke dokumen `mail`. Bila ekstensi belum terpasang, field itu tidak pernah
     * muncul → [MailStatus.Unknown] setelah [timeoutMs].
     */
    suspend fun awaitMailDelivery(mailDocId: String, timeoutMs: Long = 25_000L): MailStatus {
        if (mailDocId == SERVER_SENT) return MailStatus.Delivered // Resend sudah menerima email saat fungsi selesai
        val firestore = db ?: return MailStatus.Unknown
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                val snap = withTimeout(NETWORK_TIMEOUT_MS) { firestore.collection("mail").document(mailDocId).get().await() }
                when (snap.getString("delivery.state")) {
                    "SUCCESS" -> return MailStatus.Delivered
                    "ERROR" -> return MailStatus.Failed
                }
            } catch (_: Exception) {
                // Tidak bisa membaca status (mis. aturan lama tanpa izin baca) — terus tunggu hingga batas waktu.
            }
            kotlinx.coroutines.delay(3_000L)
        }
        return MailStatus.Unknown
    }

    /** Kirim email verifikasi bawaan Firebase (berisi tautan). Mengembalikan alamat tujuan. */
    suspend fun sendVerificationLink(): Result<String> = runCatching {
        val user = auth?.currentUser ?: error(tr("Sesi pendaftaran berakhir. Silakan daftar atau masuk lagi."))
        withTimeout(NETWORK_TIMEOUT_MS) { user.sendEmailVerification().await() }
        user.email.orEmpty()
    }.recoverCatching { e ->
        if (e is com.google.firebase.FirebaseTooManyRequestsException) {
            throw IllegalStateException(tr("Terlalu sering meminta email. Tunggu beberapa menit lalu coba lagi."))
        }
        throw e
    }

    /** true bila pengguna sudah mengklik tautan verifikasi Firebase. */
    suspend fun isEmailVerified(): Boolean = try {
        val user = auth?.currentUser
        if (user == null) false
        else {
            withTimeout(NETWORK_TIMEOUT_MS) { user.reload().await() }
            auth?.currentUser?.isEmailVerified == true
        }
    } catch (_: Exception) {
        false
    }

    suspend fun verify(input: String): VerifyResult {
        val user = auth?.currentUser
        val firestore = db

        if (user == null || firestore == null) return verifyLocal(input)

        // Utama: verifikasi di server; bila benar, server menandai akun emailVerified = true
        if (EMAIL_VERIFICATION_ENABLED) {
            return try {
                val r = postServer("/otp/verify", JSONObject().put("code", input))
                if (r.status != 200) return VerifyResult.Error(r.errorMessage ?: tr("Gagal memverifikasi kode (HTTP {0}).", r.status))
                if (r.body.optBoolean("verified")) {
                    // Muat ulang status akun & token agar emailVerified = true langsung terbaca
                    runCatching { withTimeout(NETWORK_TIMEOUT_MS) { user.reload().await(); user.getIdToken(true).await() } }
                    VerifyResult.Success
                } else when (r.body.optString("reason")) {
                    "wrong" -> VerifyResult.Wrong(attemptsLeft = r.body.optInt("attemptsLeft", 0))
                    "locked" -> VerifyResult.TooManyAttempts
                    else -> VerifyResult.Expired
                }
            } catch (e: Exception) {
                VerifyResult.Error(e.localizedMessage ?: tr("Gagal memverifikasi kode. Periksa koneksi internet Anda."))
            }
        }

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
                    snap.getBoolean("used") == true -> VerifyResult.Expired
                    attempts >= MAX_ATTEMPTS -> VerifyResult.TooManyAttempts
                    System.currentTimeMillis() > expiresAt -> VerifyResult.Expired
                    MessageDigest.isEqual(sha256("$salt:$input").toByteArray(), hash.toByteArray()) -> {
                        // Tandai terpakai (dokumen tidak boleh dihapus agar jeda kirim ulang tidak bisa diakali)
                        ref.update("used", true).await()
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
            VerifyResult.Error(e.localizedMessage ?: tr("Gagal memverifikasi kode. Periksa koneksi internet Anda."))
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

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    companion object {
        const val OTP_LENGTH = 6

        // Isi email OTP TETAP — harus sama persis dengan aturan `mail` di firestore.rules.
        // Tanpa nama/teks dari pengguna, sehingga antrean email tidak bisa dipakai untuk phishing.
        const val OTP_HTML_PREFIX = "<div style=\"font-family:Arial,sans-serif;max-width:420px;margin:auto;padding:24px;background:#0E1A2E;border-radius:18px;color:#ffffff\"><h2 style=\"margin:0 0 8px\">DRACK Wallet</h2><p style=\"color:#C3D3E6\">Gunakan kode berikut untuk memverifikasi email Anda:</p><div style=\"font-size:32px;letter-spacing:10px;font-weight:bold;text-align:center;padding:16px;background:#14263F;border-radius:14px;color:#5BE6A8\">"
        const val OTP_HTML_SUFFIX = "</div><p style=\"color:#C3D3E6;font-size:12px\">Berlaku 10 menit. Jangan bagikan kode ini kepada siapa pun, termasuk yang mengaku dari DRACK Wallet. Abaikan email ini bila Anda tidak mendaftar.</p></div>"
        /**
         * Alamat Worker OTP (Cloudflare, lihat otp-worker/). Kosong = verifikasi OTP dimatikan:
         * akun langsung dibuat tanpa menunggu kode. Worker produksi: drack-otp.kelvinc997z.workers.dev.
         */
        const val OTP_API_URL = "https://drack-otp.kelvinc997z.workers.dev"
        /** Verifikasi email dengan OTP saat daftar: aktif otomatis bila [OTP_API_URL] diisi. */
        val EMAIL_VERIFICATION_ENABLED: Boolean get() = OTP_API_URL.isNotBlank()
        private const val SERVER_SENT = "server-resend"
        const val OTP_TTL_MS = 10 * 60_000L
        const val MAX_ATTEMPTS = 5
        const val RESEND_COOLDOWN_S = 60
        private const val NETWORK_TIMEOUT_MS = 15_000L
    }
}
