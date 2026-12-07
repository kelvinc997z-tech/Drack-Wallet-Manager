package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Kartu DRACK Pro di Pengaturan HP: early adopter + belum Pro (salin kode), dengan tangkapan layar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h520dp-xxhdpi")
class ProShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun proRowsStatesAndShot() {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        var copied = ""
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    Column(Modifier.fillMaxSize().background(BankBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ProRows(Triple(true, "early", "DRK-7F3A91C2"), failed = false, onRetry = {}, onCopy = {})
                        ProRows(Triple(false, null, "DRK-7F3A91C2"), failed = false, onRetry = {}, onCopy = { copied = it })
                    }
                }
            }
        }
        rule.onNodeWithTag("pro_code").performClick()
        assertEquals("DRK-7F3A91C2", copied)
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        val dir = File(System.getenv("PRO_SHOTS_DIR") ?: "build/pro-shots").apply { mkdirs() }
        File(dir, "pro-hp.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Layar fitur Pro untuk akun Gratis: tombol Upgrade membuka dialog (Pro.upgrade). */
    @Test fun lockedScreenOpensUpgrade() {
        I18n.set(ApplicationProvider.getApplicationContext(), I18n.Lang.ID)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface)) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(BankBg)) { ProLockedScreen("Ruang Pasangan") }
                }
            }
        }
        rule.onNode(androidx.compose.ui.test.hasText("Upgrade ke Pro")).performClick()
        assertEquals("Ruang Pasangan", Pro.upgrade)
        Pro.upgrade = null
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        val dir = File(System.getenv("PRO_SHOTS_DIR") ?: "build/pro-shots").apply { mkdirs() }
        File(dir, "pro-locked-hp.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
