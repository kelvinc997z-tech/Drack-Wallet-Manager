package com.example.moneymanager.defi

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.moneymanager.GlassBackground
import com.example.moneymanager.FreshTypography
import com.example.moneymanager.I18n
import com.example.moneymanager.MATRIX_THEME_ID
import com.example.moneymanager.THEMES
import com.example.moneymanager.LocalIsDark
import com.example.moneymanager.ThemeState
import com.example.moneymanager.captureWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.math.BigInteger

/** Tangkapan DeFi (data contoh, bukan data pengguna) untuk landing page. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DefiLandingShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun shot(name: String, content: @androidx.compose.runtime.Composable (DefiController) -> Unit) {
        val app = rule.activity.applicationContext as android.app.Application
        ThemeState.init(app); ThemeState.setMode(app, "dark")
        ThemeState.setCustom(app, THEMES.first { it.id == MATRIX_THEME_ID })
        I18n.set(app, I18n.Lang.ID)
        DefiStore(rule.activity, "demo").networkId = TRX_ID
        val c = DefiController(rule.activity, CoroutineScope(Dispatchers.Unconfined), "demo")
        c.trxAddress = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
        c.address = "0x7a3F91c2B5d04E8a6c19D2f0aB3e5C7d8E9f4b21"
        c.usdtTrc20 = BigInteger.valueOf(152_340_000)
        c.balances[TRX_ID] = BigInteger.valueOf(481_250_000)
        c.balances["eth"] = BigInteger("120000000000000000")
        c.prices = mapOf("tron" to 3_300.0, "ethereum" to 52_000_000.0)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides true) {
                MaterialTheme(colorScheme = darkColorScheme(), typography = FreshTypography) {
                    GlassBackground { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) { content(c) } }
                }
            }
        }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/slim-shots").mkdirs()
        File("build/slim-shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        ThemeState.setMode(app, "dark")
    }
    @Test fun home() = shot("ld-defi-home") { c -> DefiHome(c, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun send() = shot("ld-defi-kirim") { c -> Trc20SendPage(c, false, onTrx = {}) { _, _, _ -> } }
    @Test fun review() = shot("ld-defi-tinjau") { c ->
        Trc20ReviewPage(c, Trc20Review("TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", BigInteger.valueOf(25_500_000), 40_000_000, 27_300_000, 65_000, false), false) {}
    }
}
