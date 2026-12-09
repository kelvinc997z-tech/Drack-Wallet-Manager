package com.example.moneymanager.defi

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.moneymanager.GlassBackground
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

/** Tangkapan lokal halaman kirim/tinjau USDT TRC-20. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class Trc20ShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun shot(name: String, content: @androidx.compose.runtime.Composable (DefiController) -> Unit) {
        val c = DefiController(rule.activity, CoroutineScope(Dispatchers.Unconfined), "shot")
        c.trxAddress = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
        c.usdtTrc20 = BigInteger.valueOf(152_340_000)
        c.balances[c.chain.id] = BigInteger.valueOf(48_200_000)
        rule.setContent { GlassBackground { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) { content(c) } } }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    @Test fun send() = shot("usdt-kirim") { c -> Trc20SendPage(c, false, onTrx = {}) { _, _, _ -> } }
    @Test fun review() = shot("usdt-tinjau") { c ->
        Trc20ReviewPage(c, Trc20Review("TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", BigInteger.valueOf(25_500_000), 40_000_000, 27_300_000, 65_000, false), false) {}
    }
}
