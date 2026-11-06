package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Mobile Banking Design System Color Tokens.
 *
 * All raw hex colors are encapsulated in this file.
 * Screens and components MUST access colors exclusively via MaterialTheme.colorScheme
 * or AppTheme.colors (CompositionLocal).
 */

// 1. Brand Palette (Blue - used sparingly: header, primary buttons, active items, primary icons)
val Primary900 = Color(0xFF083A66)
val Primary700 = Color(0xFF0B4F8A)
val Primary600 = Color(0xFF0F63AE) // Main primary
val Primary500 = Color(0xFF1A78C8)
val Primary100 = Color(0xFFDCEBF8)
val Primary50  = Color(0xFFF0F6FC)
val PrimaryDark = Color(0xFF5AA9F0) // Brighter for high contrast in dark mode

// 2. Neutral Palette (80% of UI surface)
// LIGHT
val NeutralLightBackground = Color(0xFFF5F7FA)
val NeutralLightSurface = Color(0xFFFFFFFF)
val NeutralLightSurfaceVariant = Color(0xFFEEF2F7)
val NeutralLightOutline = Color(0xFFD8DEE6)
val NeutralLightTextPrimary = Color(0xFF101828)
val NeutralLightTextSecondary = Color(0xFF475467)
val NeutralLightTextTertiary = Color(0xFF98A2B3)

// DARK
val NeutralDarkBackground = Color(0xFF0A1220)
val NeutralDarkSurface = Color(0xFF111B2E)
val NeutralDarkSurfaceVariant = Color(0xFF172338)
val NeutralDarkOutline = Color(0xFF263349)
val NeutralDarkTextPrimary = Color(0xFFE6EDF7)
val NeutralDarkTextSecondary = Color(0xFF9FB0C6)
val NeutralDarkTextTertiary = Color(0xFF6B7C93)

// 3. Semantic Palette (Money and Status only)
val IncomeLight = Color(0xFF12805C)
val IncomeDark = Color(0xFF34D399)

val ExpenseLight = Color(0xFFD92D20)
val ExpenseDark = Color(0xFFF87171)

val WarningFill = Color(0xFFF79009)
val WarningTextLight = Color(0xFFB54708)
val WarningTextDark = Color(0xFFFDBA74)

val InfoBlueLight = Color(0xFF0F63AE)
val InfoBlueDark = Color(0xFF5AA9F0)

// 4. Chart Palette (Ordered, colorblind-friendly)
val ChartBlue = Color(0xFF0F63AE)
val ChartTeal = Color(0xFF12A594)
val ChartAmber = Color(0xFFF5A623)
val ChartPurple = Color(0xFF7C5CFA)
val ChartCoral = Color(0xFFE5484D)
val ChartSlate = Color(0xFF8896A6)

val BankingChartPalette = listOf(
    ChartBlue,
    ChartTeal,
    ChartAmber,
    ChartPurple,
    ChartCoral,
    ChartSlate
)

// 5. Header Gradients
val HeaderGradientLight = Brush.verticalGradient(
    colors = listOf(Primary700, Primary600)
)

val HeaderGradientDark = Brush.verticalGradient(
    colors = listOf(Primary900, Primary700)
)

// Legacy compatibility aliases redirected to the new banking tokens
val EmeraldPrimary = Primary600
val EmeraldDark = Primary900
val EmeraldLight = PrimaryDark

val SerumaRose = ExpenseLight
val SerumaRoseLight = ExpenseDark
val SerumaRoseDark = Color(0xFF9F1239)

val GlassMint = IncomeDark
val GlassCoral = ExpenseDark
val GlassAmber = WarningFill
val GlassCyan = PrimaryDark

val ColorIncome = IncomeDark
val ColorExpense = ExpenseDark
val ColorWarning = WarningFill
val ColorInfo = PrimaryDark

val GlassBgNavy = NeutralDarkBackground
val GlassBgViolet = NeutralDarkSurface
val GlassBgTeal = NeutralDarkSurfaceVariant

val GlassBlobTeal = Primary700.copy(alpha = 0.25f)
val GlassBlobViolet = Primary900.copy(alpha = 0.25f)
val GlassBlobRose = ExpenseLight.copy(alpha = 0.15f)
val GlassBlobCyan = Primary500.copy(alpha = 0.20f)

