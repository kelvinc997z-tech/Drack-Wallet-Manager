package com.example.moneymanager

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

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
