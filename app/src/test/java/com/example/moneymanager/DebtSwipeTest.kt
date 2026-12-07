package com.example.moneymanager

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Geser di daftar Utang & Piutang: baris kembali ke tempat, dialog muncul, hapus/ubah berjalan. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class DebtSwipeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val acc = 5151L

    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = File(System.getProperty("couple.shots.dir") ?: "build/couple-shots").apply { mkdirs() }
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun setup(lang: I18n.Lang): MainViewModel {
        I18n.set(app, lang)
        val vm = MainViewModel(app)
        val dao = AppDb.build(app).dao()
        // Database Robolectric dipakai bersama antar tes: mulai dari daftar utang kosong agar baris yang diuji pasti tampil
        runBlocking { dao.debtsOnce().forEach { dao.deleteDebtEntriesOf(it.id); dao.deleteDebtById(it.id) } }
        runBlocking { dao.insertAccounts(listOf(AccountEntity(id = acc, name = "Uji", initialBalance = 1_000_000))) }
        repeat(30) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(15) }
        vm.saveDebt(null, DEBT_TYPE_DEBT, "Sari", 400_000, acc, System.currentTimeMillis(), null, "", true)
        repeat(30) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(15) }
        val d = runBlocking { dao.debtsOnce().first { it.personName == "Sari" } }
        vm.setDebtSettled(d.id, true)
        repeat(30) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(15) }
        rule.setContent {
            val s by vm.state.collectAsState()
            DebtScreen(s = s, vm = vm, onBack = {})
        }
        rule.waitForIdle()
        return vm
    }

    private fun idOf(name: String) = runBlocking { AppDb.build(app).dao().debtsOnce().first { it.personName == name }.id }
    // Yang bergeser adalah kotak dalam (diberi tag swipe_to_delete_row); kotak luar bertag debt_row_ tidak ikut bergeser
    private fun rowLeft(@Suppress("UNUSED_PARAMETER") id: Long) = rule.onNodeWithTag("swipe_to_delete_row").fetchSemanticsNode().positionInRoot.x
    private fun settleUi() { rule.mainClock.advanceTimeBy(1200); rule.waitForIdle() }
    private fun drag(id: Long, dx: Float, steps: Int = 14) = rule.onNodeWithTag("debt_row_$id").performTouchInput {
        down(center); repeat(steps) { moveBy(Offset(width * dx / steps, 0f)) }; up()
    }
    private val panelPx get() = 2 * 76f * app.resources.displayMetrics.density

    @Test fun swipeLeftOpensPanelAndHoldsIt() {
        setup(I18n.Lang.ID)
        val id = idOf("Sari"); val before = rowLeft(id)
        drag(id, -0.5f); settleUi()
        rule.onNodeWithTag("swipe_btn_edit").assertExists()
        rule.onNodeWithTag("swipe_btn_delete").assertExists()
        assertEquals("baris terbuka sebesar panel dan tidak macet di tengah", before - panelPx, rowLeft(id), 3f)
        rule.onAllNodesWithText("Hapus utang?").assertCountEquals(0) // tidak ada aksi otomatis
    }

    @Test fun deleteButtonAsksConfirmationClosesRowAndDeletes() {
        setup(I18n.Lang.ID)
        val id = idOf("Sari"); val before = rowLeft(id)
        drag(id, -0.5f); settleUi()
        rule.onNodeWithTag("swipe_btn_delete").performClick(); settleUi()
        rule.onNodeWithText("Hapus utang?").assertExists()
        assertEquals("panel menutup lagi", before, rowLeft(id), 3f)
        rule.onNodeWithText("Hapus").performClick(); rule.waitForIdle()
        repeat(30) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(15) }
        assertEquals(0, runBlocking { AppDb.build(app).dao().debtsOnce().count { it.personName == "Sari" } })
    }

    @Test fun swipeRightAlsoOpensPanelAndEditOpensEditor() {
        setup(I18n.Lang.ID)
        val id = idOf("Sari"); val before = rowLeft(id)
        drag(id, 0.5f); settleUi()
        assertEquals(before + panelPx, rowLeft(id), 3f)
        rule.onNodeWithTag("swipe_btn_edit").performClick(); settleUi()
        rule.onNodeWithTag("debt_name_input").assertExists()
        assertEquals("panel menutup", before, rowLeft(id), 3f)
    }

    @Test fun tappingOpenRowOnlyClosesIt() {
        setup(I18n.Lang.ID)
        val id = idOf("Sari"); val before = rowLeft(id)
        drag(id, -0.5f); settleUi()
        rule.onNodeWithTag("swipe_close_overlay").performClick(); settleUi()
        assertEquals(before, rowLeft(id), 3f)
        rule.onAllNodesWithTag("debt_name_input").assertCountEquals(0) // isi baris tidak ikut terpicu (tidak membuka editor)
    }

    @Test fun shortDragSpringsBackAndFastGestureStillOpens() {
        setup(I18n.Lang.ID)
        val id = idOf("Sari"); val before = rowLeft(id)
        drag(id, -0.08f, steps = 4); settleUi()
        assertEquals("tarikan pendek kembali", before, rowLeft(id), 3f)
        rule.onAllNodesWithTag("swipe_btn_delete").assertCountEquals(0)
        drag(id, -0.9f, steps = 20); settleUi() // gestur sangat cepat dan jauh: tertahan di batas panel, tidak lewat
        assertEquals(before - panelPx, rowLeft(id), 3f)
    }

    @Test fun englishScreenHasNoIndonesianLeftovers() {
        setup(I18n.Lang.EN)
        shot("swipe-4-inggris")
        val leftovers = listOf("Semua", "Utang (", "Piutang (", "Lunas", "Ketuk \"Ubah\"", "lunas")
            .filter { rule.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue("Teks Indonesia di layar Inggris: $leftovers", leftovers.isEmpty())
    }
}
