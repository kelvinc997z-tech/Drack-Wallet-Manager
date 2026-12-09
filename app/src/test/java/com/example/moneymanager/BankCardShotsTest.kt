package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal kartu rekening bergaya kartu bank. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class BankCardShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun shot(name: String, selectedIcon: String) {
        val accs = listOf("ew:gopay", "bk:mandiri", "bk:bri", "bk:seabank", "bk:bca").filter { it != selectedIcon }.plus(selectedIcon).mapIndexed { i, ic ->
            AccountEntity(id = (i + 1).toLong(), name = BrandLogos.find(ic)!!.name, initialBalance = 0, icon = ic) to (1_250_000L * (i + 1) + 37_500L)
        }
        val stats = accs.associate { it.first.id to CardStats(85_000L, listOf(10L, 14, 9, 18, 16, 22, 20, 26)) }
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides false) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding()) {
                        AccountCardStack(accs, stats, {}, {}, { _, _ -> })
                    }
                }
            }
        }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun mandiriGold() { AppPrefs.setCardTemplate(5, "gold"); shot("kartu-mandiri-gold", "bk:mandiri") }
    @Test fun briSimpedes() { AppPrefs.setCardTemplate(5, "simpedes"); shot("kartu-bri-simpedes", "bk:bri") }
    @Test fun bca() = shot("kartu-bca", "bk:bca")
    @Test fun mandiri() = shot("kartu-mandiri", "bk:mandiri")
    @Test fun seabank() = shot("kartu-seabank", "bk:seabank")
    @Test fun bri() = shot("kartu-bri", "bk:bri")
}
