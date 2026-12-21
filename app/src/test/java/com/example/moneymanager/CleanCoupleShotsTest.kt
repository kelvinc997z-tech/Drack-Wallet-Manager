package com.example.moneymanager

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleSpace
import com.example.data.model.FamilyGoal
import com.example.data.model.GroceryItem
import com.example.data.model.SerumaConstants
import com.example.data.model.SharedTransaction
import com.example.ui.screens.CoupleCollaborationScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan Ruang Pasangan gaya bersih (tema bawaan). Hanya gambar, tanpa uji perilaku. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h860dp-xxhdpi")
class CleanCoupleShotsTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val space = CoupleSpace(
        id = "c1", inviteCode = "DW-AB12CD34", partner1Uid = "u1", partner1Name = "Ardi", partner1Role = "Suami",
        partner2Uid = "u2", partner2Name = "Nadia", partner2Role = "Istri", memberUids = listOf("u1", "u2"),
        partner1Income = 12_000_000.0, partner2Income = 8_000_000.0
    )
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L
    private val txs = listOf(
        SharedTransaction("t1", "Gaji masuk kas", 6_000_000.0, "INCOME", "Gaji", wallet = "Kantong Bersama", paidByUid = "u1", paidByName = "Ardi", dateMillis = now),
        SharedTransaction("t2", "Belanja bulanan", 1_250_000.0, "EXPENSE", "Kebutuhan Rumah Tangga", wallet = "Dapur", paidByUid = "u2", paidByName = "Nadia", dateMillis = now - day, splitType = "50_50"),
        SharedTransaction("t3", "Listrik & air", 650_000.0, "EXPENSE", "Tagihan", paidByUid = "u1", paidByName = "Ardi", dateMillis = now - 2 * day, splitType = "FAIR_SHARE"),
    )
    private val goals = listOf(
        FamilyGoal("g1", "Liburan Bali", 15_000_000.0, 6_500_000.0, targetDateMillis = now + 90 * day),
        FamilyGoal("g2", "Dana darurat", 30_000_000.0, 30_000_000.0),
    )
    private val groceries = listOf(GroceryItem("i1", "Beras 5 kg", addedByName = "Nadia"), GroceryItem("i3", "Sabun cuci", addedByName = "Kelvin Tan"))

    @Test fun home() = run(false, "couple-beranda-terang") {}
    @Test fun homeDark() = run(true, "couple-beranda-gelap") {}
    @Test fun money() = run(false, "couple-uang-terang") { rule.onNodeWithTag("couple_nav_money").performClick() }
    @Test fun plan() = run(false, "couple-rencana-terang") { rule.onNodeWithTag("couple_nav_plan").performClick() }
    @Test fun health() = run(false, "couple-kesehatan-terang") {
        rule.onNodeWithTag("couple_nav_money").performClick()
        rule.onNodeWithText("Kesehatan").performClick()
    }
    @Test fun talk() = run(false, "couple-obrolan-terang") { rule.onNodeWithTag("couple_nav_talk").performClick() }

    @Test fun matrixHome() = run(true, "matrix-pasangan-beranda", matrix = true) {}
    @Test fun matrixMoney() = run(true, "matrix-pasangan-uang", matrix = true) {
        rule.onNodeWithTag("couple_nav_money").performClick()
    }
    @Test fun matrixGoals() = run(true, "matrix-pasangan-impian", matrix = true) {
        rule.onNodeWithTag("couple_nav_plan").performClick()
    }
    @Test fun matrixHealth() = run(true, "matrix-pasangan-kesehatan", matrix = true) {
        rule.onNodeWithTag("couple_nav_money").performClick()
        rule.onNodeWithText("Kesehatan").performClick()
    }

    private fun run(dark: Boolean, file: String, matrix: Boolean = false, act: () -> Unit) {
        ThemeState.init(app)
        ThemeState.setMode(app, if (dark) "dark" else "light")
        if (matrix) ThemeState.setCustom(app, THEMES.first { it.id == MATRIX_THEME_ID })
        I18n.set(app, I18n.Lang.ID)
        try {
            rule.setContent {
                CompositionLocalProvider(LocalIsDark provides dark) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), typography = FreshTypography) {
                        GlassBackground {
                            Box(Modifier.fillMaxSize()) {
                                CoupleCollaborationScreen(
                                    coupleSpace = space, myUid = "u1", sharedTransactions = txs, familyGoals = goals, groceries = groceries,
                                    financialHealth = SerumaConstants.calculateFinancialHealth(txs, goals),
                                    onAddSharedTransaction = { _, _, _, _, _, _, _ -> }, onDeleteSharedTransaction = {}, onAddReaction = { _, _ -> },
                                    onAddGoal = { _, _, _, _ -> }, onDepositGoal = { _, _ -> },
                                    onAddGrocery = { _, _, _, _ -> }, onToggleGrocery = { _, _ -> }, onDeleteGrocery = {},
                                    onInvitePartnerClick = {}
                                )
                            }
                        }
                    }
                }
            }
            act()
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            captureWindow(rule.activity.window, bmp)
            val dir = File(System.getProperty("slim.shots.dir") ?: "build/slim-shots").apply { mkdirs() }
            File(dir, "$file.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(File(dir, "$file.png").length() > 0)
        } finally { ThemeState.setMode(app, "dark") }
    }
}
