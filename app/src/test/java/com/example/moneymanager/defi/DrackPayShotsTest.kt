package com.example.moneymanager.defi

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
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

/** Tangkapan layar DRACK Pay ukuran HP dengan data contoh. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DrackPayShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val id = "0x" + "4f".repeat(32)
    private val tx = "0x" + "9c".repeat(32)
    private val seller = "0x7a3f91c2b5d04e8a6c19d2f0ab3e5c7d8e9f4b21"
    private val invoice = DrackPayInvoice(id, DrackPayAsset.USDT, "Kopi Contoh", "INV-2041", seller, BigInteger("25001300000000000000"),
        BigInteger.ZERO, DrackPayInvoice.Status.PENDING, null, 15)
    private val kas = DrackPayInvoice(id, DrackPayAsset.KAS, "Kopi Contoh", "INV-2042", "kaspa:q" + "p".repeat(60), BigInteger("31200370000"),
        BigInteger.ZERO, DrackPayInvoice.Status.PENDING, null, 1200)
    private val funds = BscFunds(BigInteger("152340000000000000000"), BigInteger("8400000000000000"))

    private fun shot(name: String, dark: Boolean = false, title: String? = "DRACK Pay · USDT", content: @Composable (DefiController) -> Unit) {
        val app = rule.activity.applicationContext as android.app.Application
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        DefiStore(rule.activity, "shot-pay").networkId = "bsc"
        val c = DefiController(rule.activity, CoroutineScope(Dispatchers.Unconfined), "shot-pay")
        c.address = "0x1B2c3D4e5F60718293a4B5c6D7e8F90123456789"
        c.usdtBep20 = funds.usdt
        c.balances["bsc"] = funds.bnb
        c.prices = mapOf("binancecoin" to 14_500_000.0)
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides dark) {
                GlassBackground {
                    Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        if (title != null) DefiHeader(title = title, onBack = {}, menu = null)
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { content(c) }
                    }
                }
            }
        }
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        File("build/drackpay-shots").mkdirs()
        File("build/drackpay-shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    @Composable private fun Home(c: DefiController, open: Int) = DefiHome(c = c, busy = false, onBack = {}, onReceive = {}, onSend = {},
        onOpen = {}, onReveal = {}, onDelete = {}, onActivateKaspa = {}, drackPayOpen = open)
    @Composable private fun Detail(p: DrackPayProgress) = DrackPayDetail(p, false, false, true, funds, true, {}, {}, {}, {}, {})

    @Test fun home() = shot("beranda-defi", title = null) { c -> Home(c, 0) }
    @Test fun homeOpen() = shot("beranda-defi-menunggu", dark = true, title = null) { c -> Home(c, 1) }
    @Test fun open() = shot("buka-tagihan", title = "DRACK Pay") { DrackPayEntry(false, listOf(id), id, {}, {}) }
    @Test fun usdt() = shot("tagihan-usdt") { Detail(DrackPayProgress(invoice)) }
    @Test fun usdtDark() = shot("tagihan-usdt-gelap", dark = true) { Detail(DrackPayProgress(invoice)) }
    @Test fun kaspa() = shot("tagihan-kas", title = "DRACK Pay · KAS") { Detail(DrackPayProgress(kas)) }
    @Test fun review() = shot("tinjau-usdt") { c ->
        BscReviewPage(c.address!!, Page.BscReview(invoice, EvmWallet.GasQuote(BigInteger.valueOf(61_200), false, BigInteger.valueOf(100_000_000), BigInteger.valueOf(100_000_000))), false) {}
    }
    @Test fun waiting() = shot("menunggu-konfirmasi") { Detail(DrackPayProgress(invoice, tx, 9)) }
    @Test fun paid() = shot("lunas") { Detail(DrackPayProgress(invoice.copy(status = DrackPayInvoice.Status.PAID, tx = tx), tx)) }
    @Test fun failed() = shot("gagal-bisa-bayar-lagi") { Detail(DrackPayProgress(invoice, null, issue = DrackPayProgress.Issue.FAILED)) }
    private val revoked = invoice.copy(recipient = "", units = BigInteger.ZERO, status = DrackPayInvoice.Status.REVOKED)
    @Test fun revoked() = shot("tautan-dicabut") { Detail(DrackPayProgress(revoked)) }
    @Test fun revokedAfterPaying() = shot("tautan-dicabut-setelah-bayar") { Detail(DrackPayProgress(revoked.copy(tx = tx, received = invoice.units), tx)) }
    @Test fun senderBound() = shot("dompet-terdaftar") { Detail(DrackPayProgress(invoice.copy(senderBound = true))) }
    @Test fun lost() = shot("kirim-ulang") { Detail(DrackPayProgress(invoice, tx, issue = DrackPayProgress.Issue.NOT_FOUND)) }
}
