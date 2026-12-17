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
 * Tema "Titik Matriks": latar hitam berpola titik, seluruh teks memakai Bitcount Single
 * (Google Fonts, SIL OFL 1.1, lisensi di assets/licenses/LICENSE-BitcountSingle.txt).
 * Tema lain tetap Plus Jakarta Sans.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun bitcount(w: FontWeight) = Font(
    R.font.bitcountsingle, w,
    variationSettings = FontVariation.Settings(FontVariation.weight(w.weight.coerceIn(100, 900)))
)

val BitcountFamily = FontFamily(
    bitcount(FontWeight.Normal), bitcount(FontWeight.Medium), bitcount(FontWeight.SemiBold),
    bitcount(FontWeight.Bold), bitcount(FontWeight.ExtraBold), bitcount(FontWeight.Black),
)

/** Font judul dan angka besar bila tema Titik Matriks aktif; null = font bawaan. */
fun dotFont(): FontFamily? = if (ThemeState.theme?.fx == "dotmatrix") BitcountFamily else null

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

/** Font teks bawaan saat tema Titik Matriks aktif; null untuk tema lain. */
fun dotTextFamily(): FontFamily? = if (ThemeState.theme?.fx == "dotmatrix") BitcountFamily else null
