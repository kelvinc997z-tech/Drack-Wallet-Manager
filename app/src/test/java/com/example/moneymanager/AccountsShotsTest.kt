package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tab Rekening · Kantong · Investasi dengan lencana logo, plus tangkapan layar gelap/terang. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class AccountsShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val accs = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK", icon = "bk:bca") to 8_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET", icon = "ew:gopay") to 320_000L,
        AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 150_000L,
        AccountEntity(id = 4, name = "Bibit", initialBalance = 0, type = "INVESTASI", icon = "iv:bibit") to 12_000_000L,
        AccountEntity(id = 5, name = "Emas Antam", initialBalance = 0, type = "INVESTASI", icon = "🪙") to 5_200_000L,
        AccountEntity(id = 6, name = "Lama", initialBalance = 0, type = "BANK", icon = "bk:hilang") to 10_000L,
    )

    private fun out(): File = File(System.getProperty("accounts.shots.dir") ?: "build/accounts-shots").apply { mkdirs() }
    private fun save(v: android.view.View, name: String) {
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(out(), "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun render(dark: Boolean, list: List<Pair<AccountEntity, Long>> = accs) {
        I18n.set(app, I18n.Lang.ID)
        ThemeState.isDark = dark
        val vm = MainViewModel(app)
        val total = list.sumOf { it.second }
        val s = UiState(accounts = list, accountTotal = total, wealth = total)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface) else lightColorScheme()) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else Color(0xFFF1F5F9))) {
                        AssetsScreen(s, vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {})
                    }
                }
            }
        }
    }

    private fun tabs(dark: Boolean) {
        val v = if (dark) "gelap" else "terang"
        try {
            render(dark)
            rule.onNodeWithText("Rekening (4)").assertExists()
            rule.onAllNodesWithContentDescription("BCA").assertCountEquals(1)
            rule.onAllNodesWithText("Bibit").assertCountEquals(0) // investasi tidak di tab Rekening
            save(rule.activity.window.decorView, "rekening-$v")
            rule.onNodeWithText("Investasi (2)").performClick()
            rule.onAllNodesWithText("Bibit").assertCountEquals(1)
            rule.onAllNodesWithText("GoPay").assertCountEquals(0)
            rule.onNodeWithText("Rp 17.200.000").assertExists() // subtotal investasi
            save(rule.activity.window.decorView, "investasi-$v")
            // Dialog tambah rekening tidak difoto: OutlinedTextField berlabel di AlertDialog tak pernah idle di Robolectric.
            rule.onNodeWithTag("btn_add_invest").assertExists()
        } finally { ThemeState.isDark = true }
    }

    @Test fun tabsDark() = tabs(true)
    @Test fun tabsLight() = tabs(false)

    @Test fun emptyInvestment() {
        try {
            render(false, accs.filter { AccountType.from(it.first.type) != AccountType.INVESTASI })
            rule.onNodeWithText("Investasi (0)").performClick()
            rule.onNodeWithText("Belum ada akun investasi").assertExists()
            save(rule.activity.window.decorView, "investasi-kosong-terang")
        } finally { ThemeState.isDark = true }
    }
}
