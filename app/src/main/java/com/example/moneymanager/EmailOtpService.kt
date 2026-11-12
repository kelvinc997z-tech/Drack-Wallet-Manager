package com.example.moneymanager

import android.content.Context
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException

/**
 * Verifikasi email dengan kode OTP 6 digit dari Supabase Auth.
 *
 * - Saat daftar, Supabase langsung mengirim email berisi kode (template "Confirm signup" memakai {{ .Token }}).
 *   Akun belum punya sesi sampai kode benar.
 * - [verify] memanggil verifyOtp; setelah berhasil, sesi aktif dan sinkronisasi dimulai otomatis.
 * - Kirim ulang dibatasi Supabase (sekitar 60 detik); [sendOtp] tidak mengirim ulang bila baru saja dikirim.
 *
 * Nama tipe ([Delivery], [VerifyResult], [MailStatus]) dipertahankan agar layar daftar tidak perlu diubah besar.
 */
class EmailOtpService(@Suppress("unused") private val context: Context) {

    sealed interface Delivery {
        /** Email berisi kode telah dikirim Supabase ke [email]. */
        data class Sent(val email: String, val mailDocId: String) : Delivery
        /** Akun sudah terverifikasi; tidak perlu kode. */
        data class LinkSent(val email: String) : Delivery
        /** Tidak dipakai lagi (dulu mode demo tanpa Firebase). */
        data class Demo(val code: String) : Delivery
    }

    enum class MailStatus { Delivered, Failed, Unknown }

    sealed interface VerifyResult {
        object Success : VerifyResult
        data class Wrong(val attemptsLeft: Int) : VerifyResult
        object Expired : VerifyResult
        object TooManyAttempts : VerifyResult
        data class Error(val message: String) : VerifyResult
    }

    private val auth get() = Supa.client.auth

    /** Email yang sedang diverifikasi: email akun yang masuk, atau email yang baru didaftarkan. */
    private fun targetEmail(fallback: String = ""): String =
        pendingEmail?.takeIf { it.isNotBlank() } ?: Supa.currentUser()?.email ?: fallback

    suspend fun sendOtp(email: String, @Suppress("UNUSED_PARAMETER") displayName: String): Result<Delivery> = runCatching {
        val target = targetEmail(email).trim()
        if (Supa.currentUser()?.let { it.isEmailVerified && it.email.equals(target, true) } == true) return@runCatching Delivery.LinkSent(target)
        pendingEmail = target
        val since = System.currentTimeMillis() - (lastSent[target.lowercase()] ?: 0L)
        if (since >= RESEND_COOLDOWN_S * 1000L) {
            auth.resendEmail(OtpType.Email.SIGNUP, target)
            markSent(target)
        }
        Delivery.Sent(target, "")
    }.recoverCatching { throw IllegalStateException(friendly(it)) }

    /** Supabase tidak memberi status pengiriman; dianggap terkirim bila permintaan berhasil. */
    suspend fun awaitMailDelivery(@Suppress("UNUSED_PARAMETER") mailDocId: String, @Suppress("UNUSED_PARAMETER") timeoutMs: Long = 25_000L): MailStatus = MailStatus.Unknown

    suspend fun sendVerificationLink(): Result<String> = runCatching {
        val target = targetEmail()
        auth.resendEmail(OtpType.Email.SIGNUP, target)
        markSent(target)
        target
    }

    suspend fun isEmailVerified(): Boolean = runCatching { auth.retrieveUserForCurrentSession(updateSession = true) }
        .getOrNull()?.let { u -> with(Supa) { u.toAccount().isEmailVerified } } ?: false

    suspend fun verify(input: String): VerifyResult {
        val code = input.filter { it.isDigit() }
        if (code.length != OTP_LENGTH) return VerifyResult.Error(tr("Masukkan 6 digit kode."))
        val email = targetEmail()
        if (email.isBlank()) return VerifyResult.Error(tr("Sesi pendaftaran berakhir. Silakan daftar atau masuk lagi."))
        return try {
            auth.verifyEmailOtp(type = OtpType.Email.SIGNUP, email = email, token = code)
            pendingEmail = null
            VerifyResult.Success
        } catch (e: AuthRestException) {
            when {
                e.error.contains("expired", true) || e.error.contains("invalid", true) || e.error == "otp_expired" -> VerifyResult.Expired
                e.error.startsWith("over_") -> VerifyResult.TooManyAttempts
                else -> VerifyResult.Error(friendly(e))
            }
        } catch (e: Exception) {
            VerifyResult.Error(friendly(e))
        }
    }

    private fun friendly(e: Throwable): String = when {
        e is AuthRestException && e.error.startsWith("over_") -> tr("Terlalu sering meminta email. Tunggu beberapa menit lalu coba lagi.")
        e is AuthRestException && e.error.contains("rate", true) -> tr("Tunggu 1 menit sebelum meminta kode baru.")
        e is HttpRequestException || e is java.io.IOException -> tr("Server verifikasi tidak terjangkau. Periksa koneksi internet Anda.")
        else -> e.localizedMessage ?: tr("Gagal mengirim kode verifikasi.")
    }

    companion object {
        const val OTP_LENGTH = 6
        /** Verifikasi email saat daftar selalu aktif (Supabase Auth "Confirm email"). */
        val EMAIL_VERIFICATION_ENABLED: Boolean get() = true
        /** Masa berlaku kode (pengaturan bawaan Supabase: 1 jam). */
        const val OTP_TTL_MS = 60 * 60_000L
        const val MAX_ATTEMPTS = 5
        const val RESEND_COOLDOWN_S = 60

        /** Email yang baru didaftarkan dan belum punya sesi. */
        @Volatile var pendingEmail: String? = null
        private val lastSent = java.util.concurrent.ConcurrentHashMap<String, Long>()
        /** Dipanggil setelah pendaftaran (Supabase sudah mengirim kode). */
        fun markSent(email: String) { lastSent[email.trim().lowercase()] = System.currentTimeMillis() }
    }
}
