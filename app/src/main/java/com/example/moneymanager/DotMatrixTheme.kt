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

/** Pola titik halus di latar: jarak 14dp, titik 1dp, putih 8%. */
internal fun DrawScope.drawDotGrid() {
    val step = 14 * density
    val r = 1f * density
    val c = Color.White.copy(alpha = 0.08f)
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) { drawCircle(c, r, Offset(x, y)); x += step }
        y += step
    }
}
