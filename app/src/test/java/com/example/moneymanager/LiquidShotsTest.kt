package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tema Liquid Glass & Thumbelina di Beranda: latar bunga, kartu saldo dan kartu kaca (tangkapan layar untuk dicek mata). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class LiquidShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun liquidHome() = shot("liquid", "liquid", true, "beranda-liquid")

    @Test fun thumbelinaHome() = shot("thumbelina", "flowers", false, "beranda-thumbelina")

    private fun shot(id: String, fx: String, dark: Boolean, file: String) {
        ThemeState.init(app)
        ThemeState.setCustom(app, THEMES.first { it.id == id })
        try {
            assertEquals(fx, ThemeState.theme?.fx)
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        GlassBackground {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TiltParallaxCard(Modifier.fillMaxWidth().height(220.dp), background = if (dark) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color(0xFF0C0D10).copy(alpha = 0.55f))) else Brush.linearGradient(listOf(ThemeState.theme!!.hero.copy(alpha = 0.72f), ThemeState.theme!!.hero.copy(alpha = 0.88f))), glowColor = Color(0xFF8B6CF6)) {
                                    Column(Modifier.padding(18.dp)) {
                                        Text("Total Nilai Aset", color = (if (dark) Color.White else Ink).copy(alpha = 0.85f), fontSize = 12.sp)
                                        Text("Rp 53.103.000", color = if (dark) Color.White else Ink, fontSize = 28.sp)
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            val ink = if (dark) Color.White else Ink
                                            TxActionTile(TxKind.EXPENSE, "Pengeluaran", highlighted = true, onClick = {}, tileSize = 46.dp, labelColor = ink)
                                            TxActionTile(TxKind.INCOME, "Pemasukan", highlighted = false, onClick = {}, tileSize = 46.dp, labelColor = ink)
                                        }
                                    }
                                }
                                repeat(4) { i ->
                                    GlassCard(Modifier.fillMaxWidth()) {
                                        Text(listOf("Pemasukan", "Pengeluaran", "Kantong", "Piutang")[i], color = Ink, fontSize = 13.sp)
                                        Text("Rp 8.500.000", color = Ink, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            val dir = File("build/settings-shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            ThemeState.setMode(app, "dark")
        }
    }
}
