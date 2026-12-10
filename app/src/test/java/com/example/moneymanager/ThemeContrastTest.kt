package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penjaga kontras semua tema: teks utama/redup di kartu, tombol CTA, dan teks di atas aksen harus >= 4,5:1. */
class ThemeContrastTest {
    private fun cr(a: Color, b: Color): Float {
        val (hi, lo) = if (a.luminance() > b.luminance()) a to b else b to a
        return (hi.luminance() + 0.05f) / (lo.luminance() + 0.05f)
    }
    private val dark = Color(0xFF14111F)

    @Test fun allThemesReadable() {
        val bad = mutableListOf<String>()
        for (t in THEMES) {
            fun chk(name: String, a: Color, b: Color, min: Float = 4.5f) { val c = cr(a, b); if (c < min) bad += "${t.id} $name %.1f".format(c) }
            chk("ink/card", t.ink, t.card)
            chk("dim/card", t.dim, t.card)
            chk("cta", t.ctaInk, t.cta)
            chk("onAccent", if (t.accent.luminance() > 0.195f) dark else Color.White, t.accent)
            if (t.fx == null) chk("dim/bg", t.dim, t.bg, 4.4f)
        }
        assertTrue("kontras kurang: $bad", bad.isEmpty())
    }
}
