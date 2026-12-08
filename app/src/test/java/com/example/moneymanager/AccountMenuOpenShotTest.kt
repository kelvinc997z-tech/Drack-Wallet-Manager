package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Menu pilih rekening dalam keadaan terbuka (gaya kaca), tema Liquid Glass Penuh terang dan gelap. Untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class AccountMenuOpenShotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "Tunai", initialBalance = 0, type = "TUNAI") to -500L,
        AccountEntity(id = 2, name = "BCA", initialBalance = 0, type = "BANK") to 0L,
        AccountEntity(id = 3, name = "Emoney", initialBalance = 0, type = "EWALLET") to 12_000L,
        AccountEntity(id = 4, name = "Trading", initialBalance = 0, type = "BANK") to 8_100L,
    )

    @Test fun light() = shot(false, "menu-akun-terang")
    @Test fun dark() = shot(true, "menu-akun-gelap")

    private fun shot(dark: Boolean, file: String) {
        ThemeState.init(app)
        THEMES.firstOrNull { it.fx == "lgfull" && it.dark == dark }?.let { ThemeState.setCustom(app, it) }
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    AccountDropdown(label = "Rekening", accounts = accounts, selectedId = 1, accent = Sky,
                                        onSelect = {}, onAddAccount = {}, tag = "dd")
                                }
                            }
                        }
                    }
                }
            }
            rule.onNodeWithTag("dd").performClick()
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
            val v = rule.activity.window.decorView
            val img = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, img)
            // Popup ada di jendela terpisah: gambar di atas tangkapan layar pada posisinya.
            val wmg = Class.forName("android.view.WindowManagerGlobal")
            val inst = wmg.getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val views = wmg.getDeclaredField("mViews").apply { isAccessible = true }.get(inst) as List<android.view.View>
            val c = android.graphics.Canvas(img)
            views.filter { it !== v && it.width > 0 }.forEach { pv ->
                val loc = IntArray(2); pv.getLocationOnScreen(loc)
                val lp = pv.layoutParams as? android.view.WindowManager.LayoutParams
                c.save(); c.translate((lp?.x ?: loc[0]).toFloat(), (lp?.y ?: loc[1]).toFloat()); pv.draw(c); c.restore()
            }
            val dir = File("build/shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
