package com.example.moneymanager

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/*
 * Huruf aplikasi: dua keluarga, keduanya SIL OFL 1.1 (lisensi di assets/licenses/).
 *
 * - Bricolage Grotesque (judul, saldo besar): grotesk yang punya karakter, sedikit "nakal" di ukuran
 *   besar, jadi Beranda terasa muda dan tidak kaku seperti aplikasi bank lama.
 * - Geist (teks, label, angka di daftar): sans modern yang sangat bersih dan jelas di ukuran kecil.
 *
 * Fitur "tnum" (angka tabular) dinyalakan di semua gaya, supaya nominal dalam daftar sejajar
 * dan angka saldo tidak bergeser saat animasi hitung naik.
 */
val DisplayFamily = FontFamily(
    Font(R.font.bricolage_grotesque_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
    Font(R.font.bricolage_grotesque_extrabold, FontWeight.ExtraBold),
)

val TextFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

/** Huruf judul: Doto untuk tema Dot Matrix, selain itu Bricolage Grotesque. */
fun displayFont(): FontFamily = dotFont() ?: DisplayFamily

private fun TextStyle.fresh(family: FontFamily, tracking: Float? = null, weight: FontWeight? = null) = copy(
    fontFamily = family,
    fontWeight = weight ?: fontWeight,
    fontFeatureSettings = "tnum",
    letterSpacing = tracking?.sp ?: letterSpacing
)

/** Skala Material 3 bawaan: judul Bricolage Grotesque (dirapatkan), teks Geist, angka tabular di semua gaya. */
val FreshTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.fresh(DisplayFamily, -1.4f, FontWeight.Bold),
        displayMedium = t.displayMedium.fresh(DisplayFamily, -1.2f, FontWeight.Bold),
        displaySmall = t.displaySmall.fresh(DisplayFamily, -1f, FontWeight.Bold),
        headlineLarge = t.headlineLarge.fresh(DisplayFamily, -0.8f, FontWeight.Bold),
        headlineMedium = t.headlineMedium.fresh(DisplayFamily, -0.6f, FontWeight.Bold),
        headlineSmall = t.headlineSmall.fresh(DisplayFamily, -0.4f, FontWeight.Bold),
        titleLarge = t.titleLarge.fresh(DisplayFamily, -0.3f, FontWeight.SemiBold),
        titleMedium = t.titleMedium.fresh(TextFamily),
        titleSmall = t.titleSmall.fresh(TextFamily),
        bodyLarge = t.bodyLarge.fresh(TextFamily, 0f),
        bodyMedium = t.bodyMedium.fresh(TextFamily, 0f),
        bodySmall = t.bodySmall.fresh(TextFamily),
        labelLarge = t.labelLarge.fresh(TextFamily, 0.1f),
        labelMedium = t.labelMedium.fresh(TextFamily),
        labelSmall = t.labelSmall.fresh(TextFamily),
    )
}
