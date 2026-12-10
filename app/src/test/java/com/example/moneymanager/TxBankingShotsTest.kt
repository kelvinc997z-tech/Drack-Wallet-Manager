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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import java.io.File

/** Tangkapan lokal layar Input Transaksi gaya perbankan (data contoh). Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class TxBankingShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val accounts = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
        AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 450_000L,
    )
    @Test fun expenseLight() = shot("quick-keluar-terang", dark = false, type = 0)
    @Test fun expenseDark() = shot("quick-keluar-gelap", dark = true, type = 0)
    @Test fun transferLight() = shot("quick-transfer-terang", dark = false, type = 2)
    @Test fun incomeDark() = shot("quick-masuk-gelap", dark = true, type = 1)
    @Test fun transferDark() = shot("quick-transfer-gelap", dark = true, type = 2)
    @Test fun incomeLight() = shot("quick-masuk-terang", dark = false, type = 1)

    @Test fun streakChip() {
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides true) {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        GlassBackground { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                            StreakChip(Streak(5, 12, true)) {}; StreakChip(Streak(9, 12, false)) {}; StreakChip(Streak(34, 40, true)) {}; StreakChip(Streak(100, 100, true)) {}
                        } }
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File("build/shots/quick-streak.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }

    private fun shot(file: String, dark: Boolean, type: Int) {
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            val vm = MainViewModel(app)
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground { ManualAddTxScreen(UiState(accounts = accounts), vm, initialType = type, onBack = {}, prefillAmount = 45_000L, prefillNote = "Makan siang") }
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
