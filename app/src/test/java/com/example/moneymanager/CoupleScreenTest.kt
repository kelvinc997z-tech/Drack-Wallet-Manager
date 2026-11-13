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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.screens.ThousandsTransformation
import com.example.ui.screens.filterTransactions
import com.example.ui.screens.goalDaysLeft
import com.example.ui.screens.goalMonthlyNeed
import com.example.ui.screens.groupByMonth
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
import com.example.ui.screens.UNDO_MILLIS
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

    /** Tangkapan jendela dialog/lembar bawah teratas (lembar dirender di jendela terpisah). */
    private fun shotDialog(name: String) {
        rule.waitForIdle()
        val dir = File(System.getProperty("couple.shots.dir") ?: "build/couple-shots").apply { mkdirs() }
        val v = (ShadowDialog.getLatestDialog() as android.app.Dialog).window!!.decorView
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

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
                            onUpdateIncomes = { _, _ -> }, onAddGoal = { _, _, _, _ -> }, onDepositGoal = { _, _ -> },
                            onAddGrocery = {}, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {}, onAnswerCard = {},
                            onInvitePartnerClick = {}
                        )
                    }
                }
            }
        }
        // Setiap fitur terjangkau paling banyak dua ketukan dari Beranda
        rule.onNodeWithTag("couple_tab_home").assertExists()
        shot("0-beranda")
        rule.onNodeWithTag("couple_nav_money").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_cash").assertExists(); shot("1-kas-bersama")
        rule.onNodeWithText("Kesehatan").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_health").assertExists(); shot("2-kesehatan")
        rule.onNodeWithText("Bagi Adil").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_fairshare").assertExists(); shot("3-bagi-adil")
        rule.onNodeWithTag("couple_nav_plan").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_goals").assertExists(); shot("4-impian")
        rule.onNodeWithText("Belanja").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_groceries").assertExists(); shot("5-belanja")
        rule.onNodeWithTag("couple_nav_talk").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_cards").assertExists(); shot("6-kartu-obrolan")
        rule.onNodeWithTag("couple_nav_cycle").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("couple_tab_cycle").assertExists()
        rule.onNodeWithTag("couple_nav_talk").performClick(); rule.waitForIdle()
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

    private val day = 86_400_000L
    private val now = System.currentTimeMillis()

    private fun showScreen(
        tx: List<SharedTransaction>, gl: List<FamilyGoal>, gr: List<GroceryItem>,
        onEditTx: (String, String, Double) -> Unit = { _, _, _ -> },
        onDeleteTx: (String) -> Unit = {},
        onEditGoal: (String, String, Double, Long?) -> Unit = { _, _, _, _ -> },
        onClear: (List<String>) -> Unit = {},
        wallets: List<com.example.data.model.CoupleWallet> = SerumaConstants.DEFAULT_WALLETS.mapIndexed { i, (n, ic) -> com.example.data.model.CoupleWallet("w_default_$i", n, ic, i) },
        onSaveWallet: (String?, String, String) -> Unit = { _, _, _ -> },
        onDeleteWallet: (String) -> Unit = {},
    ) {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Box(Modifier.fillMaxSize().background(BankBg)) {
                        CoupleCollaborationScreen(
                            coupleSpace = space, myUid = "u1", sharedTransactions = tx, familyGoals = gl, groceries = gr,
                            conversationCards = emptyList(), financialHealth = SerumaConstants.calculateFinancialHealth(tx, gl),
                            onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = onDeleteTx,
                            onEditSharedTransaction = { id, t, a, _, _, _, _, _ -> onEditTx(id, t, a) },
                            onAddReaction = { _, _ -> }, onUpdateIncomes = { _, _ -> },
                            onAddGoal = { _, _, _, _ -> }, onEditGoal = onEditGoal, onDeleteGoal = {}, onDepositGoal = { _, _ -> },
                            onAddGrocery = {}, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {}, onClearBoughtGroceries = onClear,
                            onAnswerCard = {}, onInvitePartnerClick = {},
                            wallets = wallets, onSaveWallet = onSaveWallet, onDeleteWallet = onDeleteWallet
                        )
                    }
                }
            }
        }
        // Pengujian di sini bermula dari bagian Uang (kas bersama)
        rule.onNodeWithTag("couple_nav_money").performClick()
        rule.waitForIdle()
    }

    @Test
    fun helpersGroupFilterAndGoalMath() {
        val old = SharedTransaction("a", "Lama", 10.0, "EXPENSE", dateMillis = now - 70 * day)
        val list = listOf(txs[0], txs[1], old)
        assertEquals(2, filterTransactions(list, 1).size)
        assertEquals(1, filterTransactions(list, 2).size)
        assertEquals(3, filterTransactions(list, 0).size)
        assertEquals(2, groupByMonth(list).size)
        assertEquals(10, goalDaysLeft(now + 10 * day, now))
        assertEquals(-2, goalDaysLeft(now - 2 * day, now))
        assertEquals(null, goalDaysLeft(null, now))
        // sisa 4,5 juta, 60 hari = 2 bulan
        assertEquals(2_250_000.0, goalMonthlyNeed(FamilyGoal("g", "x", 10_000_000.0, 5_500_000.0), 60), 0.01)
        val t = ThousandsTransformation.filter(AnnotatedString("1250000"))
        assertEquals("1.250.000", t.text.text)
        assertEquals(9, t.offsetMapping.originalToTransformed(7))
        assertEquals(7, t.offsetMapping.transformedToOriginal(9))
        assertEquals("999", ThousandsTransformation.filter(AnnotatedString("999")).text.text)
    }

    @Test
    fun editAndDeleteTransactionFromSheet() {
        var edited: Triple<String, String, Double>? = null
        var deleted: String? = null
        showScreen(txs, goals, groceries, onEditTx = { id, t, a -> edited = Triple(id, t, a) }, onDeleteTx = { deleted = it })
        shot("1b-kas-bulan-filter")
        rule.onAllNodesWithTag("tx_card")[1].performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Ubah transaksi").assertExists()
        shot("1c-ubah-transaksi")
        rule.onNodeWithTag("input_shared_tx_amount").performTextReplacement("2000000")
        rule.onNodeWithTag("btn_save_shared_tx").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Triple("t2", "Belanja bulanan", 2_000_000.0), edited)
        rule.onAllNodesWithTag("tx_card")[0].performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("btn_delete_shared_tx").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("undo_bar").assertExists()
        assertEquals(null, deleted)
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 200); rule.waitForIdle()
        assertEquals("t1", deleted)
    }

    @Test
    fun goalsShowDeadlineAndGroceriesClearBought() {
        var cleared: List<String>? = null
        var editedGoal: String? = null
        val gl = listOf(
            FamilyGoal("g1", "Liburan Bali", 15_000_000.0, 6_500_000.0, targetDateMillis = now + 90 * day),
            FamilyGoal("g2", "Dana darurat", 30_000_000.0, 30_000_000.0),
            FamilyGoal("g3", "Motor", 20_000_000.0, 1_000_000.0, targetDateMillis = now - 5 * day),
        )
        showScreen(txs, gl, groceries, onEditGoal = { id, _, _, _ -> editedGoal = id }, onClear = { cleared = it })
        rule.onNodeWithTag("couple_nav_plan").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Impian tercapai, selamat berdua! 🎉").assertExists()
        shot("4b-impian-tenggat")
        rule.onAllNodesWithTag("btn_edit_goal")[0].performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Ubah target impian").assertExists()
        shot("4c-ubah-impian")
        rule.onNodeWithTag("btn_save_goal").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("g1", editedGoal)
        rule.onNodeWithText("Belanja").performClick()
        rule.waitForIdle()
        shot("5b-belanja-hapus-dibeli")
        rule.onNodeWithTag("btn_clear_bought").performClick()
        rule.waitForIdle()
        // Ditahan dulu dengan tombol Urungkan, baru dikirim setelah jeda
        rule.onNodeWithTag("undo_bar").assertExists()
        assertEquals(null, cleared)
        shot("5c-belanja-urungkan")
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 200); rule.waitForIdle()
        assertEquals(listOf("i2"), cleared)
    }

    @Test
    fun walletNameRules() {
        val ws = listOf(com.example.data.model.CoupleWallet("a", "Dana Liburan"), com.example.data.model.CoupleWallet("b", "Darurat"))
        assertEquals(null, com.example.data.model.walletNameProblem("Mobil", ws))
        assertEquals("Nama kantong wajib diisi", com.example.data.model.walletNameProblem("   ", ws))
        assertEquals("Nama kantong sudah ada", com.example.data.model.walletNameProblem("dana  liburan", ws))
        assertEquals(null, com.example.data.model.walletNameProblem("Dana Liburan", ws, selfId = "a")) // nama sendiri boleh
        assertEquals("Nama kantong maksimal 40 karakter", com.example.data.model.walletNameProblem("x".repeat(41), ws))
    }

    @Test
    fun walletsAddEditAndDeleteBySwipe() {
        val saved = mutableListOf<Triple<String?, String, String>>()
        val deleted = mutableListOf<String>()
        showScreen(txs, goals, groceries, onSaveWallet = { id, n, i -> saved += Triple(id, n, i) }, onDeleteWallet = { deleted += it })
        rule.onNodeWithTag("btn_manage_wallets").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("wallet_manager").assertExists()
        rule.onNodeWithTag("wallet_row_w_default_1").assertExists()
        shotDialog("1d-kelola-kantong")
        // geser kanan = ubah
        rule.onNodeWithTag("wallet_row_w_default_1").performTouchInput { swipeRight() }
        rule.waitForIdle()
        rule.onNodeWithTag("swipe_btn_edit").performClick() // geser membuka panel Ubah | Hapus; aksi jalan saat tombolnya diketuk
        rule.waitForIdle()
        rule.onNodeWithTag("wallet_editor").assertExists()
        shotDialog("1e-ubah-kantong")
        rule.onNodeWithTag("wallet_name_input").performTextReplacement("Dana Liburan")
        rule.onNodeWithTag("btn_save_wallet").performClick()
        rule.waitForIdle()
        assertEquals(listOf(Triple<String?, String, String>("w_default_1", "Dana Liburan", "🎯")), saved)
        // geser kiri = hapus, ditahan dengan Urungkan di dalam lembar
        rule.onNodeWithTag("wallet_row_w_default_2").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(emptyList<String>(), deleted) // geser saja belum menghapus apa pun
        rule.onNodeWithTag("swipe_btn_delete").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<String>(), deleted) // belum dikirim selama masih bisa diurungkan
        rule.onNodeWithTag("undo_bar").assertExists()
        shotDialog("1f-kantong-urungkan")
        rule.mainClock.advanceTimeBy(UNDO_MILLIS + 200); rule.waitForIdle()
        assertEquals(listOf("w_default_2"), deleted)
        // kantong baru; nama kembar menonaktifkan Simpan
        rule.onNodeWithTag("btn_new_wallet").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("wallet_name_input").performTextReplacement("Tabungan Impian")
        rule.onNodeWithTag("btn_save_wallet").assertIsNotEnabled()
        rule.onNodeWithTag("wallet_name_input").performTextReplacement("Mobil")
        rule.onNodeWithTag("btn_save_wallet").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(Triple<String?, String, String>(null, "Mobil", ""), saved.last())
    }

    @Test
    fun lastWalletCannotBeDeleted() {
        val deleted = mutableListOf<String>()
        val one = listOf(com.example.data.model.CoupleWallet("only", "Satu-satunya", "🏠", 0))
        showScreen(txs, goals, groceries, wallets = one, onDeleteWallet = { deleted += it })
        rule.onNodeWithTag("btn_manage_wallets").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("wallet_row_only").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithTag("swipe_btn_delete").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("undo_bar").assertCountEquals(0)
        assertEquals(emptyList<String>(), deleted)
    }

    // ------------------------------------------------------------------ tab Siklus

    private val cycleToday = java.time.LocalDate.of(2026, 11, 13)
    private fun cd(s: String) = java.time.LocalDate.parse(s)

    /** Riwayat contoh: haid 1 Jul, 29 Jul, 27 Agu, 23 Sep, 21 Okt (5 hari), jadi siklus 28/29/27/28, berikutnya 18 Nov. */
    private fun cycleHistory(): Map<java.time.LocalDate, com.example.data.model.CycleDay> {
        val days = mutableListOf<com.example.data.model.CycleDay>()
        listOf("2026-07-01", "2026-07-29", "2026-08-27", "2026-09-23", "2026-10-21").forEach { st ->
            (0 until 5).forEach { days += com.example.data.model.CycleDay(cd(st).plusDays(it.toLong()), flow = if (it < 2) 3 else 2) }
        }
        days[days.indexOfFirst { it.day == cd("2026-10-21") }] =
            com.example.data.model.CycleDay(cd("2026-10-21"), 3, listOf("cramps", "fatigue"), "sad", "Hari pertama, cukup lelah.")
        days += com.example.data.model.CycleDay(cd("2026-11-02"), 0, listOf("headache"), "neutral", "Sakit kepala sore hari.")
        days += com.example.data.model.CycleDay(cd("2026-11-10"), 0, emptyList(), "happy", null)
        return days.associateBy { it.day }
    }

    /** Menampilkan tab Siklus dengan aksi tiruan yang meniru ViewModel (menulis ke state lokal). */
    private fun showCycle(
        initial: com.example.data.model.CycleUiState,
        failSaves: Boolean = false,
        onSavedSettings: (com.example.data.model.CycleSettings) -> Unit = {},
        onDeletedAll: () -> Unit = {},
        dark: Boolean = true,
        onNotify: (Boolean) -> Unit = {},
    ): androidx.compose.runtime.MutableState<com.example.data.model.CycleUiState> {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        val st = androidx.compose.runtime.mutableStateOf(initial)
        val actions = com.example.ui.screens.CycleActions(
            onSaveDay = { d, done -> if (failSaves) done(false) else { st.value = st.value.copy(days = st.value.days + (d.day to d)); done(true) } },
            onDeleteDay = { d, done -> st.value = st.value.copy(days = st.value.days - d); done(true) },
            onSaveSettings = { s, done -> st.value = st.value.copy(settings = s); onSavedSettings(s); done(true) },
            onSetPartnerNotify = { on -> onNotify(on); st.value = st.value.copy(partnerNotify = on) },
            onDeleteAll = { done -> st.value = st.value.copy(days = emptyMap(), settings = com.example.data.model.CycleSettings()); onDeletedAll(); done(true) },
        )
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else androidx.compose.ui.graphics.Color.White)) {
                        CoupleCollaborationScreen(
                            coupleSpace = space, myUid = "u1", sharedTransactions = txs, familyGoals = goals, groceries = groceries,
                            conversationCards = emptyList(), financialHealth = SerumaConstants.calculateFinancialHealth(txs, goals),
                            onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = {}, onAddReaction = { _, _ -> },
                            onUpdateIncomes = { _, _ -> }, onAddGoal = { _, _, _, _ -> }, onDepositGoal = { _, _ -> },
                            onAddGrocery = {}, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {}, onAnswerCard = {},
                            onInvitePartnerClick = {},
                            cycleState = st.value, cycleActions = actions, cycleToday = cycleToday
                        )
                    }
                }
            }
        }
        rule.onNodeWithTag("couple_nav_cycle").performClick()
        rule.waitForIdle()
        return st
    }

    private fun openDay(iso: String) {
        rule.onNodeWithTag("cycle_day_$iso").performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun cycleTabLogsPeriodAndStatusCardChanges() {
        val st = showCycle(com.example.data.model.CycleUiState(loaded = true))
        rule.onNodeWithTag("couple_tab_hint").assertExists()
        rule.onNodeWithText("Belum ada catatan haid").assertExists()
        rule.onNodeWithText("Haid mulai hari ini").assertExists()
        rule.onAllNodesWithTag("cycle_seg_partner").assertCountEquals(0)
        shot("siklus-0-kosong")
        // catat hari ini lewat lembar hari
        openDay("2026-11-13")
        rule.onNodeWithTag("cycle_day_sheet").assertExists()
        rule.onNodeWithTag("cycle_flow_2").performClick()
        rule.onNodeWithTag("cycle_sym_cramps").performClick()
        rule.onNodeWithTag("cycle_mood_sad").performClick()
        rule.onNodeWithTag("cycle_note").performTextReplacement("Catatan uji")
        rule.onNodeWithTag("cycle_btn_save_day").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("cycle_day_sheet").assertCountEquals(0)
        val saved = st.value.days.getValue(cycleToday)
        assertEquals(2, saved.flow); assertEquals(listOf("cramps"), saved.symptoms); assertEquals("sad", saved.mood); assertEquals("Catatan uji", saved.note)
        rule.onNodeWithTag("cycle_status_title").assertExists()
        rule.onNodeWithText("Hari ke-1 siklus · Fase menstruasi").assertExists()
        rule.onNodeWithText("Haid selesai hari ini").assertExists()
        rule.onNodeWithTag("cycle_day_2026-11-13").assertContentDescriptionContains("haid", substring = true)
        rule.onNodeWithTag("cycle_day_2026-11-13").assertContentDescriptionContains("ada catatan", substring = true)
        rule.onNodeWithTag("cycle_day_2026-11-13").assertContentDescriptionContains("hari ini", substring = true)
        // "Haid selesai hari ini" menghapus aliran hari ini
        rule.onNodeWithTag("cycle_btn_toggle").performClick()
        rule.waitForIdle()
        assertEquals(0, st.value.days.getValue(cycleToday).flow)
        rule.onNodeWithText("Haid mulai hari ini").assertExists()
        // tombol utama mencatat hari ini sebagai haid
        rule.onNodeWithTag("cycle_btn_toggle").performClick()
        rule.waitForIdle()
        assertEquals(2, st.value.days.getValue(cycleToday).flow)
        rule.onNodeWithText("Hari ke-1 siklus · Fase menstruasi").assertExists()
    }

    @Test
    fun cycleBackfillWorksAndFutureDaysAreViewOnly() {
        val st = showCycle(com.example.data.model.CycleUiState(loaded = true))
        openDay("2026-11-10")
        rule.onNodeWithTag("cycle_flow_3").performClick()
        rule.onNodeWithTag("cycle_btn_save_day").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(3, st.value.days.getValue(cd("2026-11-10")).flow)
        rule.onNodeWithText("Hari ke-4 siklus · Fase folikular").assertExists()
        // besok: hanya lihat
        openDay("2026-11-14")
        rule.onNodeWithTag("cycle_day_close").assertExists()
        rule.onAllNodesWithTag("cycle_btn_save_day").assertCountEquals(0)
        rule.onAllNodesWithTag("cycle_flow_1").assertCountEquals(0)
        rule.onNodeWithTag("cycle_day_close").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("cycle_day_sheet").assertCountEquals(0)
        assertEquals(null, st.value.days[cd("2026-11-14")])
    }

    @Test
    fun cycleFailedSaveKeepsSheetAndTypedValues() {
        showCycle(com.example.data.model.CycleUiState(loaded = true), failSaves = true)
        openDay("2026-11-12")
        rule.onNodeWithTag("cycle_note").performTextReplacement("Jangan hilang")
        rule.onNodeWithTag("cycle_flow_1").performClick()
        rule.onNodeWithTag("cycle_btn_save_day").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_day_sheet").assertExists()
        rule.onNodeWithText("Jangan hilang").assertExists()
        rule.onNodeWithTag("cycle_btn_save_day").assertIsEnabled()
    }

    @Test
    fun cycleDeleteDayEntry() {
        val st = showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true))
        openDay("2026-11-02")
        rule.onNodeWithTag("cycle_btn_delete_day").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(null, st.value.days[cd("2026-11-02")])
    }

    @Test
    fun cyclePartnerSwitchOnlyWhenPartnerSharesAndShowsSummaryOnly() {
        val share = com.example.data.model.CycleShare(com.example.data.model.CyclePhase.FOLIKULAR, 9, cd("2026-11-25"), 12, "2026-11-13T01:00:00Z")
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true))
        rule.onAllNodesWithTag("cycle_seg_partner").assertCountEquals(0)
    }

    @Test
    fun cyclePartnerSummaryIsReadOnlyAndNeverShowsRawEntries() {
        val share = com.example.data.model.CycleShare(com.example.data.model.CyclePhase.FOLIKULAR, 9, cd("2026-11-25"), 12, "2026-11-13T01:00:00Z")
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true, partnerShare = share))
        rule.onNodeWithTag("cycle_seg_partner").performScrollTo().assertExists()
        rule.onNodeWithTag("cycle_seg_partner").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Pasangan sedang di fase folikular").assertExists()
        rule.onNodeWithText("Hari ke-9 siklus").assertExists()
        rule.onNodeWithText("Haid berikutnya diperkirakan 25 November (12 hari lagi)").assertExists()
        rule.onAllNodesWithTag("cycle_calendar").assertCountEquals(0)
        rule.onAllNodesWithTag("cycle_btn_toggle").assertCountEquals(0)
        rule.onAllNodesWithTag("cycle_open_settings").assertCountEquals(0)
        rule.onNodeWithTag("cycle_disclaimer").assertExists()
        shot("siklus-6-pasangan")
        rule.onNodeWithTag("cycle_seg_me").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_calendar").assertExists()
    }

    @Test
    fun cycleSettingsSheetShowsDisclaimerSavesAndDeletesAllWithConfirmation() {
        var saved: com.example.data.model.CycleSettings? = null
        var deleted = false
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true), onSavedSettings = { saved = it }, onDeletedAll = { deleted = true })
        rule.onNodeWithTag("cycle_open_settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_settings_sheet").assertExists()
        rule.onNodeWithTag("cycle_settings_disclaimer").assertExists()
        rule.onNodeWithTag("cycle_settings_disclaimer").assertTextEquals("Perkiraan berdasarkan rata-rata catatan Anda. Bukan alat kontrasepsi dan bukan diagnosis medis. Konsultasikan ke tenaga kesehatan bila siklus tidak teratur atau ada keluhan.")
        shotDialog("siklus-5-pengaturan")
        // batas: 21..45 dan 2..10
        repeat(10) { rule.onNodeWithTag("cycle_len_minus").performClick() }
        rule.onNodeWithTag("cycle_len_value").assertTextEquals("21 hari")
        repeat(10) { rule.onNodeWithTag("period_len_plus").performClick() }
        rule.onNodeWithTag("period_len_value").assertTextEquals("10 hari")
        rule.onNodeWithTag("cycle_share_switch").performClick()
        rule.onNodeWithTag("cycle_btn_save_settings").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(com.example.data.model.CycleSettings(21, 10, true), saved)
        // hapus semua: perlu konfirmasi
        rule.onNodeWithTag("cycle_open_settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_btn_delete_all").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(false, deleted)
        shotDialog("siklus-5b-hapus-semua")
        rule.onNodeWithTag("cycle_btn_delete_all_cancel").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(false, deleted)
        rule.onNodeWithTag("cycle_btn_delete_all").performScrollTo().performClick()
        rule.onNodeWithTag("cycle_btn_delete_all_confirm").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(true, deleted)
        rule.onNodeWithText("Belum ada catatan haid").assertExists()
    }

    @Test
    fun cycleScreenshotsWithHistoryAndPredictions() {
        val share = com.example.data.model.CycleShare(com.example.data.model.CyclePhase.FOLIKULAR, 9, cd("2026-11-25"), 12, "2026-11-13T01:00:00Z")
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true, partnerShare = share))
        rule.onNodeWithText("Hari ke-24 siklus · Fase luteal").assertExists()
        rule.onNodeWithText("Haid berikutnya diperkirakan 18 November (5 hari lagi)").assertExists()
        rule.onNodeWithTag("cycle_day_2026-11-04").assertContentDescriptionContains("perkiraan ovulasi", substring = true)
        rule.onNodeWithTag("cycle_day_2026-11-01").assertContentDescriptionContains("perkiraan masa subur", substring = true)
        rule.onNodeWithTag("cycle_day_2026-11-19").assertContentDescriptionContains("perkiraan haid", substring = true)
        rule.onNodeWithTag("cycle_regularity").assertTextEquals("Teratur")
        shot("siklus-1-kalender")
        rule.onNodeWithTag("cycle_legend").performScrollTo()
        shot("siklus-1b-legenda")
        rule.onNodeWithTag("cycle_insights").performScrollTo()
        shot("siklus-3-wawasan")
        rule.onNodeWithTag("cycle_disclaimer").performScrollTo()
        shot("siklus-3b-penafian")
        // bulan berikutnya menampilkan perkiraan haid siklus berikutnya
        rule.onNodeWithTag("cycle_next_month").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_day_2026-12-17").assertContentDescriptionContains("perkiraan haid", substring = true)
        shot("siklus-1c-bulan-depan")
        rule.onNodeWithTag("cycle_prev_month").performClick()
        rule.onNodeWithTag("cycle_prev_month").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_day_2026-10-22").assertContentDescriptionContains("haid", substring = true)
        shot("siklus-1d-bulan-lalu")
        rule.onNodeWithTag("cycle_next_month").performClick()
        rule.waitForIdle()
        openDay("2026-11-02")
        rule.onNodeWithTag("cycle_day_sheet").assertExists()
        shotDialog("siklus-2-lembar-hari")
    }

    @Test
    fun cycleLightThemeScreenshot() {
        ThemeState.isDark = false // Ink/Dim membaca ThemeState; di aplikasi nyata ia selalu sejalan dengan LocalIsDark
        try {
            showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true), dark = false)
            shot("siklus-7-terang")
            rule.onNodeWithTag("cycle_open_settings").performScrollTo().performClick()
            rule.waitForIdle()
            shotDialog("siklus-7b-terang-pengaturan")
        } finally { ThemeState.isDark = true }
    }

    @Test
    fun cycleNotifySectionOnlyWhenPartnerSharesAndPermissionGatesTheSwitch() {
        val share = com.example.data.model.CycleShare(com.example.data.model.CyclePhase.FOLIKULAR, 9, cd("2026-11-25"), 12, "2026-11-13T01:00:00Z")
        // tanpa ringkasan pasangan: bagian tidak ada
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true))
        rule.onNodeWithTag("cycle_open_settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("cycle_notify_section").assertCountEquals(0)
        // kalimat transparansi untuk pemilik selalu ada
        rule.onNodeWithText("Bila pasangan menyalakannya", substring = true).assertExists()
    }

    @Test
    fun cycleNotifySwitchStaysOffWhenPermissionNotGrantedAndTurnsOnWhenGranted() {
        val share = com.example.data.model.CycleShare(com.example.data.model.CyclePhase.FOLIKULAR, 9, cd("2026-11-25"), 12, "2026-11-13T01:00:00Z")
        val calls = mutableListOf<Boolean>()
        showCycle(com.example.data.model.CycleUiState(days = cycleHistory(), loaded = true, partnerShare = share), onNotify = { calls += it })
        rule.onNodeWithTag("cycle_open_settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("cycle_notify_section").performScrollTo().assertExists()
        shotDialog("siklus-8-notifikasi-pasangan")
        // izin belum ada (Android 13+): peminta izin dibuka, status tidak berubah
        rule.onNodeWithTag("cycle_notify_switch").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(emptyList<Boolean>(), calls)
        // izin diberikan: menyala, lalu bisa dimatikan
        org.robolectric.Shadows.shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        rule.onNodeWithTag("cycle_notify_switch").performClick()
        rule.waitForIdle()
        assertEquals(listOf(true), calls)
        rule.onNodeWithTag("cycle_notify_switch").performClick()
        rule.waitForIdle()
        assertEquals(listOf(true, false), calls)
    }
}
