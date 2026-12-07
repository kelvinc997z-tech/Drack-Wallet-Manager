package com.example.moneymanager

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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.ui.screens.CoupleCollaborationScreen
import com.example.ui.screens.CoupleIdentities
import com.example.ui.screens.UNDO_MILLIS
import com.example.ui.screens.UndoHost
import com.example.ui.screens.initialsOf
import com.example.ui.screens.nearestGoal
import com.example.ui.screens.onPartnerAccent
import com.example.ui.screens.partnerAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class CoupleUiTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val space = CoupleSpace(
        id = "c1", inviteCode = "DW-AB12CD34", partner1Uid = "u1", partner1Name = "Kelvin Tan", partner1Role = "Suami",
        partner2Uid = "u2", partner2Name = "Nadia", partner2Role = "Istri", memberUids = listOf("u1", "u2")
    )
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L
    private val txs = listOf(
        SharedTransaction("t1", "Gaji masuk kas", 6_000_000.0, "INCOME", "Gaji", paidByUid = "u1", paidByName = "Kelvin Tan", dateMillis = now),
        SharedTransaction("t2", "Belanja bulanan", 1_250_000.0, "EXPENSE", "Kebutuhan Rumah Tangga", paidByUid = "u2", paidByName = "Nadia", dateMillis = now - day, reactions = mapOf("u1" to "❤️")),
    )
    private val goals = listOf(
        FamilyGoal("g1", "Liburan Bali", 15_000_000.0, 6_500_000.0, targetDateMillis = now + 90 * day),
        FamilyGoal("g2", "Dana darurat", 30_000_000.0, 21_000_000.0),
    )
    private val groceries = listOf(GroceryItem("i1", "Beras 5 kg", addedByName = "Nadia"), GroceryItem("i2", "Telur", isDone = true), GroceryItem("i3", "Sabun cuci"))

    private fun render(
        sp: CoupleSpace = space, tx: List<SharedTransaction> = txs, gl: List<FamilyGoal> = goals, gr: List<GroceryItem> = groceries,
        onDeleteTx: (String) -> Unit = {}, onDeleteGoal: (String) -> Unit = {}, onDeleteGrocery: (String) -> Unit = {},
        fontScale: Float = 1f, dark: Boolean = true,
    ) {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        rule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalIsDark provides dark, LocalDensity provides Density(d.density, fontScale)) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else Color(0xFFF1F5F9))) {
                        CoupleCollaborationScreen(
                            coupleSpace = sp, myUid = "u1", sharedTransactions = tx, familyGoals = gl, groceries = gr,
                            financialHealth = SerumaConstants.calculateFinancialHealth(tx, gl),
                            onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = onDeleteTx,
                            onAddReaction = { _, _ -> },
                            onAddGoal = { _, _, _, _ -> }, onDeleteGoal = onDeleteGoal, onDepositGoal = { _, _ -> },
                            onAddGrocery = { _, _, _, _ -> }, onToggleGrocery = { _, _ -> }, onDeleteGrocery = onDeleteGrocery,
                            onInvitePartnerClick = {}
                        )
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- identitas pasangan

    @Test
    fun initialsAndAccentColors() {
        assertEquals("KT", initialsOf("Kelvin Tan"))
        assertEquals("N", initialsOf("nadia"))
        assertEquals("AB", initialsOf("  adi   budi  santoso "))
        assertEquals("?", initialsOf("   "))
        assertEquals("1X", initialsOf("1 x"))
        for (dark in listOf(true, false)) {
            assertNotEquals(partnerAccent(1, dark), partnerAccent(2, dark))
            assertNotEquals(partnerAccent(1, dark), partnerAccent(0, dark))
            // Huruf di atas lingkaran terbaca: kontras minimal 4,5:1
            for (slot in 1..2) assertTrue(contrast(partnerAccent(slot, dark), onPartnerAccent(dark)) >= 4.5)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble(); val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    @Test
    fun identitiesMapUidToSlotAndName() {
        val ids = CoupleIdentities(space, "u2")
        assertEquals(1, ids.slot("u1")); assertEquals(2, ids.slot("u2")); assertEquals(0, ids.slot("x")); assertEquals(0, ids.slot(""))
        assertEquals("Kelvin Tan", ids.name("u1")); assertEquals("fallback", ids.name("x", "fallback"))
        assertTrue(ids.isMe("u2")); assertFalse(ids.isMe("u1"))
        assertEquals(2, ids.mySlot); assertEquals(1, ids.partnerSlot)
        assertEquals(2, ids.slotOfName("Nadia"))
    }

    // ---------------------------------------------------------------- logika

    @Test
    fun nearestGoalPrefersDeadlineThenProgress() {
        assertNull(nearestGoal(emptyList()))
        assertNull(nearestGoal(listOf(FamilyGoal("d", "Selesai", 10.0, 10.0))))
        assertEquals("g1", nearestGoal(goals)?.id) // g1 punya tenggat
        val noDate = listOf(FamilyGoal("a", "A", 100.0, 10.0), FamilyGoal("b", "B", 100.0, 80.0))
        assertEquals("b", nearestGoal(noDate)?.id) // paling mendekati selesai
        val two = listOf(FamilyGoal("a", "A", 100.0, 10.0, targetDateMillis = now + 50 * day), FamilyGoal("b", "B", 100.0, 80.0, targetDateMillis = now + 5 * day))
        assertEquals("b", nearestGoal(two)?.id)
    }

    @Test
    fun undoHostHidesRestoresAndCommits() {
        val host = UndoHost()
        val committed = mutableListOf<String>()
        host.delete("a", "x") { committed += "a" }
        assertTrue(host.isHidden("a")); assertEquals(emptyList<String>(), committed)
        host.undo()
        assertFalse(host.isHidden("a")); assertNull(host.pending); host.flush(); assertEquals(emptyList<String>(), committed)
        host.delete(listOf("a", "b"), "x") { committed += "ab" }
        host.delete("c", "y") { committed += "c" } // penghapusan baru menuntaskan yang lama lebih dulu
        assertEquals(listOf("ab"), committed)
        host.flush()
        assertEquals(listOf("ab", "c"), committed)
        host.flush() // tidak dikirim dua kali
        assertEquals(2, committed.size)
    }

    // ---------------------------------------------------------------- Beranda

    @Test
    fun homeShowsOverviewAndQuickActionsNavigate() {
        render()
        rule.onNodeWithTag("couple_tab_home").assertExists()
        rule.onNodeWithTag("home_balance").assertExists()
        rule.onNodeWithText("Rp 4.750.000").assertExists() // 6.000.000 - 1.250.000
        rule.onNodeWithTag("card_paired").assertExists()
        rule.onNodeWithTag("home_goal").assertExists()
        rule.onNodeWithText("Liburan Bali").assertExists() // target dengan tenggat terdekat
        rule.onNodeWithText("2 barang belum dibeli").assertExists()
        rule.onNodeWithTag("couple_tab_home").performScrollToNode(hasTestTag("home_recent"))
        rule.onNodeWithTag("home_recent").assertExists()
        rule.onNodeWithTag("couple_tab_home").performScrollToNode(hasTestTag("home_qa_shop"))
        // Tombol cepat: Tambah belanja membuka Rencana > Belanja
        rule.onNodeWithTag("home_qa_shop").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_groceries").assertExists()
        rule.onNodeWithTag("couple_nav_home").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("home_qa_talk").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_chat").assertExists()
        rule.onNodeWithTag("couple_nav_home").performClick(); rule.waitForIdle()
        // Setor ke target membuka dialog setoran untuk target terdekat
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("home_qa_goal").performClick()
        rule.mainClock.advanceTimeBy(600)
        // Dialog setoran terbuka (Robolectric tidak pernah idle dengan dialog berisi kolom teks, jadi cukup cek jendelanya)
        assertTrue(org.robolectric.shadows.ShadowDialog.getLatestDialog() != null)
    }

    @Test
    fun homeEmptyStatesOfferNextAction() {
        render(tx = emptyList(), gl = emptyList(), gr = emptyList())
        val home = rule.onNodeWithTag("couple_tab_home")
        home.performScrollToNode(hasTestTag("home_goal_empty")); rule.onNodeWithTag("home_goal_empty").assertExists()
        home.performScrollToNode(hasTestTag("home_tx_empty")); rule.onNodeWithTag("home_tx_empty").assertExists()
        home.performScrollToNode(hasTestTag("home_groceries")); rule.onNodeWithText("Daftar belanja masih kosong").assertExists()
        home.performScrollToNode(hasTestTag("home_qa_goal"))
        rule.onNodeWithTag("home_qa_goal").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_goals").assertExists()
        rule.onNodeWithTag("goals_empty").assertExists()
        rule.onNodeWithText("Buat target pertama").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Target impian baru").assertExists()
    }

    @Test
    fun unpairedHomeShowsAliveWaitingCard() {
        render(sp = space.copy(partner2Uid = null, partner2Name = null, partner2Role = null))
        rule.onNodeWithTag("card_invite_partner").assertExists()
        rule.onNodeWithTag("waiting_dot").assertExists()
        rule.onNodeWithText("Setelah ini").assertExists()
        rule.onNodeWithText("Ketuk untuk menyalin").assertExists()
        rule.onNodeWithTag("text_invite_code", useUnmergedTree = true).assertExists()
    }

    // ---------------------------------------------------------------- urungkan

    @Test
    fun deleteGoalCanBeUndoneAndOtherwiseCommits() {
        val deleted = mutableListOf<String>()
        render(onDeleteGoal = { deleted += it })
        rule.onNodeWithTag("couple_nav_plan").performClick(); rule.waitForIdle()
        rule.onAllNodesWithTag("goal_row").assertCountEquals(2)
        rule.onAllNodesWithTag("btn_delete_goal_row")[0].performClick(); rule.waitForIdle()
        rule.onNodeWithTag("undo_bar").assertExists()
        rule.onAllNodesWithTag("goal_row").assertCountEquals(1) // baris langsung hilang dari layar
        assertEquals(emptyList<String>(), deleted)
        rule.onNodeWithTag("btn_undo").performClick(); rule.waitForIdle()
        rule.onAllNodesWithTag("goal_row").assertCountEquals(2)
        rule.onAllNodesWithTag("undo_bar").assertCountEquals(0)
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 500); rule.waitForIdle()
        assertEquals(emptyList<String>(), deleted) // sudah diurungkan, tidak ada yang dikirim
        // Tanpa Urungkan: dikirim setelah jeda
        rule.onAllNodesWithTag("btn_delete_goal_row")[1].performClick(); rule.waitForIdle()
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 500); rule.waitForIdle()
        assertEquals(listOf("g2"), deleted)
        rule.onAllNodesWithTag("undo_bar").assertCountEquals(0)
    }

    @Test
    fun deleteGroceryAndTransactionUseUndoToo() {
        val delGr = mutableListOf<String>(); val delTx = mutableListOf<String>()
        render(onDeleteGrocery = { delGr += it }, onDeleteTx = { delTx += it })
        rule.onNodeWithTag("couple_nav_plan").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Belanja").performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Hapus Sabun cuci").performClick(); rule.waitForIdle()
        rule.onNodeWithText("\"Sabun cuci\" dihapus").assertExists()
        rule.onNodeWithTag("btn_undo").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Sabun cuci").assertExists()
        assertEquals(emptyList<String>(), delGr)
        rule.onNodeWithTag("couple_nav_money").performClick(); rule.waitForIdle()
        rule.onAllNodesWithTag("btn_delete_tx")[0].performClick(); rule.waitForIdle()
        rule.onNodeWithTag("undo_bar").assertExists()
        // Saldo langsung memperhitungkan penghapusan tertunda: baris tersisa satu
        rule.onAllNodesWithTag("tx_card").assertCountEquals(1)
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 500); rule.waitForIdle()
        assertEquals(listOf("t1"), delTx)
    }

    @Test
    fun leavingTheScreenCommitsPendingDelete() {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        val deleted = mutableListOf<String>()
        var show by mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                Box(Modifier.fillMaxSize().background(BankBg)) {
                    if (show) CoupleCollaborationScreen(
                        coupleSpace = space, myUid = "u1", sharedTransactions = txs, familyGoals = goals, groceries = groceries,
                        financialHealth = SerumaConstants.calculateFinancialHealth(txs, goals),
                        onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = {}, onAddReaction = { _, _ -> },
                        onAddGoal = { _, _, _, _ -> }, onDeleteGoal = { deleted += it },
                        onDepositGoal = { _, _ -> }, onAddGrocery = { _, _, _, _ -> }, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {},
                        onInvitePartnerClick = {}
                    )
                }
            }
        }
        rule.onNodeWithTag("couple_nav_plan").performClick(); rule.waitForIdle()
        rule.onAllNodesWithTag("btn_delete_goal_row")[0].performClick(); rule.waitForIdle()
        assertEquals(emptyList<String>(), deleted)
        show = false; rule.waitForIdle()
        assertEquals(listOf("g1"), deleted) // tidak hilang diam-diam saat meninggalkan layar
    }

    // ---------------------------------------------------------------- memuat dan galat

    @Test
    fun loadingShowsSkeletonAndErrorOffersRetry() {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        var retried = 0
        var showError by mutableStateOf(false)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                Box(Modifier.fillMaxSize().background(BankBg)) {
                    if (showError) CoupleLoadError(message = "Tidak ada koneksi.", onRetry = { retried++ }) else CoupleLoading()
                }
            }
        }
        rule.onNodeWithTag("couple_skeleton").assertExists()
        rule.onNodeWithText("Memuat ruang pasangan").assertExists()
        showError = true; rule.waitForIdle()
        rule.onNodeWithText("Ruang pasangan belum bisa dimuat").assertExists()
        rule.onNodeWithTag("btn_couple_retry").performClick()
        assertEquals(1, retried)
    }

    // ---------------------------------------------------------------- huruf besar

    @Test
    fun navigationStaysReachableAtFontScale2() {
        render(fontScale = 2f)
        listOf("money" to "couple_tab_cash", "plan" to "couple_tab_goals", "talk" to "couple_tab_chat", "home" to "couple_tab_home").forEach { (nav, tab) ->
            rule.onNodeWithTag("couple_nav_$nav").performClick(); rule.waitForIdle()
            rule.onNodeWithTag(tab).assertExists()
        }
    }
}
