package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal switch Pribadi | Pasangan di Beranda dan Ruang Pasangan. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SpaceSwitchShotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun homeLight() = shot("switch-beranda-terang", id = null) { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = false) }
    @Test fun homeDark() = shot("switch-beranda-gelap", id = null, dark = true) { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = true) }
    @Test fun homeThumb() = shot("switch-beranda-thumbelina") { s, vm -> HomeScreen(s = s, vm = vm, isDarkMode = false) }
    @Test fun assetsLight() = shot("defi-aset-terang", id = null) { s, vm -> AssetsScreen(s = s, vm = vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {}) }
    @Test fun assetsDark() = shot("defi-aset-gelap", id = null, dark = true) { s, vm -> AssetsScreen(s = s, vm = vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {}) }
    @Test fun assetsThumb() = shot("defi-aset-thumbelina") { s, vm -> AssetsScreen(s = s, vm = vm, onMove = { _, _ -> }, onNew = {}, onOpenAccountDetail = { _, _ -> }, onOpenManageAccounts = {}) }
    @Test fun defiStates() = shot("defi-kartu-status", id = null) { _, _ ->
        val ctx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.remember {
            ctx.getSharedPreferences("drack_defi_vault", android.content.Context.MODE_PRIVATE).edit()
                .putString("u_ada_ct", "x").putString("u_ada_address", "0x7a3F91c2B5d04E8a6c19D2f0aB3e5C7d8E9f4b21").commit()
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            com.example.moneymanager.defi.DefiAssetCard(uid = null, onOpen = {})
            com.example.moneymanager.defi.DefiAssetCard(uid = "baru", onOpen = {})
            com.example.moneymanager.defi.DefiAssetCard(uid = "ada", onOpen = {})
        }
    }
    @Test fun defiHomeLight() = shot("defi-home-terang", id = null) { _, _ -> defiHome() }
    @Test fun defiHomeThumb() = shot("defi-home-thumbelina") { _, _ -> defiHome() }
    @androidx.compose.runtime.Composable private fun defiHome() {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val c = androidx.compose.runtime.remember {
            ctx.getSharedPreferences("drack_defi_vault", android.content.Context.MODE_PRIVATE).edit()
                .putString("u_ada_ct", "x").putString("u_ada_address", "0x7a3F91c2B5d04E8a6c19D2f0aB3e5C7d8E9f4b21").commit()
            com.example.moneymanager.defi.DefiController(ctx, scope, "ada").also { it.balances["eth"] = java.math.BigInteger("1250000000000000000") }
        }
        Column(Modifier.padding(16.dp)) {
            com.example.moneymanager.defi.DefiHome(c, false, {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
    @Test fun couple() = shot("switch-pasangan", id = null) { _, _ -> CoupleSpaceRootScreen(onBack = {}) }
    @Test fun chatThumb() = shot("chat-thumbelina") { _, _ ->
        val t = System.currentTimeMillis()
        val tx = com.example.data.model.SharedTransaction(id = "1", title = "Makan malam", amount = 185000.0, wallet = "Kas Bersama", category = "Makan", dateMillis = t)
        val msgs = listOf(
            com.example.data.model.ChatMessage("a", "p", "Dinda", "Sayang, tadi makan di mana?", t - 600_000),
            com.example.data.model.ChatMessage("b", "me", "Aku", "Di warung Padang, udah aku catat", t - 500_000, delivery = "read"),
            com.example.data.model.ChatMessage("c", "me", "Aku", com.example.data.model.SharedTransaction::class.java.let { org.json.JSONObject().put("t", tx.title).put("a", 185000).put("y", "EXPENSE").put("w", tx.wallet).put("c", tx.category).put("d", t).toString() }, t - 400_000, kind = "tx", delivery = "sent"),
            com.example.data.model.ChatMessage("d", "me", "Aku", "Nanti transfer ya", t - 300_000, delivery = "pending"),
        )
        com.example.ui.screens.CoupleChatView(messages = msgs, myUid = "me", paired = true, onSend = {}, onDelete = {}, keyCode = "ABCD", transactions = listOf(tx))
    }
    @Test fun kleponChat() = shot("klepon-chat-android", id = null) { _, vm -> Box(Modifier.padding(16.dp).statusBarsPadding()) { KleponChatCard(vm, "Juni 2026") } }
    @Test fun analisis() = shot("analisis-klepon", id = null) { st, vm -> ExpenseAnalyticsScreen(s = st, vm = vm) }
    @Test fun coupleThumb() = shot("switch-pasangan-thumbelina") { _, _ -> CoupleSpaceRootScreen(onBack = {}) }

    private fun shot(file: String, glass: Boolean = true, id: String? = "thumbelina", dark: Boolean = false, body: @androidx.compose.runtime.Composable (UiState, MainViewModel) -> Unit) {
        ThemeState.init(app)
        if (id != null) ThemeState.setCustom(app, THEMES.first { it.id == id }) else ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            val vm = MainViewModel(app)
            rule.setContent {
                val s by vm.state.collectAsState()
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = lightColorScheme()) {
                        if (glass) GlassBackground { body(s, vm) } else body(s, vm)
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            var copied = -1
            android.view.PixelCopy.request(rule.activity.window, bmp, { copied = it }, android.os.Handler(android.os.Looper.getMainLooper()))
            var n = 0
            while (copied == -1 && n++ < 400) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(10) }
            println("PIXELCOPY result=$copied")
            val dir = File(System.getProperty("thumb.shots.dir") ?: "build/shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
