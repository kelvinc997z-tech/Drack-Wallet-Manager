package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.example.moneymanager.DrackWalletApp
import com.example.moneymanager.ThemeState
import com.example.moneymanager.WalletProfile

/**
 * Activity peluncur (terdaftar di AndroidManifest sebagai `.MainActivity`).
 *
 * Sebelumnya activity ini memanggil `AppRoot()` dengan skema warna gelap yang di-hardcode
 * dan `onToggleTheme = {}`, sehingga toggle Siang/Malam tidak berpengaruh dan preferensi tema
 * tidak pernah dimuat. Sekarang memakai [DrackWalletApp] yang membaca [ThemeState].
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Wire App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        // Sembunyikan saldo dari layar "aplikasi terbaru" bila kunci biometrik aktif
        if (com.example.security.BiometricAuthManager.isBiometricLockEnabled(this)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }

        // Muat preferensi Light/Dark sebelum frame pertama agar tidak berkedip
        ThemeState.init(this)
        WalletProfile.init(this)

        setContent {
            DrackWalletApp()
        }
    }
}
