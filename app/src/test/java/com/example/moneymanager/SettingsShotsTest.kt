package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** Pengaturan "Tampilan & preferensi": pilihan tersimpan + tangkapan layar terang/gelap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h1400dp-xxhdpi")
class SettingsShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun render() {
        I18n.set(app, I18n.Lang.ID)
        ThemeState.init(app)
        rule.setContent {
            val dark = ThemeState.isDark
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface) else lightColorScheme()) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else Color(0xFFF1F5F9)).verticalScroll(rememberScrollState()).padding(16.dp)) {
                        PreferencesSection(onPickLanguage = {})
                    }
                }
            }
        }
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        val dir = File(System.getProperty("accounts.shots.dir") ?: "build/settings-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun choicesPersistAndShots() {
        try {
            render()
            rule.onNodeWithTag("theme_dark").performClick()
            assertEquals("dark", ThemeState.mode)
            save("pengaturan-gelap")
            rule.onNodeWithTag("theme_twotone").performClick()
            assertEquals("twotone", ThemeState.mode)
            assertEquals(true, ThemePreference(app).twoTone)
            // Tema kustom: tema karakter tersimpan dan mode mengikuti tema; mode bawaan melepasnya lagi
            rule.onNodeWithTag("theme_kucing").performScrollTo().performClick()
            assertEquals("custom", ThemeState.mode)
            assertEquals("kucing", ThemePreference(app).custom)
            assertEquals(false, ThemeState.isDark)
            save("pengaturan-tema-kucing")
            rule.onNodeWithTag("theme_emas").performScrollTo().performClick()
            assertEquals(true, ThemeState.isDark)
            save("pengaturan-tema-emas")
            rule.onNodeWithTag("theme_rainbow").performScrollTo().performClick()
            assertEquals("rainbow", ThemeState.theme?.fx)
            save("pengaturan-tema-rainbow")
            rule.onNodeWithTag("theme_kaca").performScrollTo().performClick()
            assertEquals("glass", ThemeState.theme?.fx)
            assertEquals(false, ThemeState.isDark)
            save("pengaturan-tema-kaca")
            rule.onNodeWithTag("theme_liquid").performScrollTo().performClick()
            assertEquals("liquid", ThemeState.theme?.fx)
            assertEquals(true, ThemeState.isDark)
            save("pengaturan-tema-liquid")
            rule.onNodeWithTag("theme_twotone").performScrollTo().performClick()
            assertEquals("twotone", ThemeState.mode)
            assertEquals("", ThemePreference(app).custom)
            rule.onNodeWithTag("anim_fast").performScrollTo().performClick()
            assertEquals("fast", AppPrefs.animation); assertEquals(0.5f, AppPrefs.animScale)
            rule.onNodeWithTag("voice_en").performScrollTo().performClick()
            assertEquals("en", AppPrefs.voiceLang)
            rule.onNodeWithTag("ticker_motion_still").performScrollTo().performClick()
            assertEquals(false, AppPrefs.tickerMove)
            rule.onNodeWithTag("nav_style_default").performScrollTo().performClick()
            assertEquals(false, AppPrefs.navGlass)
            rule.onNodeWithTag("pref_ticker_switch").performScrollTo().performClick()
            assertEquals(true, AppPrefs.tickerOn)
            rule.onNodeWithTag("theme_light").performClick()
            save("pengaturan-terang")
        } finally {
            ThemeState.setMode(app, "dark"); AppPrefs.chooseAnimation("full"); AppPrefs.chooseVoiceLang("id")
            AppPrefs.chooseTickerMove(true); AppPrefs.chooseNavGlass(true); AppPrefs.chooseTickerOn(false); ThemeState.isDark = true
        }
    }
}
