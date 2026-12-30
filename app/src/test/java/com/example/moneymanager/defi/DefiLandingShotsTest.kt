package com.example.moneymanager.defi

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.moneymanager.GlassBackground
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

    private fun shot(name: String, dark: Boolean = true, content: @androidx.compose.runtime.Composable (DefiController) -> Unit) {
        val app = rule.activity.applicationContext as android.app.Application
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        DefiStore(rule.activity, "demo").networkId = TRX_ID
        val c = DefiController(rule.activity, CoroutineScope(Dispatchers.Unconfined), "demo")
        c.trxAddress = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
        c.address = "0x7a3F91c2B5d04E8a6c19D2f0aB3e5C7d8E9f4b21"
        c.usdtTrc20 = BigInteger.valueOf(152_340_000)
        c.balances[TRX_ID] = BigInteger.valueOf(481_250_000)
        c.balances["eth"] = BigInteger("120000000000000000")
        c.prices = mapOf("tron" to 3_300.0, "ethereum" to 52_000_000.0)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GlassBackground { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) { content(c) } }
                }
            }
        }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/shots").mkdirs()
        File("build/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        if (name in setOf("ld-defi-home", "ld-defi-light")) {
            // Sertakan kartu DeFi bersama tangkapan layar rekening di CI.
            File("build/accounts-shots").mkdirs()
            File("build/shots/$name.png").copyTo(File("build/accounts-shots/$name.png"), overwrite = true)
        }
    }
    @Test fun grantedCameraLaunchesTheQrScannerOnTap() {
        val app = rule.activity.application
        org.robolectric.Shadows.shadowOf(app.packageManager)
            .setSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY, true)
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.CAMERA)
        lateinit var scan: (String) -> Unit
        rule.setContent { scan = rememberQrScanner {} }
        rule.runOnIdle {
            val activity = org.robolectric.Shadows.shadowOf(rule.activity)
            org.junit.Assert.assertNull(activity.nextStartedActivity)
            scan("Pindai")
            val intent = requireNotNull(activity.nextStartedActivity)
            org.junit.Assert.assertEquals("com.journeyapps.barcodescanner.CaptureActivity", intent.component?.className)
            org.junit.Assert.assertEquals("QR_CODE", intent.getStringExtra("SCAN_FORMATS"))
        }
    }

    @Test fun estimateOnly() {
        shot("ld-defi-estimate") { DrackSwapEstimate(false) }
        rule.onNodeWithText("Pilot StealthEX").assertDoesNotExist()
        rule.onNodeWithText("Kode pilot").assertDoesNotExist()
        rule.onNodeWithTag("kas_estimate").assertIsNotEnabled()
        rule.onNodeWithTag("kas_estimate_amount").performTextInput("12,5")
        rule.onNodeWithTag("kas_estimate").assertIsEnabled()
    }

    @Test fun buyKasDemoWithoutSandbox() {
        val address = "kaspa:" + "q".repeat(61)
        val store = DefiStore(rule.activity, "demo-kas")
        val selected = androidx.compose.runtime.mutableStateOf(false)
        shot("ld-defi-buy") {
            if (!selected.value) KasBuyOptions(false, { selected.value = true }, { error("unexpected swap") })
            else KasQrisPanel(store, address, false, { true }, { error("unexpected checkout") }, { null })
        }
        fun click(tag: String) { rule.onNodeWithTag(tag).performScrollTo().performClick() }
        click("buy_kas")
        click("kas_demo")
        rule.onNodeWithTag("kas_review").assertIsNotEnabled()
        rule.onNodeWithTag("kas_amount").performTextInput("25000")
        click("kas_review")
        rule.onNodeWithText("12,5 KAS").assertExists()
        rule.onNodeWithText(address).assertExists()
        click("kas_confirm")
        rule.onNodeWithTag("kas_demo_pay").assertIsEnabled()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/accounts-shots").mkdirs()
        File("build/accounts-shots/ld-defi-kas-demo.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        click("kas_demo_pay")
        rule.onNodeWithTag("kas_demo_done").assertExists()
        org.junit.Assert.assertNull(store.lastQrisOrder(address))
    }

    @Test fun home() = shot("ld-defi-home") { c -> DefiHome(c, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun actionsAndPrivacy() {
        val calls = mutableListOf<String>()
        shot("ld-defi-light", dark = false) { c ->
            DefiHome(c, false, {}, { calls.add("receive") }, { calls.add("send") },
                { calls.add("scan") }, {}, {}, {}, {}, onBuy = { calls.add("buy") })
        }
        for (action in listOf("send", "receive", "buy", "scan")) {
            rule.onNodeWithTag("defi_$action").performScrollTo().assertIsEnabled().performClick()
        }
        org.junit.Assert.assertEquals(listOf("send", "receive", "buy", "scan"), calls)
        rule.onNodeWithTag("defi_hide").performScrollTo().performClick()
        rule.onNodeWithTag("defi_amount").assertTextEquals("••••••")
        rule.onNodeWithTag("defi_hide").performClick()
    }
    @Test fun busyLocksActions() {
        shot("ld-defi-busy") { c -> DefiHome(c, true, {}, {}, {}, {}, {}, {}, {}, {}) }
        for (action in listOf("send", "receive", "buy", "scan", "refresh")) {
            rule.onNodeWithTag("defi_$action").assertIsNotEnabled()
        }
    }
    @Test fun send() = shot("ld-defi-kirim") { c -> Trc20SendPage(c, false, onTrx = {}) { _, _, _ -> } }
    @Test fun review() = shot("ld-defi-tinjau") { c ->
        Trc20ReviewPage(c, Trc20Review("TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", BigInteger.valueOf(25_500_000), 40_000_000, 27_300_000, 65_000, false), false) {}
    }
}
