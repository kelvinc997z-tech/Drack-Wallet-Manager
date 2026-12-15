package com.example.moneymanager

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.centerLeft
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Tombol geser untuk simpan: geser penuh mengonfirmasi, geser sebagian tidak, nonaktif tidak, pembaca layar cukup klik. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class SlideToConfirmTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private var n = 0
    private fun show(enabled: Boolean) {
        n = 0
        rule.setContent { MaterialTheme { Box(Modifier.padding(16.dp)) { SlideToConfirm("Geser", enabled, { n++ }, Modifier.testTag("s")) } } }
    }

    @Test fun fullSwipeConfirms() { show(true); rule.onNodeWithTag("s").performTouchInput { swipeRight() }; rule.waitForIdle(); assertEquals(1, n) }
    @Test fun partialSwipeDoesNot() {
        show(true)
        rule.onNodeWithTag("s").performTouchInput { down(centerLeft + androidx.compose.ui.geometry.Offset(30f, 0f)); moveBy(androidx.compose.ui.geometry.Offset(120f, 0f)); up() }
        rule.waitForIdle(); assertEquals(0, n)
    }
    @Test fun disabledDoesNot() { show(false); rule.onNodeWithTag("s").performTouchInput { swipeRight() }; rule.waitForIdle(); assertEquals(0, n) }
    @Test fun accessibilityClickConfirms() { show(true); rule.onNodeWithTag("s").performSemanticsAction(SemanticsActions.OnClick); assertEquals(1, n) }
}
