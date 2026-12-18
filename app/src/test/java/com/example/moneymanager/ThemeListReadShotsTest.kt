package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Halaman Tema kustom di atas wallpaper tiap tema: keterangan bawah dan nama tema harus terbaca. Untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h1300dp-xxhdpi")
class ThemeListReadShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @After fun reset() { ThemeState.customId = "" }

    private fun shot(id: String, dark: Boolean, file: String) {
        AccountGate.required = false
        ThemeState.customId = id; ThemeState.isDark = dark
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                GlassBackground { SettingsPage(SettingsRoute.KUSTOM, open = {}, back = {}) }
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 3900, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
    }

    @Test fun thumbelina() = shot("thumbelina", false, "tema-baca-thumbelina")
    @Test fun alam() = shot(NATURE_DAY_ID, false, "tema-baca-alam")
    @Test fun titik() = shot("titikterang", false, "tema-baca-titik")
    @Test fun lgfull() = shot("lgfull", false, "tema-baca-lgfull")
}
