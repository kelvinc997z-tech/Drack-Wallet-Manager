package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal tombol aksi kartu saldo di beberapa tema. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h400dp-xxhdpi")
class HeroActionShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun shot(name: String, id: String) {
        ThemeState.customId = id
        rule.setContent {
            val t = ThemeState.theme
            val ink = t?.let { if (isFullGlassTheme() || it.hero.luminance() > 0.5f) it.ink else null } ?: Color.White
            GlassBackground {
                Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding()) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(t?.hero ?: Color(0xFF3B2A8C)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.material3.Text("Rp 9.649.539", color = ink)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CleanActionTile(Modifier.weight(1f), "Expense", "a", filled = true, ink = ink, onClick = {}) { TxGlyph(TxKind.EXPENSE, it, 18.dp) }
                            CleanActionTile(Modifier.weight(1f), "Income", "b", ink = ink, onClick = {}) { TxGlyph(TxKind.INCOME, it, 18.dp) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CleanActionTile(Modifier.weight(1f), "Transfer", "c", ink = ink, onClick = {}) { TxGlyph(TxKind.TRANSFER, it, 18.dp) }
                            CleanActionTile(Modifier.weight(1f), "Analysis", "d", ink = ink, onClick = {}) { AppIcon("📊", tint = it, size = 18.dp) }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 1200, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun stroberi() = shot("hero-stroberi", "stroberi")
    @Test fun rainbow() = shot("hero-rainbow", "rainbow")
    @Test fun matcha() = shot("hero-matcha", "matcha")
    @Test fun boba() = shot("hero-boba", "boba")
    @Test fun kapas() = shot("hero-kapas", "kapas")
    @Test fun thumbelina() = shot("hero-thumbelina", "thumbelina")
    @Test fun lgfull() = shot("hero-lgfull", "lgfull")
}
