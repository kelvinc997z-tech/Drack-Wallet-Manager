package com.example.moneymanager

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AnimatedRp: mulai dari nol hanya sekali per kunci, selalu berakhir tepat di nilai akhir, dan bisa disembunyikan. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotionTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun berakhir_di_nilai_akhir_dan_sembunyi() {
        AppPrefs.init(ApplicationProvider.getApplicationContext())
        var hide = androidx.compose.runtime.mutableStateOf(false)
        rule.setContent { MaterialTheme(colorScheme = lightColorScheme()) {
            AnimatedRp(1_250_000L, hide.value, Color.Black, 20.sp, FontWeight.Bold, Modifier.testTag("rp"), once = "t1")
        } }
        rule.mainClock.advanceTimeBy(2000); rule.waitForIdle()
        rule.onNodeWithText(1_250_000L.rp()).assertExists()
        hide.value = true
        rule.mainClock.advanceTimeBy(500); rule.waitForIdle()
        rule.onNodeWithText("Rp ••••••").assertExists()
    }

    @Test fun gelombang_dan_riak_berhenti_sendiri() {
        AppPrefs.init(ApplicationProvider.getApplicationContext())
        var phase = -1f; var shot = -1f
        rule.mainClock.autoAdvance = false
        rule.setContent { phase = rememberSettlingPhase(cycles = 1f, millis = 1000); shot = rememberOneShot(millis = 500) }
        rule.mainClock.advanceTimeBy(300); rule.waitForIdle()
        val mid = phase
        rule.mainClock.advanceTimeBy(2000); rule.waitForIdle()
        val end = phase
        rule.mainClock.advanceTimeBy(2000); rule.waitForIdle()
        org.junit.Assert.assertTrue("gelombang harus bergerak lalu berhenti", mid > 0f && end > mid && phase == end)
        org.junit.Assert.assertEquals("riak tunggal berakhir di 1", 1f, shot, 0.001f)
    }
}
