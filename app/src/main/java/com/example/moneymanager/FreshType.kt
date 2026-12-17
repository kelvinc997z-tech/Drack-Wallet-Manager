package com.example.moneymanager

import androidx.compose.material3.Typography
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.example.R

/*
 * Huruf aplikasi: Outfit (SIL OFL 1.1, lisensi di assets/licenses/), satu keluarga untuk semuanya.
 *
 * Outfit adalah sans geometris yang bulat dan ringan. Gayanya:
 * - Angka besar (saldo) memakai berat tipis (Light), terasa tenang dan mahal.
 * - Judul memakai berat biasa dengan satu kata tebal sebagai penekanan, mis. "Total Nilai **Aset**" (lihat [emphasis]).
 * - Teks dan label berat biasa/sedang, jelas di ukuran kecil.
 *
 * Fitur "tnum" (angka tabular) dinyalakan di semua gaya, supaya nominal dalam daftar sejajar
 * dan angka saldo tidak bergeser saat animasi hitung naik.
 */
val OutfitFamily = FontFamily(
    Font(R.font.outfit_extralight, FontWeight.ExtraLight),
    Font(R.font.outfit_light, FontWeight.Light),
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

val DisplayFamily = OutfitFamily
val TextFamily = OutfitFamily

/** Huruf judul: Doto untuk tema Dot Matrix, selain itu Outfit. */
fun displayFont(): FontFamily = dotFont() ?: DisplayFamily

/**
 * Judul bergaya "kata terakhir tebal": semua kata berat biasa, kata terakhir tebal.
 * Satu kata saja → seluruhnya semi-tebal. Dipakai tema bawaan untuk judul layar, judul bagian dan kartu saldo.
 */
fun emphasis(text: String): AnnotatedString = buildAnnotatedString {
    val cut = text.trimEnd().lastIndexOf(' ')
    if (cut <= 0) {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text) }
    } else {
        withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(text.substring(0, cut + 1)) }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(cut + 1)) }
    }
}

private fun TextStyle.fresh(family: FontFamily, tracking: Float? = null, weight: FontWeight? = null) = copy(
    fontFamily = family,
    fontWeight = weight ?: fontWeight,
    fontFeatureSettings = "tnum",
    letterSpacing = tracking?.sp ?: letterSpacing
)

/** Skala Material 3 bawaan: Outfit di semua gaya, angka besar tipis, angka tabular di semua gaya. */
val FreshTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.fresh(DisplayFamily, -1.2f, FontWeight.Light),
        displayMedium = t.displayMedium.fresh(DisplayFamily, -1f, FontWeight.Light),
        displaySmall = t.displaySmall.fresh(DisplayFamily, -0.8f, FontWeight.Light),
        headlineLarge = t.headlineLarge.fresh(DisplayFamily, -0.6f, FontWeight.Normal),
        headlineMedium = t.headlineMedium.fresh(DisplayFamily, -0.4f, FontWeight.Normal),
        headlineSmall = t.headlineSmall.fresh(DisplayFamily, -0.3f, FontWeight.Normal),
        titleLarge = t.titleLarge.fresh(DisplayFamily, -0.2f, FontWeight.Medium),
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
