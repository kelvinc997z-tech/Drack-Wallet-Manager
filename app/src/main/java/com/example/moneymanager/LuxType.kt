package com.example.moneymanager

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/*
 * Huruf aplikasi: Plus Jakarta Sans (SIL OFL 1.1, lisensi di assets/licenses/LICENSE-PlusJakartaSans.txt).
 *
 * Kenapa ini: dirancang oleh Tokotype di Jakarta, jadi identitasnya dekat dengan DRACK, bukan huruf templat.
 * Bentuknya geometris tapi hangat, terasa rapi dan mahal di ukuran besar (saldo, judul) dan tetap jelas
 * di ukuran kecil. Fitur "tnum" (angka tabular) dinyalakan di semua gaya, supaya nominal dalam daftar
 * sejajar dan angka saldo tidak bergeser saat animasi hitung naik.
 */
val JakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun TextStyle.lux(tracking: Float? = null) = copy(
    fontFamily = JakartaFamily,
    fontFeatureSettings = "tnum",
    letterSpacing = tracking?.sp ?: letterSpacing
)

/** Skala Material 3 bawaan dengan Plus Jakarta Sans + angka tabular; judul besar sedikit dirapatkan. */
val LuxTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.lux(-1.2f),
        displayMedium = t.displayMedium.lux(-1f),
        displaySmall = t.displaySmall.lux(-0.8f),
        headlineLarge = t.headlineLarge.lux(-0.6f),
        headlineMedium = t.headlineMedium.lux(-0.5f),
        headlineSmall = t.headlineSmall.lux(-0.4f),
        titleLarge = t.titleLarge.lux(-0.3f),
        titleMedium = t.titleMedium.lux(),
        titleSmall = t.titleSmall.lux(),
        bodyLarge = t.bodyLarge.lux(0f),
        bodyMedium = t.bodyMedium.lux(0f),
        bodySmall = t.bodySmall.lux(),
        labelLarge = t.labelLarge.lux(0.1f),
        labelMedium = t.labelMedium.lux(),
        labelSmall = t.labelSmall.lux(),
    )
}
