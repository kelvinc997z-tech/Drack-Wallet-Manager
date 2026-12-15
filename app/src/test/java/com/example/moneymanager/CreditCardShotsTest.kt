package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Tangkapan lokal fitur kartu kredit & cicilan (data contoh). Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class CreditCardShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val zone = ZoneId.of("Asia/Jakarta")
    private val today = LocalDate.of(2026, 12, 15)
    private fun ms(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()

    private val cards = listOf(
        CreditCardUi(AccountEntity(id = 1, name = "BCA Visa", initialBalance = 0, type = "KARTU_KREDIT", icon = "bk:bca"), -6_450_000L, CreditCardEntity(1, 15_000_000, 25)),
        CreditCardUi(AccountEntity(id = 2, name = "Mandiri Platinum", initialBalance = 0, type = "KARTU_KREDIT", icon = "bk:mandiri"), -9_200_000L, CreditCardEntity(2, 10_000_000, 5)),
    )
    private val insts = listOf(
        InstallmentEntity(1, 1, "iPhone 16", 1_250_000, 12, ms(LocalDate.of(2026, 9, 25))),
        InstallmentEntity(2, 1, "Kulkas", 480_000, 6, ms(LocalDate.of(2026, 11, 25))),
        InstallmentEntity(3, 2, "Laptop", 1_800_000, 10, ms(LocalDate.of(2026, 10, 5))),
    )

    @Test fun summaryLight() = shot("kk-ringkasan-terang", false) { Summary() }
    @Test fun stackBcaLight() = shot("kk-tumpuk-bca-terang", false) { Summary(1L) }
    @Test fun stackBcaDark() = shot("kk-tumpuk-bca-gelap", true) { Summary(1L) }
    @Test fun summaryDark() = shot("kk-ringkasan-gelap", true) { Summary() }
    @Test fun sheetLight() = shot("kk-detail-terang", false) { Sheet() }
    @Test fun sheetDark() = shot("kk-detail-gelap", true) { Sheet() }
    @Test fun formLight() = shot("kk-tambah-cicilan-terang", false) { SheetForm() }
    @Test fun formDark() = shot("kk-tambah-cicilan-gelap", true) { SheetForm() }

    @androidx.compose.runtime.Composable private fun Summary(sel: Long? = null) =
        Column(Modifier.padding(16.dp)) { CreditSummarySection(cards, insts, today, zone, onOpen = {}, initialSelected = sel) }
    @androidx.compose.runtime.Composable private fun Sheet() = Column(Modifier.padding(top = 16.dp)) {
        CreditCardSheetBody(cards[0], insts, today, zone, onEdit = {}, onSaveInstallment = { _, _, _, _ -> }, onDeleteInstallment = {})
    }
    @androidx.compose.runtime.Composable private fun SheetForm() = Column(Modifier.padding(top = 16.dp)) {
        CreditCardSheetBody(cards[0], insts, today, zone, onEdit = {}, onSaveInstallment = { _, _, _, _ -> }, onDeleteInstallment = {}, startAdding = true)
    }

    private fun shot(file: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        I18n.set(app, I18n.Lang.ID); ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) { GlassBackground { content() } }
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
