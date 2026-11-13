package com.example.moneymanager

import android.graphics.Bitmap
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ConversationCard
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.ui.screens.CoupleCollaborationScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h860dp-xxhdpi")
class CoupleScreenTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val space = CoupleSpace(
        id = "c1", inviteCode = "ABCD-1234", partner1Uid = "u1", partner1Name = "Kelvin", partner1Role = "Suami",
        partner2Uid = "u2", partner2Name = "Nadia", partner2Role = "Istri", memberUids = listOf("u1", "u2"),
        partner1Income = 12_000_000.0, partner2Income = 8_000_000.0
    )
    private val txs = listOf(
        SharedTransaction("t1", "Gaji masuk kas", 6_000_000.0, "INCOME", "Gaji", paidByUid = "u1", paidByName = "Kelvin"),
        SharedTransaction("t2", "Belanja bulanan", 1_250_000.0, "EXPENSE", "Kebutuhan Rumah Tangga", paidByUid = "u2", paidByName = "Nadia", reactions = mapOf("u1" to "❤️")),
        SharedTransaction("t3", "Listrik & air", 650_000.0, "EXPENSE", "Tagihan", paidByUid = "u1", paidByName = "Kelvin"),
    )
    private val goals = listOf(FamilyGoal("g1", "Liburan Bali", 15_000_000.0, 6_500_000.0), FamilyGoal("g2", "Dana darurat", 30_000_000.0, 21_000_000.0))
    private val groceries = listOf(GroceryItem("i1", "Beras 5 kg"), GroceryItem("i2", "Telur 1 kg", isDone = true), GroceryItem("i3", "Sabun cuci"))

    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = File(System.getProperty("couple.shots.dir") ?: "build/couple-shots").apply { mkdirs() }
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun tabsRenderAndFlipCardDrawsRandomQuestion() {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Box(Modifier.fillMaxSize().background(BankBg)) {
                        CoupleCollaborationScreen(
                            coupleSpace = space, myUid = "u1", sharedTransactions = txs, familyGoals = goals, groceries = groceries,
                            conversationCards = SerumaConstants.SEED_CONVERSATION_CARDS,
                            financialHealth = SerumaConstants.calculateFinancialHealth(txs, goals),
                            onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = {}, onAddReaction = { _, _ -> },
                            onUpdateIncomes = { _, _ -> }, onAddGoal = { _, _, _ -> }, onDepositGoal = { _, _ -> },
                            onAddGrocery = {}, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {}, onAnswerCard = {},
                            onInvitePartnerClick = {}
                        )
                    }
                }
            }
        }
        listOf("Kas Bersama", "Kesehatan", "Bagi Adil", "Impian", "Belanja", "Kartu Obrolan").forEachIndexed { i, tab ->
            rule.onNodeWithTag("couple_tabs").performScrollToNode(hasText(tab))
            rule.onNodeWithText(tab).performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("couple_tab_hint").assertExists()
            shot("${i + 1}-${tab.lowercase().replace(' ', '-')}")
        }
        // Kartu tertutup → ketuk → pertanyaan tampil
        rule.onNodeWithText("Ketuk untuk membuka").assertExists()
        shot("6b-kartu-tertutup")
        rule.onNodeWithTag("flip_card").performClick()
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        shot("6c-kartu-terbuka")
        assertEquals(0, rule.onAllNodesWithText("Ketuk untuk membuka").fetchSemanticsNodes().size)
        val first = rule.onNodeWithTag("flip_card").fetchSemanticsNode().config.toString()
        rule.onNodeWithTag("btn_next_card").performClick()
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        rule.onNodeWithText("Ketuk untuk membuka").assertExists() // kartu baru mulai tertutup
        rule.onNodeWithTag("flip_card").performClick()
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        assertNotEquals(first, rule.onNodeWithTag("flip_card").fetchSemanticsNode().config.toString())
    }

    @Test
    fun debtSheetClosesOnBackWhenKeyboardHidden() {
        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent {
            val s by vm.state.collectAsState()
            DebtScreen(s = s, vm = vm, onBack = {})
        }
        rule.onNodeWithTag("btn_add_lend").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("debt_name_input").assertExists()
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithTag("debt_name_input").fetchSemanticsNodes().size)
    }
}
