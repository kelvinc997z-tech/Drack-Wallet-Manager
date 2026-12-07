package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal kartu/chip Liquid Glass di tema bawaan. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class GlassAllShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun cards() {
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/glass-all.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun lgfull() {
        ThemeState.customId = "lgfull"; ThemeState.isDark = false
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        TiltParallaxCard(Modifier.fillMaxWidth().height(170.dp), background = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent), gyro = false) {
                            Column(Modifier.padding(20.dp)) { Text("Total Asset Value", color = Dim, fontSize = 13.sp); Text("Rp 53.103.000", color = Ink, fontSize = 30.sp); Text("+ Rp 1.240.000 bulan ini", color = Dim, fontSize = 13.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/glass-lgfull.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun thumbelina() {
        ThemeState.customId = "thumbelina"; ThemeState.isDark = false
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        TiltParallaxCard(Modifier.fillMaxWidth().height(170.dp), background = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent), gyro = false) {
                            Column(Modifier.padding(20.dp)) { Text("Total Asset Value", color = Dim, fontSize = 13.sp); Text("Rp 53.103.000", color = Ink, fontSize = 30.sp); Text("+ Rp 1.240.000 bulan ini", color = Dim, fontSize = 13.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/glass-thumbelina.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun `alam-kaca-siang`() {
        NatureWeather.debugHour = 12.5f; NatureWeather.code = 0; NatureWeather.cloud = 20; NatureWeather.tick()
        ThemeState.customId = NATURE_DAY_ID; ThemeState.isDark = false
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        TiltParallaxCard(Modifier.fillMaxWidth().height(170.dp), background = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent), gyro = false) {
                            Column(Modifier.padding(20.dp)) { Text("Total Asset Value", color = Dim, fontSize = 13.sp); Text("Rp 53.103.000", color = Ink, fontSize = 30.sp); Text("+ Rp 1.240.000 bulan ini", color = Dim, fontSize = 13.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                    CardDealMenu(visible = true, currentTab = 0, onDismiss = {}, onSelect = {}, modifier = Modifier.fillMaxSize())
                    if (false) Column {
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/alam-kaca-siang.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun `alam-kaca-senja`() {
        NatureWeather.debugHour = 17.9f; NatureWeather.code = 0; NatureWeather.cloud = 20; NatureWeather.tick()
        ThemeState.customId = NATURE_DAY_ID; ThemeState.isDark = false
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        TiltParallaxCard(Modifier.fillMaxWidth().height(170.dp), background = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent), gyro = false) {
                            Column(Modifier.padding(20.dp)) { Text("Total Asset Value", color = Dim, fontSize = 13.sp); Text("Rp 53.103.000", color = Ink, fontSize = 30.sp); Text("+ Rp 1.240.000 bulan ini", color = Dim, fontSize = 13.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                    CardDealMenu(visible = true, currentTab = 0, onDismiss = {}, onSelect = {}, modifier = Modifier.fillMaxSize())
                    if (false) Column {
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/alam-kaca-senja.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun `alam-kaca-malam`() {
        NatureWeather.debugHour = 22.0f; NatureWeather.code = 0; NatureWeather.cloud = 20; NatureWeather.tick()
        ThemeState.customId = NATURE_DAY_ID; ThemeState.isDark = true
        AccountGate.required = false
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Account statement", fontSize = 26.sp, color = Ink)
                        TiltParallaxCard(Modifier.fillMaxWidth().height(170.dp), background = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent), gyro = false) {
                            Column(Modifier.padding(20.dp)) { Text("Total Asset Value", color = Dim, fontSize = 13.sp); Text("Rp 53.103.000", color = Ink, fontSize = 30.sp); Text("+ Rp 1.240.000 bulan ini", color = Dim, fontSize = 13.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppChip("Semua (88)", true) {}; AppChip("Tunai (9)", false) {}; AppChip("SeaBank (65)", false) {}
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(Modifier.weight(1f)) { Text("Total in", color = Dim, fontSize = 13.sp); Text("+ Rp 19.306.800", color = Ink, fontSize = 16.sp) }
                            GlassCard(Modifier.weight(1f)) { Text("Total out", color = Dim, fontSize = 13.sp); Text("- Rp 14.896.953", color = Ink, fontSize = 16.sp) }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            for (i in 1..4) Text("Makan · SeaBank · 7 Dec 2026    - Rp ${i}0.000", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        OkxSegmentedTabs(0, {}, listOf("Accounts (6)", "Pockets (0)", "Investments (2)"))
                    }
                    CardDealMenu(visible = true, currentTab = 0, onDismiss = {}, onSelect = {}, modifier = Modifier.fillMaxSize())
                    if (false) Column {
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/alam-kaca-malam.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
}
