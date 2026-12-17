package com.example.moneymanager

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Memastikan lencana streak benar-benar bergerak (bingkai berbeda seiring waktu). Sejak ada Drako per tahap, lencana bergerak di semua tahap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class StreakAnimTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun frames(days: Int): Int {
        ThemeState.init(ApplicationProvider.getApplicationContext())
        val previousPerf = AppPrefs.perfMode
        val previousAnimation = AppPrefs.animation
        AppPrefs.choosePerfMode("off")
        AppPrefs.chooseAnimation("full")
        try {
            rule.setContent { StreakBadge(Streak(days, days, true), Modifier.background(Color.White).padding(20.dp)) }
            // Aset dimuat pada dispatcher IO, di luar jam animasi Compose.
            rule.waitUntil(timeoutMillis = 5_000) {
                rule.onAllNodesWithContentDescription(tr("Drako, maskot naga DRACK"), useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            val mascot = rule.onNodeWithTag("streak_badge_drako", useUnmergedTree = true)
            rule.mainClock.autoAdvance = false
            val seen = HashSet<Int>()
            repeat(12) {
                rule.mainClock.advanceTimeBy(150)
                val bitmap = mascot.captureToImage().asAndroidBitmap()
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                seen += pixels.contentHashCode()
            }
            return seen.size
        } finally {
            rule.mainClock.autoAdvance = true
            AppPrefs.choosePerfMode(previousPerf)
            AppPrefs.chooseAnimation(previousAnimation)
        }
    }

    @Test fun movesFromSevenDays() { val n = frames(9); println("FRAMES_9=$n"); assertTrue("harus bergerak, bingkai unik=$n", n > 3) }
    @Test fun movesBelowSevenWithDrako() { val n = frames(3); println("FRAMES_3=$n"); assertTrue("Drako bayi harus bergerak, bingkai unik=$n", n > 3) }

    @Test fun shownEvenAtZero() {
        ThemeState.init(ApplicationProvider.getApplicationContext())
        rule.setContent { StreakBadge(Streak(0, 0, false)) }
        rule.onNodeWithTag("streak_badge").assertIsDisplayed()
    }
}
