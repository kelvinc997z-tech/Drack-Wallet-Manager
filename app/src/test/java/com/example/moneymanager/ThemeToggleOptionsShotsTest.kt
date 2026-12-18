package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Calon saklar terang/gelap A, B, C dibanding saklar sekarang, di tema polos dan tema kaca. Untuk dipilih Kelvin. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h400dp-xxhdpi")
class ThemeToggleOptionsShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @After fun reset() { ThemeState.customId = ""; ThemeState.modeOverride = null; AppPrefs.chooseGlassFx(true) }

    @Composable
    private fun Bar(label: String, toggle: @Composable () -> Unit) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.themeScrim(10.dp, 6.dp), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Row(Modifier.themeScrim(8.dp, 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                toggle()
                Box(Modifier.size(36.dp).glassSurface(CircleShape), contentAlignment = Alignment.Center) { AppIcon("🔔", tint = appTextPrimary(), size = 18.dp) }
            }
        }
    }

    private fun shot(themeId: String, dark: Boolean, file: String) {
        AccountGate.required = false
        if (themeId.isEmpty()) AppPrefs.chooseGlassFx(false)
        ThemeState.customId = themeId; ThemeState.isDark = dark
        ThemeState.modeOverride = if (themeId.isEmpty()) null else dark
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                GlassBackground {
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
                        Bar("Sekarang") { EclipseThemeToggle(isDark = dark) }
                        Bar("A  Tombol bulat") { ToggleOptionStatic('A', dark, toggleUsesGlass()) }
                        Bar("B  Pil dua ikon") { ToggleOptionStatic('B', dark, toggleUsesGlass()) }
                        Bar("C  Saklar") { ToggleOptionStatic('C', dark, toggleUsesGlass()) }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 1200, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun polosTerang() = shot("", false, "toggle-polos-terang")
    @Test fun polosGelap() = shot("", true, "toggle-polos-gelap")
    @Test fun kacaTerang() = shot("lgfull", false, "toggle-kaca-terang")
    @Test fun kacaGelap() = shot("lgfull", true, "toggle-kaca-gelap")
    @Test fun stroberiTerang() = shot("stroberi", false, "toggle-stroberi-terang")
    @Test fun stroberiGelap() = shot("stroberi", true, "toggle-stroberi-gelap")
}