val GlassFillDark = NeutralDarkSurface.copy(alpha = 0.85f)
val GlassFillLight = NeutralLightSurface.copy(alpha = 0.90f)
val GlassFallbackApi30 = NeutralDarkSurface

val LuxuryCardGradient = HeaderGradientDark
val DrackObsidianGradient = HeaderGradientDark
val DrackNeonEmeraldGradient = HeaderGradientLight
val DrackTitaniumGradient = HeaderGradientDark
val DrackCyberGoldGradient = HeaderGradientLight
val CoupleCardGradient = HeaderGradientDark
val EmeraldCardGradient = HeaderGradientLight

/**
 * Category Colors based strictly on Banking Chart Palette with lightness cycling.
 */
object CategoryColors {
    val presetPalette = BankingChartPalette

    val map = mapOf(
        "Makanan & Minuman" to ChartAmber,
        "Transportasi" to ChartBlue,
        "Belanja" to ChartPurple,
        "Belanja Kebutuhan" to ChartPurple,
        "Tagihan & Utilitas" to ChartCoral,
        "Hiburan & Rekreasi" to ChartTeal,
        "Kesehatan" to ChartSlate,
        "Pendidikan" to ChartBlue,
        "Keluarga & Anak" to ChartAmber,
        "Gaji & Upah" to ChartTeal,
        "Bonus & THR" to ChartBlue,
        "Bisnis & Penjualan" to ChartTeal,
        "Investasi & Dividen" to ChartPurple,
        "Investasi" to ChartPurple,
        "Hadiah & Hibah" to ChartCoral,
        "Lainnya" to ChartSlate
    )

    fun getCategoryColor(category: String, colorHex: String? = null): Color {
        val predefined = map[category]
        if (predefined != null) return predefined

        val hash = kotlin.math.abs(category.hashCode())
        val index = hash % presetPalette.size
        val cycle = (hash / presetPalette.size) % 3

        val baseColor = presetPalette[index]
        return if (cycle == 0) {
            baseColor
        } else {
            // Lightness variation for category 7+ without introducing arbitrary new colors
            val factor = 1.0f - (cycle * 0.18f)
            baseColor.copy(alpha = factor)
        }
    }

    fun getCategoryContainerColor(category: String, colorHex: String? = null): Color {
        return getCategoryColor(category, colorHex).copy(alpha = 0.12f)
    }
}

fun getCategoryColor(category: String, colorHex: String? = null): Color =
    CategoryColors.getCategoryColor(category, colorHex)

fun getCategoryContainerColor(category: String, colorHex: String? = null): Color =
    CategoryColors.getCategoryContainerColor(category, colorHex)

/**
 * Accessibility WCAG 2.1 Contrast Ratio Calculation
 */
object ColorAccessibility {

    /**
     * Converts an sRGB component to linear luminance.
     */
    private fun sRgbToLinear(c: Float): Double {
        return if (c <= 0.04045f) {
            c.toDouble() / 12.92
        } else {
            ((c.toDouble() + 0.055) / 1.055).pow(2.4)
        }
    }

    /**
     * Calculates relative luminance of a Color (0.0 to 1.0).
     */
    fun relativeLuminance(color: Color): Double {
        val r = sRgbToLinear(color.red)
        val g = sRgbToLinear(color.green)
        val b = sRgbToLinear(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * Calculates WCAG contrast ratio between two colors (1.0 to 21.0).
     */
    fun contrastRatio(color1: Color, color2: Color): Double {
        val l1 = relativeLuminance(color1)
        val l2 = relativeLuminance(color2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Validates whether a text/background pair meets WCAG AA standards.
     * Regular text: >= 4.5:1
     * Large text (>= 18pt or >= 14pt bold): >= 3.0:1
     */
    fun checkContrast(
        pairName: String,
        textColor: Color,
        backgroundColor: Color,
        isLargeText: Boolean = false
    ): ContrastResult {
        val ratio = contrastRatio(textColor, backgroundColor)
        val minRatio = if (isLargeText) 3.0 else 4.5
        val passes = ratio >= minRatio
        return ContrastResult(
            name = pairName,
            ratio = ratio,
            requiredRatio = minRatio,
            passes = passes
        )
    }
}

data class ContrastResult(
    val name: String,
    val ratio: Double,
    val requiredRatio: Double,
    val passes: Boolean
)
