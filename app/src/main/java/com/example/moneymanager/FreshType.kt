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

/** Bitcount Single dibundel dalam bobot statis agar tampil konsisten di semua versi Android. */
val BitcountSingleFamily = FontFamily(
    Font(R.font.bitcount_single_regular, FontWeight.Normal),
    Font(R.font.bitcount_single_medium, FontWeight.Medium),
    Font(R.font.bitcount_single_semibold, FontWeight.SemiBold),
    Font(R.font.bitcount_single_bold, FontWeight.Bold),
    Font(R.font.bitcount_single_extrabold, FontWeight.ExtraBold),
)

fun displayFont(): FontFamily = BitcountSingleFamily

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
    letterSpacing = tracking?.sp ?: letterSpacing
)

/** Skala Material 3 bawaan: Bitcount Single pada judul, isi, dan label. */
val FreshTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.fresh(BitcountSingleFamily, -1.2f, FontWeight.Bold),
        displayMedium = t.displayMedium.fresh(BitcountSingleFamily, -1f, FontWeight.Bold),
        displaySmall = t.displaySmall.fresh(BitcountSingleFamily, -0.8f, FontWeight.Bold),
        headlineLarge = t.headlineLarge.fresh(BitcountSingleFamily, -0.8f, FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.fresh(BitcountSingleFamily, -0.6f, FontWeight.ExtraBold),
        headlineSmall = t.headlineSmall.fresh(BitcountSingleFamily, -0.4f, FontWeight.Bold),
        titleLarge = t.titleLarge.fresh(BitcountSingleFamily, -0.3f, FontWeight.Bold),
        titleMedium = t.titleMedium.fresh(BitcountSingleFamily),
        titleSmall = t.titleSmall.fresh(BitcountSingleFamily),
        bodyLarge = t.bodyLarge.fresh(BitcountSingleFamily, 0f),
        bodyMedium = t.bodyMedium.fresh(BitcountSingleFamily, 0f),
        bodySmall = t.bodySmall.fresh(BitcountSingleFamily),
        labelLarge = t.labelLarge.fresh(BitcountSingleFamily, 0.1f),
        labelMedium = t.labelMedium.fresh(BitcountSingleFamily),
        labelSmall = t.labelSmall.fresh(BitcountSingleFamily),
    )
}
