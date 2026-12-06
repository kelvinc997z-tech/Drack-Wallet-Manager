package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.YearMonth

/**
 * Beranda yang didesain ulang, dirender dengan data demo (hanya di tes ini, tidak dikirim ke aplikasi).
 * Lebar 390dp seperti HP biasa; tinggi besar supaya seluruh daftar tertangkap dalam satu gambar.
 * PNG ditulis ke app/build/home-shots (diunggah CI sebagai artefak "home-shots").
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h2400dp-xhdpi")
class HomeDashboardShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val day = 24L * 60 * 60 * 1000
    private val now = System.currentTimeMillis()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 18_450_000L,
        AccountEntity(id = 2, name = "GoPay", initialBalance = 0, type = "EWALLET") to 1_320_000L,
        AccountEntity(id = 3, name = "Dompet", initialBalance = 0, type = "TUNAI") to 450_000L,
    )

    private fun spark(base: Long, wobble: Long): List<Long> =
        List(30) { i -> base - (29 - i) * wobble / 3 + ((i * 7) % 5) * wobble }

    private val state = UiState(
        month = YearMonth.now(),
        offset = 0,
        accounts = accounts,
        accountTotal = 20_220_000L,
        pockets = listOf(
            PocketUi(PocketEntity(id = 1, name = "Liburan", goal = 8_000_000, color = 0xFF7C5CE6), 3_200_000, 400_000, 3_200_000),
            PocketUi(PocketEntity(id = 2, name = "Dana darurat", goal = 0, color = 0xFF5BE6A8), 5_000_000, 0, 5_000_000),
        ),
        pocketAllTime = 8_200_000L,
        wealth = 28_420_000L,
        income = 9_500_000L,
        expense = 4_180_000L,
        recent = listOf(
            TxEntity(id = 11, accountId = 1, categoryId = "sal", amount = 9_500_000, type = TxType.IN, note = "Gaji bulanan", date = now - 2 * day),
            TxEntity(id = 12, accountId = 2, categoryId = "food", amount = 48_000, type = TxType.OUT, note = "Makan siang", date = now - 1 * day),
            TxEntity(id = 13, accountId = 1, categoryId = "bill", amount = 385_000, type = TxType.OUT, note = "Listrik", date = now - 1 * day, isRecurring = true, recurringFrequency = "MONTHLY"),
            TxEntity(id = 14, accountId = 3, categoryId = "trans", amount = 25_000, type = TxType.OUT, note = "", date = now),
        ),
        cardStats = mapOf(
            1L to CardStats(120_000, spark(18_450_000, 90_000)),
            2L to CardStats(48_000, spark(1_320_000, 12_000)),
            3L to CardStats(0, spark(450_000, 4_000)),
        )
    )

    private val recurring = listOf(
        TxEntity(id = 13, accountId = 1, categoryId = "bill", amount = 385_000, type = TxType.OUT, note = "Listrik", date = now - day,
            isRecurring = true, recurringFrequency = "MONTHLY", nextRecurringDate = now + 12 * day),
        TxEntity(id = 15, accountId = 1, categoryId = "fun", amount = 54_000, type = TxType.OUT, note = "Langganan musik", date = now - 3 * day,
            isRecurring = true, recurringFrequency = "MONTHLY", nextRecurringDate = now + 20 * day),
    )

    @Test fun homeLight() = shot(dark = false, fontScale = 1f, file = "beranda-light")

    @Test fun homeDark() = shot(dark = true, fontScale = 1f, file = "beranda-dark")

    /** Font sistem 160%: tidak boleh ada teks terpotong atau tombol di bawah 48dp. */
    @Test fun homeLightLargeFont() = shot(dark = false, fontScale = 1.6f, file = "beranda-light-font160")

    private fun shot(dark: Boolean, fontScale: Float, file: String) {
        ThemeState.init(app)
        ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            assertEquals(dark, ThemeState.isDark)
            rule.setContent {
                val d = LocalDensity.current
                CompositionLocalProvider(
                    LocalIsDark provides dark,
                    LocalDensity provides Density(d.density, fontScale)
                ) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground {
                            LazyColumn(
                                Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                homeDashboardItems(
                                    walletName = "Dompet Utama",
                                    userInitial = null,
                                    isDarkMode = dark,
                                    s = state,
                                    investTotal = 6_400_000L,
                                    hide = false,
                                    recurring = recurring,
                                    onToggleHide = {}, onOpenWallets = {}, onRenameWallet = {}, onReminders = {}, onProfile = {},
                                    onToggleTheme = {}, onAddTx = {}, onAnalytics = {}, onOpenAssets = {}, onShiftMonth = {},
                                    onResetMonth = {}, onSeeAllTx = {}, onEditTx = {}, onDeleteTx = {}, onProcessRecurring = {},
                                    onStopRecurring = {}
                                )
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()

            // Semua tag lama tetap ada dan area sentuh minimal 48dp
            for (tag in listOf("okx_balance_hero", "okx_wallet_selector", "home_month_summary", "recurring_transactions_card")) {
                rule.onNodeWithTag(tag).assertExists()
            }
            for (tag in listOf("okx_btn_send", "okx_btn_receive", "okx_btn_transfer", "btn_top_reminders", "btn_top_profile",
                "btn_edit_wallet_name", "btn_toggle_hide_balance", "btn_month_prev", "btn_month_next", "okx_btn_analytics",
                "btn_see_all_tx", "btn_process_recurring_now")) {
                rule.onNodeWithTag(tag).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            }

            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            val dir = File(System.getProperty("home.shots.dir") ?: "build/home-shots").apply { mkdirs() }
            val png = File(dir, "$file.png")
            png.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(png.length() > 0)
        } finally {
            ThemeState.setMode(app, "dark")
        }
    }
}
