package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pulau pencatat otomatis: logika tebakan (JVM) + alur Terdeteksi → Tambah → Urungkan + tangkapan layar terang/gelap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h1000dp-xxhdpi")
class CaptureIslandTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before fun setUp() { I18n.set(app, I18n.Lang.ID); CaptureIslandCenter.resetForTest() }

    private fun draft(note: String, expense: Boolean = true, amount: Long = 42_800) = NotifDraft(amount, expense, note, "Chase")

    @Test fun kindAndConfidence() {
        assertEquals(DetectKind.DEBIT, CaptureIslandCenter.kindOf(draft("Blue Bottle Coffee")))
        assertEquals(DetectKind.CREDIT, CaptureIslandCenter.kindOf(draft("PT Maju", expense = false)))
        assertEquals(DetectKind.AUTOPAY, CaptureIslandCenter.kindOf(draft("Netflix langganan")))
        assertTrue(CaptureIslandCenter.lowConfidence(draft("")))
        assertTrue(!CaptureIslandCenter.lowConfidence(draft("Warung Bu Tini")))
    }

    @Test fun categoryGuessFromMerchant() {
        assertEquals("food", CaptureIslandCenter.guessCategoryId(draft("Blue Bottle Coffee")))
        assertEquals("trans", CaptureIslandCenter.guessCategoryId(draft("GRAB*RIDE")))
        assertEquals("sal", CaptureIslandCenter.guessCategoryId(draft("Gaji PT Maju", expense = false)))
        // Penerima tak dikenal: jatuh ke kategori "lain" bila ada, jika tidak null (formulir dibuka, pengguna memilih)
        val unknown = CaptureIslandCenter.guessCategoryId(draft("Toko Xyz"))
        assertTrue(unknown == null || categoryOf(unknown).income == false)
    }

    private fun page(dark: Boolean, content: @androidx.compose.runtime.Composable ColumnScope.() -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                Column(
                    Modifier.fillMaxSize().background(if (dark) Color(0xFF0E0E12) else Color(0xFFF3F5F9)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.Start, content = content
                )
            }
        }
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        val dir = File(System.getProperty("notif.shots.dir") ?: "build/notif-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun gallery(dark: Boolean) = page(dark) {
        IslandPill(IslandState.Minimal)
        IslandPill(IslandState.Detected(DetectKind.DEBIT, "-Rp 42.800"))
        IslandPill(IslandState.Detected(DetectKind.CREDIT, "+Rp 3.200.000"))
        IslandPill(IslandState.Detected(DetectKind.AUTOPAY, "Rp 15.999"))
        IslandPill(IslandState.Added)
        IslandPill(IslandState.ReviewLater(2))
        IslandPill(IslandState.LowConfidence)
        IslandExpandedPrompt(
            IslandPrompt(
                "Chase", "Blue Bottle Coffee", "Rp42.800", true, "Makan", Icons.Rounded.LocalCafe, "Hari ini · 09:41",
                "Rp42.800 didebit dari a/c ••4417 di BLUE BOTTLE COFFEE pada 05-Des. Saldo Rp3.218.400",
                "Kategori ditebak dari nama penerima, bisa diubah"
            ),
            listOf("food" to "Makan"), {}, {}, {}, Modifier.fillMaxWidth()
        )
        IslandConfirmedUndo(IslandConfirmed("Makan", "Rp 42.800", 72), {}, Modifier.fillMaxWidth())
    }

    @Test fun galleryLight() { gallery(false); rule.onNodeWithTag("island_prompt").assertExists(); save("island-semua-keadaan-terang") }
    @Test fun galleryDark() { gallery(true); rule.onNodeWithTag("island_confirmed").assertExists(); save("island-semua-keadaan-gelap") }

    @Test fun flowDetectedToAddedAndUndo() {
        GooseyCenter.isForeground = true
        var undone: Long? = null
        var added: Pair<Long, String?>? = null
        CaptureIslandCenter.quickAdd = { o, cat -> added = o.id to cat; QuickAdded(77L, "Makan", 72) }
        CaptureIslandCenter.onUndo = { undone = it }
        CaptureIslandCenter.onTimeout = { }
        assertTrue(CaptureIslandCenter.offer(draft("Blue Bottle Coffee"), "com.chase", "Rp42.800 didebit di BLUE BOTTLE"))
        rule.setContent { CompositionLocalProvider(LocalIsDark provides true) { Box(Modifier.fillMaxSize().background(Color(0xFF0E0E12))) { CaptureIslandHost() } } }
        rule.waitForIdle()
        rule.onNodeWithTag("island_detected_debit").assertExists()
        save("island-alur-1-terdeteksi")
        rule.onNodeWithTag("island_detected_debit").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("island_prompt").assertExists()
        save("island-alur-2-tambah")
        rule.onNodeWithTag("island_add").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("island_confirmed").assertExists()
        assertEquals("food", added?.second)
        save("island-alur-3-urungkan")
        rule.onNodeWithTag("island_undo").performClick()
        rule.waitForIdle()
        assertEquals(77L, undone)
        assertNull(CaptureIslandCenter.current)
        GooseyCenter.isForeground = false
    }

    @Test fun unavailableInBackground() {
        GooseyCenter.isForeground = false
        CaptureIslandCenter.quickAdd = { _, _ -> null }
        assertTrue(!CaptureIslandCenter.offer(draft("X"), "p", null))
        CaptureIslandCenter.quickAdd = null
    }

    @Test fun queuedOffersBecomeReviewLaterAndTimeoutFallsBackToNotification() {
        GooseyCenter.isForeground = true
        val timedOut = mutableListOf<Long>()
        CaptureIslandCenter.quickAdd = { _, _ -> null }
        CaptureIslandCenter.onTimeout = { timedOut += it.draft.amount }
        CaptureIslandCenter.offer(draft("A", amount = 1000), "p", null)
        CaptureIslandCenter.offer(draft("B", amount = 2000), "p", null)
        rule.setContent { Box(Modifier.fillMaxSize()) { CaptureIslandHost() } }
        rule.waitForIdle()
        rule.onNodeWithTag("island_detected_debit").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("island_ignore").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("island_review_later").assertExists()
        rule.mainClock.advanceTimeBy(9_000)
        rule.waitForIdle()
        assertEquals(listOf(2000L), timedOut)
        assertNull(CaptureIslandCenter.current)
        GooseyCenter.isForeground = false
    }
}
