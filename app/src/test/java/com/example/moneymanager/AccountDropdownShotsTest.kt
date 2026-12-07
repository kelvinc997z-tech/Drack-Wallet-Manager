package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pilih rekening lewat dropdown: tampilan tertutup (pengeluaran dan transfer), terang dan gelap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h420dp-xhdpi")
class AccountDropdownShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
        AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 450_000L,
    )

    @Test fun expenseLight() = shot(dark = false, transfer = false, file = "dropdown-keluar-terang")
    @Test fun expenseDark() = shot(dark = true, transfer = false, file = "dropdown-keluar-gelap")
    @Test fun transferLight() = shot(dark = false, transfer = true, file = "dropdown-transfer-terang")
    @Test fun transferDark() = shot(dark = true, transfer = true, file = "dropdown-transfer-gelap")

    private fun shot(dark: Boolean, transfer: Boolean, file: String) {
        ThemeState.init(app)
        ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    GlassBackground {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                AccountDropdown(
                                    label = if (transfer) "Dari Rekening (Sumber)" else "Rekening Sumber (Keluar dari)",
                                    accounts = accounts, selectedId = 1, accent = Sky,
                                    onSelect = {}, onAddAccount = {}, tag = "dd_from"
                                )
                                if (transfer) {
                                    Spacer(Modifier.height(12.dp))
                                    AccountDropdown(
                                        label = "Ke Rekening (Tujuan)", accounts = accounts, selectedId = 2, accent = Mint,
                                        onSelect = {}, onAddAccount = {}, tag = "dd_to"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("dd_from").assertHeightIsAtLeast(48.dp)
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        val dir = File(System.getProperty("dropdown.shots.dir") ?: "build/dropdown-shots").apply { mkdirs() }
        File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(File(dir, "$file.png").length() > 0)
        } finally { ThemeState.setMode(app, "dark") }
    }
}
