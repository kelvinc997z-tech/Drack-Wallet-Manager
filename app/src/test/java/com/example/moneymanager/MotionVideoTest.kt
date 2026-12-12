package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Merekam bingkai (30 fps) gerakan Beranda ke build/motion-frames; dirangkai jadi video di luar tes. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MotionVideoTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun rekam() = run(false)

    private fun run(dummy: Boolean) {
        val dark = (System.getProperty("motion.dark") ?: "1") == "1"
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        AppPrefs.init(app)
        val dao = AppDb.build(app).dao()
        kotlinx.coroutines.runBlocking {
            dao.insertAccounts(listOf(AccountEntity(id = 77, name = "BCA", initialBalance = 15_000_000L)))
            dao.insertTxs((1..6).map { TxEntity(id = 7000L + it, accountId = 77, categoryId = "food", amount = 35_000L + it * 4_000, type = TxType.OUT, date = System.currentTimeMillis() - it * 86_400_000L, note = listOf("Makan siang", "Kopi", "Gojek", "Indomaret")[it % 4]) })
        }
        val vm = MainViewModel(app)
        var onHome by androidx.compose.runtime.mutableStateOf(false)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val s by vm.state.collectAsState()
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GlassBackground {
                        if (onHome) HomeScreen(s = s, vm = vm, isDarkMode = dark)
                        else ManualAddTxScreen(s, vm, onBack = {}, onSuccessSaved = { onHome = true }, prefillAmount = 85_000L, prefillNote = "Makan malam")
                    }
                }
            }
        }
        val dir = File(System.getProperty("motion.dir") ?: "build/motion-frames").apply { deleteRecursively(); mkdirs() }
        var i = 0
        fun frame(times: Int) = repeat(times) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(33)
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File(dir, "f%04d.png".format(i++)).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        }
        frame(15)                                                   // layar Catat
        rule.onNodeWithTag("cat_food").performClick(); frame(10)     // pilih kategori
        rule.onNodeWithTag("save_transaction_button").performClick()
        frame(30)                                                   // konfirmasi tersimpan
        frame(45)                                                   // Beranda: baris baru masuk, total menghitung
        val id = vm.state.value.recent.firstOrNull()?.id
        frame(10)
        rule.onNodeWithTag("tx_row_$id").performTouchInput { swipeLeft(startX = right - 10f, endX = left + 10f, durationMillis = 250) }
        frame(12)
        rule.onNodeWithText(tr("Hapus")).performClick()
        frame(60)                                                   // hapus: geser-memudar, celah menutup, total turun
    }

    @Test fun rekam_lain() {
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        AppPrefs.init(app)
        val dao = AppDb.build(app).dao()
        val day = 86_400_000L
        kotlinx.coroutines.runBlocking {
            dao.insertAccounts(listOf(
                AccountEntity(id = 77, name = "BCA", initialBalance = 15_000_000L, type = "BANK"),
                AccountEntity(id = 78, name = "GoPay", initialBalance = 1_200_000L, type = "EWALLET")))
            dao.insertTxs((1..5).map { TxEntity(id = 8000L + it, accountId = 77, categoryId = "food", amount = 60_000L + it * 15_000, type = TxType.OUT, date = System.currentTimeMillis() - it * day, note = "Makan") } +
                (1..7).map { TxEntity(id = 8100L + it, accountId = 77, categoryId = "food", amount = 120_000L + it * 20_000, type = TxType.OUT, date = System.currentTimeMillis() - (33 + it) * day, note = "Bulan lalu") } +
                TxEntity(id = 8200L, accountId = 77, categoryId = "salary", amount = 7_500_000L, type = TxType.IN, date = System.currentTimeMillis() - 36 * day, note = "Gaji"))
        }
        val vm = MainViewModel(app)
        var screen by androidx.compose.runtime.mutableStateOf(0)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val s by vm.state.collectAsState()
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GlassBackground {
                        if (screen == 0) HomeScreen(s = s, vm = vm, isDarkMode = true)
                        else AssetsScreen(s, vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {})
                    }
                }
            }
        }
        val dir = File(System.getProperty("motion.dir2") ?: "build/motion-frames2").apply { deleteRecursively(); mkdirs() }
        var i = 0
        fun frame(times: Int) = repeat(times) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(33)
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File(dir, "f%04d.png".format(i++)).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        }
        frame(40)
        rule.runOnIdle { vm.shift(-1) }; frame(40)      // bulan lalu: label geser, angka menghitung
        rule.runOnIdle { vm.shift(1) }; frame(40)       // kembali
        rule.runOnIdle { screen = 1 }; frame(50)        // layar Aset: total dan saldo kartu menghitung
    }

    @Test fun rekam_arah() {
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        AppPrefs.init(app)
        val dao = AppDb.build(app).dao()
        kotlinx.coroutines.runBlocking {
            dao.insertAccounts(listOf(AccountEntity(id = 77, name = "BCA", initialBalance = 15_000_000L, type = "BANK")))
            dao.insertTxs((1..4).map { TxEntity(id = 9000L + it, accountId = 77, categoryId = "food", amount = 60_000L + it * 15_000, type = TxType.OUT, date = System.currentTimeMillis() - it * 86_400_000L, note = "Makan") })
        }
        val vm = MainViewModel(app)
        var home by androidx.compose.runtime.mutableStateOf(false)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val s by vm.state.collectAsState()
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GlassBackground {
                        if (home) HomeScreen(s = s, vm = vm, isDarkMode = true)
                        else ManualAddTxScreen(s, vm, onBack = {}, prefillAmount = 125_000L, prefillNote = "Contoh")
                    }
                }
            }
        }
        val dir = File(System.getProperty("motion.dir3") ?: "build/motion-frames3").apply { deleteRecursively(); mkdirs() }
        var i = 0
        fun frame(times: Int) = repeat(times) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(33)
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File(dir, "f%04d.png".format(i++)).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        }
        frame(15)
        rule.onNodeWithTag("type_toggle_1").performClick(); frame(24)   // Pemasukan: indikator geser, nominal jadi hijau
        rule.onNodeWithTag("type_toggle_2").performClick(); frame(24)   // Transfer
        rule.onNodeWithTag("type_toggle_0").performClick(); frame(24)   // kembali ke Pengeluaran
        rule.runOnIdle { home = true }; frame(40)
        rule.runOnIdle { vm.addTx(acc = 77, cat = "salary", amount = 2_000_000L, type = TxType.IN, note = "Bonus", date = System.currentTimeMillis()) }
        frame(50)                                                         // pemasukan: angka naik, kilat hijau
        rule.runOnIdle { vm.addTx(acc = 77, cat = "food", amount = 900_000L, type = TxType.OUT, note = "Belanja", date = System.currentTimeMillis()) }
        frame(50)                                                         // pengeluaran: angka turun, kilat merah
    }

    @Test fun rekam_simpan() {
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        AppPrefs.init(app)
        val dao = AppDb.build(app).dao()
        kotlinx.coroutines.runBlocking { dao.insertAccounts(listOf(AccountEntity(id = 77, name = "BCA", initialBalance = 15_000_000L, type = "BANK"))) }
        val vm = MainViewModel(app)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val s by vm.state.collectAsState()
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GlassBackground { ManualAddTxScreen(s, vm, onBack = {}, onSuccessSaved = {}, prefillAmount = 85_000L, prefillNote = "Makan malam") }
                }
            }
        }
        val dir = File(System.getProperty("motion.dir4") ?: "build/motion-frames4").apply { deleteRecursively(); mkdirs() }
        var i = 0
        fun frame(times: Int) = repeat(times) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(33)
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File(dir, "f%04d.png".format(i++)).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        }
        frame(12)
        rule.onNodeWithTag("cat_food").performClick(); frame(8)
        rule.onNodeWithTag("btn_save_again").performClick(); frame(30)     // Simpan & lagi: pemberitahuan masuk
        frame(70)                                                            // lalu keluar
        rule.onAllNodesWithText("5")[0].performClick(); frame(8)
        rule.onNodeWithTag("save_transaction_button").performClick()
        frame(48)                                                            // Simpan: lingkaran, centang, riak
    }

    @Test fun rekam_daftar() {
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        AppPrefs.init(app)
        var scene by androidx.compose.runtime.mutableStateOf(0)
        var err by androidx.compose.runtime.mutableStateOf<String?>(null)
        var digits by androidx.compose.runtime.mutableStateOf("")
        var verified by androidx.compose.runtime.mutableStateOf(false)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().androidxBg(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(horizontal = 24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
                            when (scene) {
                                0 -> {
                                    androidx.compose.material3.Text("Buat Akun", color = androidx.compose.ui.graphics.Color.White, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                                    FloatingLabelInput(label = "Email", value = "kelvin@", onValueChange = {}, icon = "✉", isDark = true, errorText = err)
                                }
                                1 -> {
                                    androidx.compose.material3.Text("Verifikasi", color = androidx.compose.ui.graphics.Color.White, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                                    BoxBounceOtpGroup(digits = List(6) { digits.getOrNull(it)?.toString() ?: "" }, onDigitsChange = {}, isError = false, isDark = true, verified = verified)
                                }
                                else -> CheckDrawCelebrationCard(fullName = "Kelvin", email = "kelvin@contoh.com", isDark = true, onFinish = {})
                            }
                        }
                    }
                }
            }
        }
        val dir = File(System.getProperty("motion.dir5") ?: "build/motion-frames5").apply { deleteRecursively(); mkdirs() }
        var i = 0
        fun frame(times: Int) = repeat(times) {
            Thread.sleep(30)
            rule.mainClock.advanceTimeBy(33)
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File(dir, "f%04d.png".format(i++)).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        }
        frame(10)
        rule.runOnIdle { err = "Format email belum lengkap" }; frame(22)          // isian ditolak: getar
        rule.runOnIdle { scene = 1 }; frame(10)
        for (c in "482915") { rule.runOnIdle { digits += c }; frame(6) }           // tiap digit: pop tegas
        frame(6)
        rule.runOnIdle { verified = true }; frame(24)                              // terverifikasi: gelombang
        rule.runOnIdle { scene = 2 }; frame(60)                                    // selesai
    }
}

private fun androidx.compose.ui.Modifier.androidxBg() = this.then(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color(0xFF0B0B0F)))
