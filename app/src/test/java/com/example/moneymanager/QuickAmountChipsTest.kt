package com.example.moneymanager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.compose.material3.MaterialTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Chip nominal cepat di layar Catat menambah ke jumlah yang sudah ada. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class QuickAmountChipsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun chipsAddUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        I18n.set(app, I18n.Lang.ID); ThemeState.init(app)
        val vm = MainViewModel(app)
        val acc = listOf(AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 1_000_000L)
        rule.setContent { MaterialTheme { ManualAddTxScreen(UiState(accounts = acc), vm, onBack = {}) } }
        rule.onNodeWithTag("quick_amount_10000").assertIsDisplayed().performClick()
        rule.onNodeWithTag("quick_amount_50000").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("amount_display").assertTextContains("60.000", substring = true)
    }

    @Test fun calculatorAppliesToExpensesAndIncome() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        I18n.set(app, I18n.Lang.ID)
        ThemeState.init(app)
        val vm = MainViewModel(app)
        val accounts = listOf(AccountEntity(id = 1, name = "BCA", initialBalance = 0, type = "BANK") to 1_000_000L)
        rule.setContent { MaterialTheme { ManualAddTxScreen(UiState(accounts = accounts), vm) } }

        rule.onNodeWithTag("quick_amount_10000").performClick()
        rule.onNodeWithTag("save_transaction_button").assertIsEnabled()
        rule.onNodeWithTag("calculator_key_+").assertIsDisplayed().performClick()
        rule.onNodeWithTag("calculator_expression").assertTextContains("10000+")
        rule.onNodeWithTag("save_transaction_button").assertIsNotEnabled()
        rule.onNodeWithTag("key_5").performClick()
        repeat(2) { rule.onNodeWithTag("key_00").performClick() }
        rule.onNodeWithTag("calculator_result").performClick()
        rule.onNodeWithTag("amount_display").assertTextContains("60.000", substring = true)

        rule.onNodeWithTag("type_toggle_1").performClick()
        rule.onNodeWithTag("calculator_key_÷").performClick()
        rule.onNodeWithTag("key_0").performClick()
        rule.onNodeWithTag("calculator_result").performClick()
        rule.onNodeWithTag("calculator_error").assertIsDisplayed()
        rule.onNodeWithTag("key_backspace").performClick()
        rule.onNodeWithTag("key_4").performClick()
        rule.onNodeWithTag("calculator_result").performClick()
        rule.onNodeWithTag("amount_display").assertTextContains("15.000", substring = true)

        rule.onNodeWithTag("type_toggle_2").performClick()
        rule.onNodeWithTag("calculator_key_+").assertDoesNotExist()
    }
}
