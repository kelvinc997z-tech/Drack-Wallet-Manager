package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand Primary Emerald
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldDark = Color(0xFF047857)
val EmeraldLight = Color(0xFF34D399)

// Seruma Rose / Love Brand
val SerumaRose = Color(0xFFE11D48)
val SerumaRoseLight = Color(0xFFFB7185)
val SerumaRoseDark = Color(0xFFBE123C)

// Functional Colors
val ColorIncome = Color(0xFF10B981)
val ColorExpense = Color(0xFFEF4444)
val ColorWarning = Color(0xFFF59E0B)
val ColorInfo = Color(0xFF3B82F6)

// Gradients
val LuxuryCardGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0F172A),
        Color(0xFF1E293B),
        Color(0xFF064E3B)
    )
)

// Drack Wallet Luxury FinTech Gradients
val DrackObsidianGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0F172A),
        Color(0xFF0B101B),
        Color(0xFF020617)
    )
)

val DrackNeonEmeraldGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF10B981),
        Color(0xFF059669),
        Color(0xFF047857)
    )
)

val DrackTitaniumGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF334155),
        Color(0xFF1E293B),
        Color(0xFF0F172A)
    )
)

val DrackCyberGoldGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFFF59E0B),
        Color(0xFFD97706),
        Color(0xFFB45309)
    )
)

val CoupleCardGradient = DrackObsidianGradient
val EmeraldCardGradient = DrackNeonEmeraldGradient

object CategoryColors {
    val presetPalette = listOf(
        Color(0xFFF97316), // Orange
        Color(0xFF3B82F6), // Blue
        Color(0xFFEC4899), // Pink
        Color(0xFFEF4444), // Red
        Color(0xFF8B5CF6), // Purple
        Color(0xFF14B8A6), // Teal
        Color(0xFF6366F1), // Indigo
        Color(0xFF10B981), // Emerald
        Color(0xFF06B6D4), // Cyan
        Color(0xFFF59E0B), // Amber
        Color(0xFFF43F5E), // Rose
        Color(0xFF84CC16)  // Lime
    )

    val map = mapOf(
        "Makanan & Minuman" to Color(0xFFF97316),
        "Transportasi" to Color(0xFF3B82F6),
        "Belanja" to Color(0xFFEC4899),
        "Belanja Kebutuhan" to Color(0xFFEC4899),
        "Tagihan & Utilitas" to Color(0xFFEF4444),
        "Hiburan & Rekreasi" to Color(0xFF8B5CF6),
        "Kesehatan" to Color(0xFF14B8A6),
        "Pendidikan" to Color(0xFF6366F1),
        "Keluarga & Anak" to Color(0xFFF59E0B),
        "Gaji & Upah" to Color(0xFF10B981),
        "Bonus & THR" to Color(0xFF059669),
        "Bisnis & Penjualan" to Color(0xFF06B6D4),
        "Investasi & Dividen" to Color(0xFF6366F1),
        "Investasi" to Color(0xFF06B6D4),
        "Hadiah & Hibah" to Color(0xFFEC4899),
        "Lainnya" to Color(0xFF64748B)
    )

    fun getCategoryColor(category: String, colorHex: String? = null): Color {
        if (!colorHex.isNullOrBlank()) {
            try {
                return Color(android.graphics.Color.parseColor(colorHex))
            } catch (_: Exception) {}
        }
        val predefined = map[category]
        if (predefined != null) return predefined

        // Deterministic vibrant color for any custom category
        val hash = kotlin.math.abs(category.hashCode())
        return presetPalette[hash % presetPalette.size]
    }

    fun getCategoryContainerColor(category: String, colorHex: String? = null): Color {
        return getCategoryColor(category, colorHex).copy(alpha = 0.16f)
    }
}

fun getCategoryColor(category: String, colorHex: String? = null): Color =
    CategoryColors.getCategoryColor(category, colorHex)

fun getCategoryContainerColor(category: String, colorHex: String? = null): Color =
    CategoryColors.getCategoryContainerColor(category, colorHex)
