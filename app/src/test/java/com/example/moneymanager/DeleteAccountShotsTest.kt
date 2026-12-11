package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal dialog Hapus akun (isi dialog, tanpa ViewModel). Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DeleteAccountShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun lightEmpty() = shot("hapus-akun-terang", false, "", null)
    @Test fun darkEmpty() = shot("hapus-akun-gelap", true, "", null)
    @Test fun lightReady() = shot("hapus-akun-siap-terang", false, DELETE_ACCOUNT_CONFIRM, null)
    @Test fun darkError() = shot("hapus-akun-galat-gelap", true, DELETE_ACCOUNT_CONFIRM, "Tidak bisa terhubung. Periksa internet lalu coba lagi.")

    @Test fun confirmWordIsTypedExactly() {
        var typed = ""
        rule.setContent { DeleteAccountContent("a@b.c", typed, { typed = it }, null, false) }
        rule.onNodeWithTag("input_delete_confirm").performTextInput("hapus")
        org.junit.Assert.assertNotEquals(DELETE_ACCOUNT_CONFIRM, typed.trim())
        org.junit.Assert.assertEquals("HAPUS", DELETE_ACCOUNT_CONFIRM)
    }

    private fun shot(file: String, dark: Boolean, text: String, error: String?) {
        ThemeState.init(app); ThemeState.setMode(app, if (dark) "dark" else "light")
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        GlassBackground {
                            Column(Modifier.padding(20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(DialogSurface).padding(24.dp)) {
                                DialogTitle(tr("Hapus akun?"), color = appExpenseColor())
                                androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                                DeleteAccountContent("nama@email.com", text, {}, error, false)
                                androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = {}) { Text(tr("Batal"), color = Dim) }
                                    Button(enabled = text == DELETE_ACCOUNT_CONFIRM, onClick = {},
                                        colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color(0xFF2A0A0A)), shape = AppButtonShape) { Text(tr("Hapus akun")) }
                                }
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
