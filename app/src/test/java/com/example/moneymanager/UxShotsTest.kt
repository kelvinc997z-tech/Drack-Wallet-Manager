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

/** Tangkapan lokal untuk review UX (data contoh). Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UxShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val day = 86_400_000L
    private fun tx(i: Long, acc: Long, cat: String, amt: Long, type: TxType, note: String, ago: Long) =
        TxEntity(id = i, accountId = acc, categoryId = cat, amount = amt, type = type, note = note, date = System.currentTimeMillis() - ago * day / 2)
    private val txs = listOf(
        tx(1, 1, "food", 45_000, TxType.OUT, "Makan siang", 0), tx(2, 2, "trans", 22_000, TxType.OUT, "Gojek", 1),
        tx(3, 1, "sal", 8_500_000, TxType.IN, "Gaji Desember", 2), tx(4, 3, "shop", 310_000, TxType.OUT, "Belanja bulanan", 3),
        tx(5, 1, "bill", 450_000, TxType.OUT, "Listrik", 4), tx(6, 2, "fun", 99_000, TxType.OUT, "Langganan streaming", 5),
    )
    private val st = UiState(
        accounts = listOf(
            AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
            AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
            AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 450_000L),
        accountTotal = 20_220_000, wealth = 20_220_000, income = 8_500_000, expense = 926_000, monthTx = txs, recent = txs)

    @Test fun homeLight() = shot("beranda-terang", false) { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = false) }
    @Test fun homeDark() = shot("beranda-gelap", true) { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = true) }
    @Test fun mutasiLight() = shot("mutasi-terang", false) { s, vm -> MutasiScreen(s, vm) }
    @Test fun mutasiDark() = shot("mutasi-gelap", true) { s, vm -> MutasiScreen(s, vm) }

    @Test fun themeSweep() {
        ThemeState.init(app)
        val vm = MainViewModel(app)
        val idx = androidx.compose.runtime.mutableIntStateOf(0)
        ThemeState.setCustom(app, THEMES[0])
        rule.setContent {
            val t = THEMES[idx.intValue]
            CompositionLocalProvider(LocalIsDark provides t.dark) {
                MaterialTheme(colorScheme = if (t.dark) darkColorScheme() else lightColorScheme()) {
                    GlassBackground { HomeScreen(s = st, vm = vm, isDarkMode = t.dark) }
                }
            }
        }
        for ((i, t) in THEMES.withIndex()) {
            ThemeState.setCustom(app, t); idx.intValue = i
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            val dir = File("build/themes").apply { mkdirs() }
            File(dir, "${"%02d".format(i)}-${t.id}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 85, it) }
        }
        ThemeState.setMode(app, "dark")
    }

    private fun one(id: String) {
        val t = THEMES.first { it.id == id }
        ThemeState.init(app); ThemeState.setCustom(app, t)
        val vm = MainViewModel(app)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides t.dark) {
                MaterialTheme(colorScheme = if (t.dark) darkColorScheme() else lightColorScheme()) {
                    GlassBackground { HomeScreen(s = st, vm = vm, isDarkMode = t.dark) }
                }
            }
        }
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/one").apply { mkdirs() }
        File("build/one/$id.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 85, it) }
        ThemeState.setMode(app, "dark")
    }
    @Test fun oneLiquid() = one("liquid")
    @Test fun oneBank() = one("bank")
    @Test fun oneLaut() = one("laut")
    @Test fun oneStroberi() = one("stroberi")
    @Test fun oneAlam() = one("alam")
    @Test fun oneLgfull() = one("lgfull")

    private fun shot(file: String, dark: Boolean, body: @androidx.compose.runtime.Composable (UiState, MainViewModel) -> Unit) {
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            val vm = MainViewModel(app)
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground { body(st, vm) }
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            val dir = File(System.getProperty("ux.shots.dir") ?: "build/shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
