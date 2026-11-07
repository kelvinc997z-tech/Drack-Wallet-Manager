package com.example.moneymanager

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

class GoogleSignInException(message: String, val cancelled: Boolean = false) : Exception(message)

/**
 * "Masuk dengan Google" lewat Credential Manager. Menghasilkan ID token Google yang lalu
 * ditukar menjadi sesi Firebase — akun yang sama dengan "Masuk dengan Google" di website.
 */
object GoogleSignIn {
    suspend fun idToken(activity: Activity): String {
        val clientId = activity.getString(R.string.default_web_client_id)
        val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = try {
            CredentialManager.create(activity).getCredential(activity, request)
        } catch (e: GetCredentialCancellationException) {
            throw GoogleSignInException("Dibatalkan", cancelled = true)
        } catch (e: NoCredentialException) {
            throw GoogleSignInException("Belum ada akun Google di HP ini. Tambahkan akun di Pengaturan Android → Akun.")
        }
        val credential = result.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        throw GoogleSignInException("Jenis kredensial Google tidak dikenali.")
    }
}
