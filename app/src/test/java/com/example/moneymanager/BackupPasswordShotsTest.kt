package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal dialog kata sandi file cadangan. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class BackupPasswordShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun exportLight() = shot("kunci-terang", false, export = true)
    @Test fun exportDark() = shot("kunci-gelap", true, export = true)
    @Test fun openLight() = shot("buka-terang", false, export = false)
    @Test fun openDark() = shot("buka-gelap", true, export = false)

    private fun shot(file: String, dark: Boolean, export: Boolean) {
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground {
                            Column(Modifier.padding(20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(DialogSurface).padding(24.dp)) {
                                DialogTitle(if (export) tr("Kunci file cadangan") else tr("Buka file terenkripsi"))
                                if (export) ExportPasswordContent("rahasia123", {}, "rahasia12", {}, tr("Konfirmasi kata sandi tidak sama."), {})
                                else OpenPasswordContent("salahsandi", {}, tr("Kata sandi salah. Coba lagi."))
                                TextButton(onClick = {}) { Text(if (export) tr("Simpan terenkripsi") else tr("Pulihkan"), color = appIncomeColor()) }
                            }
                        }
                    }
                }
            }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            File("build/shots").mkdirs()
            File("build/shots/$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        } finally { ThemeState.setMode(app, "dark") }
    }
}
