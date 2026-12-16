package com.example.moneymanager

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.R

/**
 * Tema "Titik Matriks": latar hitam berpola titik, angka besar memakai font titik Doto (SIL OFL 1.1,
 * lisensi di assets/licenses/LICENSE-Doto.txt). Teks biasa tetap Nunito supaya mudah dibaca.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val DotoFamily = FontFamily(
    Font(R.font.doto, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.doto, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
    Font(R.font.doto, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
    Font(R.font.doto, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Font titik untuk angka besar dan judul layar bila tema Titik Matriks aktif; null = font bawaan. */
fun dotFont(): FontFamily? = if (ThemeState.theme?.fx == "dotmatrix") DotoFamily else null

/** Pola titik halus di latar: jarak 14dp, titik 1dp; putih 8% di latar gelap, hitam 10% di latar terang. */
internal fun DrawScope.drawDotGrid(dark: Boolean = ThemeState.theme?.dark != false) {
    val step = 14 * density
    val r = 1f * density
    val c = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.10f)
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) { drawCircle(c, r, Offset(x, y)); x += step }
        y += step
    }
}

/**
 * Font teks untuk tema Titik Matriks: salinan Nunito yang bentuk angka dan tanda baca angkanya
 * (0-9 . , + - %, termasuk varian tabular) diganti dengan angka Doto. Semua angka di aplikasi jadi
 * bergaya titik, huruf tetap Nunito lengkap dengan bobot dan kerning. Dibuat dengan fontTools dari
 * dua font SIL OFL 1.1 (Nunito, Doto) dan diberi nama keluarga baru "DrackDot".
 */
val DotTextFamily = FontFamily(
    Font(R.font.nunito_dot_regular, FontWeight.Normal), Font(R.font.nunito_dot_medium, FontWeight.Medium),
    Font(R.font.nunito_dot_semibold, FontWeight.SemiBold), Font(R.font.nunito_dot_bold, FontWeight.Bold),
    Font(R.font.nunito_dot_extrabold, FontWeight.ExtraBold),
)

/** Font teks bawaan saat tema Titik Matriks aktif (angka titik, huruf Nunito); null untuk tema lain. */
fun dotTextFamily(): FontFamily? = if (ThemeState.theme?.fx == "dotmatrix") DotTextFamily else null
