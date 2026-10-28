package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

sealed class BiometricStatus {
    object Ready : BiometricStatus()
    object NotEnrolled : BiometricStatus()
    object NoHardware : BiometricStatus()
    object HardwareUnavailable : BiometricStatus()
    data class Error(val message: String) : BiometricStatus()
}

sealed class BiometricAuthResult {
    object Success : BiometricAuthResult()
    data class Error(val errorCode: Int, val message: String) : BiometricAuthResult()
    object Failed : BiometricAuthResult()
}

object BiometricAuthManager {
    private const val PREFS_NAME = "kaspintar_security_prefs"
    private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isBiometricLockEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    /**
     * Checks if the device has biometric capabilities and if user has registered biometrics.
     */
    fun checkBiometricStatus(context: Context): BiometricStatus {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.Ready
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NoHardware
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HardwareUnavailable
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NotEnrolled
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricStatus.Error("Pembaruan keamanan diperlukan")
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricStatus.NoHardware
            BiometricManager.BIOMETRIC_STATUS_UNKNOWN -> BiometricStatus.Error("Status biometrik tidak diketahui")
            else -> BiometricStatus.Error("Biometrik tidak dapat digunakan")
        }
    }

    fun isBiometricHardwareAvailable(context: Context): Boolean {
        val status = checkBiometricStatus(context)
        return status is BiometricStatus.Ready || status is BiometricStatus.NotEnrolled
    }

    /**
     * Triggers the native AndroidX BiometricPrompt on the given FragmentActivity.
     */
    fun promptBiometricAuth(
        activity: FragmentActivity,
        title: String = "Autentikasi Biometrik",
        subtitle: String = "Gunakan sidik jari atau pemindai wajah untuk membuka",
        negativeButtonText: String = "Batal",
        onResult: (BiometricAuthResult) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onResult(BiometricAuthResult.Success)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onResult(BiometricAuthResult.Error(errorCode, errString.toString()))
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onResult(BiometricAuthResult.Failed)
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setConfirmationRequired(false)
            .build()

        try {
            val biometricPrompt = BiometricPrompt(activity, executor, callback)
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            onResult(BiometricAuthResult.Error(-1, e.localizedMessage ?: "Gagal memulai autentikasi biometrik"))
        }
    }
}
