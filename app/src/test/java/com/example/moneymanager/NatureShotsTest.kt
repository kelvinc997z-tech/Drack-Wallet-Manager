package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.runtime.CompositionLocalProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan lokal tema Alam Live pada beberapa jam dan cuaca. Hanya untuk dicek mata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class NatureShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun shot(name: String, hour: Float, code: Int, cloud: Int) {
        NatureWeather.debugHour = hour; NatureWeather.code = code; NatureWeather.cloud = cloud; NatureWeather.tick()
        rule.setContent {
            CompositionLocalProvider(LocalIsDark provides NatureWeather.night) {
                Box(Modifier.fillMaxSize()) {
                    NatureBackdrop(Modifier.fillMaxSize())
                    Column(Modifier.padding(24.dp).statusBarsPadding()) {
                        Text("Alam Live", fontSize = 26.sp, color = androidx.compose.ui.graphics.Color.White)
                        Text(NatureWeather.label().ifBlank { "jam $hour" }, fontSize = 14.sp, color = androidx.compose.ui.graphics.Color.White)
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

    @Test fun clearNoon() = shot("alam-siang", 12.5f, 0, 10)
    @Test fun sunset() = shot("alam-senja", 17.9f, 2, 40)
    @Test fun night() = shot("alam-malam", 22f, 0, 5)
    @Test fun rain() = shot("alam-hujan", 14f, 63, 90)
    @Test fun snow() = shot("alam-salju", 9f, 73, 90)
}
