package com.example.moneymanager

import android.content.ComponentName
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pengaturan "Tawaran catat dari notifikasi": perilaku saklar/status/daftar aplikasi + tangkapan layar ke app/build/notif-shots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h1600dp-xxhdpi")
class NotifCaptureShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun install(pkg: String) {
        val info = PackageInfo().apply {
            packageName = pkg
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        }
        shadowOf(app.packageManager).installPackage(info)
    }

    private fun setListenerAccess(granted: Boolean) {
        val value = if (granted) ComponentName(app, NotifCaptureService::class.java).flattenToString() else ""
        Settings.Secure.putString(app.contentResolver, "enabled_notification_listeners", value)
    }

    private fun render(mode: String) {
        I18n.set(app, I18n.Lang.ID)
        ThemeState.init(app)
        ThemeState.setMode(app, mode)
        NotifPrefs.init(app)
        rule.setContent {
            val dark = ThemeState.isDark
            CompositionLocalProvider(LocalIsDark provides dark) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = BankBlue, background = BankBg, surface = BankSurface) else lightColorScheme()) {
                    Box(Modifier.fillMaxSize().background(if (dark) BankBg else Color(0xFFF1F5F9)).verticalScroll(rememberScrollState()).padding(16.dp)) {
                        NotifCaptureSection()
                    }
                }
            }
        }
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        captureWindow(rule.activity.window, bmp)
        val dir = File(System.getProperty("notif.shots.dir") ?: "build/notif-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun offByDefaultAndEnableTurnsOnWithWarningWhenAccessMissing() {
        setListenerAccess(false)
        NotifPrefs.init(app)
        NotifPrefs.updateEnabled(false)
        install("com.bca")
        render("light")
        rule.onNodeWithTag("notif_status").assertTextEquals("Akses notifikasi: belum diberikan")
        assertFalse(NotifPrefs.enabled)
        save("notif-belum-diberikan-terang")
        rule.onNodeWithTag("notif_enable_switch").performClick()
        assertTrue(NotifPrefs.enabled)
        NotifPrefs.updateEnabled(false)
    }

    @Test fun grantedStatusAndPerAppToggles() {
        setListenerAccess(true)
        NotifPrefs.init(app)
        NotifPrefs.updateEnabled(true)
        install("com.bca")
        install("id.dana")
        install("com.gojek.app")
        NotifPrefs.setMonitored("com.bca", true)
        render("dark")
        rule.onNodeWithTag("notif_status").assertTextEquals("Akses notifikasi: diberikan")
        assertTrue(NotifPrefs.isMonitored("com.bca"))
        rule.onNodeWithTag("notif_app_com.bca").performClick()
        assertFalse(NotifPrefs.isMonitored("com.bca"))
        assertTrue(NotifPrefs.isMonitored("id.dana"))
        save("notif-diberikan-gelap")
        rule.onNodeWithTag("notif_app_com.bca").performClick()
        assertTrue(NotifPrefs.isMonitored("com.bca"))
        NotifPrefs.updateEnabled(false)
    }

    @Test fun extraAppsCanBeRemoved() {
        setListenerAccess(true)
        NotifPrefs.init(app)
        NotifPrefs.setMonitored("com.example.extra", true)
        assertEquals(true, "com.example.extra" in NotifPrefs.extras)
        render("light")
        rule.onNodeWithTag("notif_extra_com.example.extra").assertExists()
        rule.onNodeWithText("Hapus").performClick()
        assertFalse("com.example.extra" in NotifPrefs.extras)
    }

    @Test fun claimOfferSuppressesRepeatsWithinWindow() {
        NotifPrefs.init(app)
        val t = 1_800_000_000_000L
        assertTrue(NotifPrefs.claimOffer("com.bca", 123_456, t))
        assertFalse(NotifPrefs.claimOffer("com.bca", 123_456, t + 5 * 60_000))
        assertTrue(NotifPrefs.claimOffer("com.bca", 123_456, t + 11 * 60_000))
    }
}
