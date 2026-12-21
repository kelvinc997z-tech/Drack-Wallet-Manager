package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MatrixLandingShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val today = LocalDate.now()
    private fun time(daysAgo: Long) = today.minusDays(daysAgo).atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val prices = mapOf(
        "c:BTC" to Quote(1_520_000_000.0, 1.84, "IDR", 93_000.0),
        "s:SPY" to Quote(9_820_000.0, 0.45, "IDR", 601.0)
    )

    private fun sample() = runBlocking {
        val dao = AppDb.build(app).dao()
        dao.insertAccounts(listOf(
            AccountEntity(id = 201, name = "BCA", initialBalance = 8_450_000, type = "BANK", icon = "bk:bca"),
            AccountEntity(id = 202, name = "GoPay", initialBalance = 320_000, type = "EWALLET", icon = "ew:gopay"),
            AccountEntity(id = 203, name = "Tunai", initialBalance = 150_000, type = "TUNAI"),
            AccountEntity(id = 204, name = "Bibit", initialBalance = 2_000_000, type = "INVESTASI")
        ))
        dao.insertPockets(listOf(PocketEntity(id = 205, name = "Dana Darurat", goal = 10_000_000, color = 0xFF22956C)))
        dao.insertTxs(listOf(
            TxEntity(id = 201, accountId = 201, categoryId = "salary", amount = 7_200_000, type = TxType.IN, note = "Gaji bulanan", date = time(3)),
            TxEntity(id = 202, accountId = 202, categoryId = "food", amount = 62_000, type = TxType.OUT, note = "Makan siang", date = time(0)),
            TxEntity(id = 203, accountId = 201, categoryId = "shop", amount = 425_000, type = TxType.OUT, note = "Belanja mingguan", date = time(1)),
            TxEntity(id = 204, accountId = 201, categoryId = "bill", amount = 289_000, type = TxType.OUT, note = "Internet rumah", date = time(2)),
            TxEntity(id = 205, accountId = 201, categoryId = "pocket", amount = 2_500_000, type = TxType.OUT, date = time(2), isTransfer = true, pocketId = 205)
        ))
        dao.insertHoldings(listOf(
            HoldingEntity(id = 201, kind = "CRYPTO", symbol = "BTC", qty = "0.0025", avgCost = 1_350_000_000),
            HoldingEntity(id = 202, kind = "ETF", symbol = "SPY", qty = "0.5", avgCost = 9_000_000)
        ))
        dao.insertDebts(listOf(
            DebtEntity(id = 201, personName = "Dina", amount = 750_000, date = time(1), dueDate = time(-6), note = "Tiket liburan"),
            DebtEntity(id = 202, type = DEBT_TYPE_LEND, personName = "Raka", amount = 375_000, date = time(2), dueDate = time(-9), note = "Patungan makan")
        ))
    }

    private fun shot(
        name: String, action: () -> Unit = {},
        content: @Composable (UiState, MainViewModel) -> Unit
    ) {
        I18n.set(app, I18n.Lang.ID)
        ThemeState.init(app)
        ThemeState.setMode(app, "dark")
        ThemeState.setCustom(app, THEMES.first { it.id == MATRIX_THEME_ID })
        sample()
        val vm = MainViewModel(app)
        try {
            rule.setContent {
                val state by vm.state.collectAsState()
                CompositionLocalProvider(LocalIsDark provides true, LocalSamplePrices provides prices) {
                    MaterialTheme(colorScheme = darkColorScheme(), typography = FreshTypography) {
                        GlassBackground { Box(Modifier.fillMaxSize()) { content(state, vm) } }
                    }
                }
            }
            rule.waitUntil(5_000) { vm.state.value.accounts.isNotEmpty() && vm.state.value.monthTx.isNotEmpty() }
            action()
            rule.waitForIdle()
            val window = rule.activity.window
            val view = window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            captureWindow(window, bitmap)
            File(File("build/slim-shots").apply { mkdirs() }, "matrix-$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { ThemeState.setMode(app, "dark") }
    }

    @Test fun home() = shot("beranda") { s, vm -> HomeScreen(s, vm, isDarkMode = true) }
    @Test fun transactions() = shot("transaksi") { s, vm -> MutasiScreen(s, vm) }
    @Test fun analytics() = shot("analisis") { s, vm -> ExpenseAnalyticsScreen(s, vm) }
    @Test fun assets() = shot("aset", content = ::assetsScreen)
    @Test fun investments() = shot("investasi", action = {
        rule.onNodeWithText("Investasi (1)").performClick()
    }, content = ::assetsScreen)
    @Test fun debts() = shot("utang") { s, vm -> DebtScreen(s, vm, onBack = {}) }
    @Test fun calculator() = shot("kalkulator", action = {
        rule.onNodeWithTag("calculator_key_+").performClick()
        listOf("1", "2", "0", "00").forEach { rule.onNodeWithTag("key_$it").performClick() }
    }) { s, vm -> ManualAddTxScreen(s, vm, onBack = {}, prefillAmount = 50_000L) }

    @Composable private fun assetsScreen(s: UiState, vm: MainViewModel) {
        AssetsScreen(s, vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {})
    }
}
