package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Audit keterbacaan layar utama di tema Thumbelina terang & malam. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ThumbelinaAuditShotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
        AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 450_000L,
    )
    private fun st(vm: MainViewModel, s: UiState) = s.copy(accounts = accounts, accountTotal = 20_220_000L, wealth = 20_220_000L, income = 8_000_000L, expense = 3_200_000L)
    private val screens: List<Pair<String, @androidx.compose.runtime.Composable (UiState, MainViewModel, Boolean) -> Unit>> = listOf(
        "beranda" to { s, vm, d -> HomeScreen(s = st(vm, s), vm = vm, isDarkMode = d) },
        "catat" to { s, vm, _ -> ManualAddTxScreen(st(vm, s), vm, onBack = {}, prefillAmount = 45_000L, prefillNote = "Makan siang") },
        "aset" to { s, vm, _ -> AssetsScreen(st(vm, s), vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {}) },
        "mutasi" to { s, vm, _ -> MutasiScreen(st(vm, s), vm) },
        "utang" to { s, vm, _ -> DebtScreen(st(vm, s), vm, onBack = {}) },
    )
    @Test fun terang_beranda() = shot("audit-thumb-terang-beranda") { s, vm -> screens.first { it.first == "beranda" }.second(s, vm, false) }
    @Test fun malam_beranda() = shot("audit-thumb-malam-beranda", id = "thumbelinamalam", dark = true) { s, vm -> screens.first { it.first == "beranda" }.second(s, vm, true) }
    @Test fun terang_catat() = shot("audit-thumb-terang-catat") { s, vm -> screens.first { it.first == "catat" }.second(s, vm, false) }
    @Test fun malam_catat() = shot("audit-thumb-malam-catat", id = "thumbelinamalam", dark = true) { s, vm -> screens.first { it.first == "catat" }.second(s, vm, true) }
    @Test fun terang_aset() = shot("audit-thumb-terang-aset") { s, vm -> screens.first { it.first == "aset" }.second(s, vm, false) }
    @Test fun malam_aset() = shot("audit-thumb-malam-aset", id = "thumbelinamalam", dark = true) { s, vm -> screens.first { it.first == "aset" }.second(s, vm, true) }
    @Test fun terang_mutasi() = shot("audit-thumb-terang-mutasi") { s, vm -> screens.first { it.first == "mutasi" }.second(s, vm, false) }
    @Test fun malam_mutasi() = shot("audit-thumb-malam-mutasi", id = "thumbelinamalam", dark = true) { s, vm -> screens.first { it.first == "mutasi" }.second(s, vm, true) }
    @Test fun terang_utang() = shot("audit-thumb-terang-utang") { s, vm -> screens.first { it.first == "utang" }.second(s, vm, false) }
    @Test fun malam_utang() = shot("audit-thumb-malam-utang", id = "thumbelinamalam", dark = true) { s, vm -> screens.first { it.first == "utang" }.second(s, vm, true) }

    @Test fun terang_streak() {
        val dao = AppDb.build(app).dao()
        kotlinx.coroutines.runBlocking {
            dao.insertAccounts(listOf(AccountEntity(id = 77, name = "BCA", initialBalance = 0)))
            dao.insertTxs((0..8).map { TxEntity(id = 7000L + it, accountId = 77, categoryId = "food", amount = 1000, type = TxType.OUT, date = System.currentTimeMillis() - it * 86_400_000L) })
        }
        shot("audit-thumb-terang-streak") { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = false) }
    }

    private fun shot(file: String, glass: Boolean = true, id: String = "thumbelina", dark: Boolean = false, body: @androidx.compose.runtime.Composable (UiState, MainViewModel) -> Unit) {
        ThemeState.init(app)
        ThemeState.setCustom(app, THEMES.first { it.id == id })
        try {
            val vm = MainViewModel(app)
            rule.setContent {
                val s by vm.state.collectAsState()
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = lightColorScheme()) {
                        if (glass) GlassBackground { body(s, vm) } else body(s, vm)
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            var copied = -1
            android.view.PixelCopy.request(rule.activity.window, bmp, { copied = it }, android.os.Handler(android.os.Looper.getMainLooper()))
            var n = 0
            while (copied == -1 && n++ < 400) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(10) }
            println("PIXELCOPY result=$copied")
            val dir = File(System.getProperty("thumb.shots.dir") ?: "build/shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
