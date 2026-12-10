package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal layar Ubah Transaksi (memakai layar Catat transaksi baru). Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class EditTxShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val accounts = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
    )
    private val tx = TxEntity(id = 7, accountId = 2, categoryId = CATEGORIES.first { !it.income }.id, amount = 45_000, type = TxType.OUT, note = "Makan siang kantor", date = System.currentTimeMillis() - 86_400_000L)
    @Test fun editLight() = shot("edit-terang", false)
    @Test fun editDark() = shot("edit-gelap", true)

    private fun shot(file: String, dark: Boolean) {
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            val vm = MainViewModel(app)
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground { ManualAddTxScreen(UiState(accounts = accounts), vm, onBack = {}, editTx = tx) }
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File("build/shots").mkdirs()
            File("build/shots/$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
