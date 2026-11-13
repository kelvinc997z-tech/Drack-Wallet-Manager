package com.example.moneymanager

import android.graphics.Bitmap
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleSpace
import com.example.data.model.CycleDay
import com.example.data.model.CyclePhase
import com.example.data.model.CycleShare
import com.example.data.model.CycleUiState
import com.example.data.model.FamilyGoal
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.ui.screens.CoupleCollaborationScreen
import com.example.ui.screens.CouplePairingScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.time.LocalDate

/** Tangkapan layar Ruang Pasangan di 360x780dp: gelap/terang dan skala huruf 1,3 / 2,0. Tidak menguji perilaku. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class CoupleShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val space = CoupleSpace(
        id = "c1", inviteCode = "DW-AB12CD34", partner1Uid = "u1", partner1Name = "Kelvin Tan", partner1Role = "Suami",
        partner2Uid = "u2", partner2Name = "Nadia", partner2Role = "Istri", memberUids = listOf("u1", "u2"),
        partner1Income = 12_000_000.0, partner2Income = 8_000_000.0
    )
    private val unpaired = space.copy(partner2Uid = null, partner2Name = null, partner2Role = null)
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L
    private val txs = listOf(
        SharedTransaction("t1", "Gaji masuk kas", 6_000_000.0, "INCOME", "Gaji", wallet = "Kantong Bersama", paidByUid = "u1", paidByName = "Kelvin Tan", dateMillis = now, reactions = mapOf("u2" to "👍")),
        SharedTransaction("t2", "Belanja bulanan", 1_250_000.0, "EXPENSE", "Kebutuhan Rumah Tangga", wallet = "Dapur", paidByUid = "u2", paidByName = "Nadia", dateMillis = now - day, splitType = "50_50", notes = "Termasuk popok dan sabun", reactions = mapOf("u1" to "❤️", "u2" to "❤️")),
        SharedTransaction("t3", "Listrik & air", 650_000.0, "EXPENSE", "Tagihan", paidByUid = "u1", paidByName = "Kelvin Tan", dateMillis = now - 2 * day, splitType = "FAIR_SHARE"),
    )
    private val goals = listOf(
        FamilyGoal("g1", "Liburan Bali", 15_000_000.0, 6_500_000.0, targetDateMillis = now + 90 * day),
        FamilyGoal("g2", "Dana darurat", 30_000_000.0, 30_000_000.0),
        FamilyGoal("g3", "Motor baru", 20_000_000.0, 1_000_000.0, targetDateMillis = now - 5 * day),
    )
    private val groceries = listOf(GroceryItem("i1", "Beras 5 kg", addedByName = "Nadia"), GroceryItem("i2", "Telur 1 kg", isDone = true, addedByName = "Kelvin Tan"), GroceryItem("i3", "Sabun cuci", addedByName = "Kelvin Tan"))

    private var dark by mutableStateOf(true)
    private var fs by mutableStateOf(1f)

    private fun out(): File = File(System.getProperty("couple.shots.dir") ?: "build/couple-shots").apply { mkdirs() }

    private fun shot(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(out(), "after-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shotDialog(name: String) {
        rule.waitForIdle()
        val v = (ShadowDialog.getLatestDialog() as android.app.Dialog).window!!.decorView
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(out(), "after-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun closeDialog() {
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        rule.waitForIdle()
    }

    private fun content(block: @androidx.compose.runtime.Composable () -> Unit) {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        rule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalIsDark provides dark, LocalDensity provides Density(d.density, fs)) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else Color(0xFFF1F5F9))) { block() }
                }
            }
        }
    }

    private fun variant(name: String, d: Boolean, scale: Float) {
        dark = d; fs = scale; ThemeState.isDark = d
        rule.waitForIdle()
    }

    private fun screen(sp: CoupleSpace = space, cycle: CycleUiState = CycleUiState(loaded = true)) = content {
        CoupleCollaborationScreen(
            coupleSpace = sp, myUid = "u1", sharedTransactions = txs, familyGoals = goals, groceries = groceries,
            conversationCards = emptyList(), financialHealth = SerumaConstants.calculateFinancialHealth(txs, goals),
            onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = {}, onAddReaction = { _, _ -> },
            onUpdateIncomes = { _, _ -> }, onAddGoal = { _, _, _, _ -> }, onDepositGoal = { _, _ -> },
            onAddGrocery = {}, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {}, onAnswerCard = {},
            onInvitePartnerClick = {}, cycleState = cycle, cycleToday = LocalDate.of(2026, 11, 13)
        )
    }

    private val variants = listOf("d" to (true to 1f), "l" to (false to 1f), "d13" to (true to 1.3f), "d20" to (true to 2f))

    private fun each(vararg only: String, block: (String) -> Unit) {
        try {
            variants.filter { only.isEmpty() || it.first in only }.forEach { (n, cfg) -> variant(n, cfg.first, cfg.second); block(n) }
        } finally { ThemeState.isDark = true }
    }

    @Test
    fun home() {
        screen()
        each { v -> shot("beranda-$v") }
    }

    @Test
    fun homeWaiting() {
        screen(unpaired)
        each("d", "l", "d20") { v -> shot("beranda-menunggu-$v") }
    }

    @Test
    fun money() {
        screen()
        rule.onNodeWithTag("couple_nav_money").performClick()
        each("d", "l", "d13", "d20") { v -> shot("uang-kas-$v") }
        rule.onNodeWithText("Bagi Adil").performClick()
        each("d", "l", "d20") { v -> shot("uang-bagi-adil-$v") }
        rule.onNodeWithText("Kesehatan").performClick()
        each("d", "l", "d20") { v -> shot("uang-kesehatan-$v") }
    }

    @Test
    fun plan() {
        screen()
        rule.onNodeWithTag("couple_nav_plan").performClick()
        each("d", "l", "d13", "d20") { v -> shot("rencana-impian-$v") }
        rule.onNodeWithText("Belanja").performClick()
        each("d", "l", "d20") { v -> shot("rencana-belanja-$v") }
        rule.onAllNodesWithTag("btn_clear_bought")[0].performClick(); rule.waitForIdle()
        each("d", "d20") { v -> shot("rencana-belanja-urungkan-$v") }
    }

    @Test
    fun talkAndCycle() {
        val share = CycleShare(CyclePhase.FOLIKULAR, 9, LocalDate.of(2026, 11, 25), 12, "2026-11-13T01:00:00Z")
        screen(cycle = CycleUiState(loaded = true, partnerShare = share))
        rule.onNodeWithTag("couple_nav_talk").performClick()
        each("d", "l") { v -> shot("obrolan-$v") }
        rule.onNodeWithTag("couple_nav_cycle").performClick()
        each("d", "l", "d20") { v -> shot("siklus-$v") }
        rule.onNodeWithTag("cycle_seg_partner").performScrollTo().performClick()
        each("d", "l", "d20") { v -> shot("siklus-pasangan-$v") }
    }

    @Test
    fun sheets() {
        screen()
        rule.onNodeWithTag("couple_nav_money").performClick()
        each("d", "l", "d13", "d20") { v ->
            rule.onNodeWithTag("btn_add_shared_tx").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithTag("input_shared_tx_amount").performTextReplacement("1250000")
            shotDialog("sheet-catat-$v")
            closeDialog()
        }
        each("d", "d20") { v ->
            rule.onNodeWithTag("btn_manage_wallets").performScrollTo().performClick(); rule.waitForIdle()
            shotDialog("sheet-kantong-$v")
            closeDialog()
        }
        rule.onNodeWithTag("couple_nav_plan").performClick()
        each("d", "l", "d20") { v ->
            rule.onNodeWithTag("btn_add_goal").performClick(); rule.waitForIdle()
            shotDialog("sheet-target-$v")
            closeDialog()
        }
    }

    @Test
    fun pairing() {
        content {
            CouplePairingScreen(accountLabel = "kelvin@example.com", defaultName = "Kelvin", initialInviteCode = null, busy = false,
                onCreateSpace = { _, _, _, _ -> }, onJoinSpace = { _, _, _, _ -> })
        }
        each("d", "l", "d20") { v -> shot("pairing-buat-$v") }
        rule.onNodeWithText("Punya kode").performClick()
        each("d", "d20") { v -> shot("pairing-gabung-$v") }
    }

    @Test
    fun loadingAndError() {
        var err by mutableStateOf(false)
        content { if (err) CoupleLoadError("Tidak ada koneksi internet. Periksa jaringan Anda, lalu coba lagi.", {}) else CoupleLoading() }
        each("d", "l") { v -> shot("memuat-$v") }
        err = true
        each("d", "l", "d20") { v -> shot("galat-$v") }
    }
}
