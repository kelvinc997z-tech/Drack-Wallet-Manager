package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penjaga kontras tema bawaan: teks dan ikon di atas latar, kartu kaca, blok warna, dan pil harus >= 4,5:1, untuk setiap skema. */
class FreshPaletteContrastTest {
    private fun cr(a: Color, b: Color): Float {
        val (hi, lo) = if (a.luminance() > b.luminance()) a to b else b to a
        return (hi.luminance() + 0.05f) / (lo.luminance() + 0.05f)
    }

    private fun check(s: FreshScheme): List<String> {
        val bad = mutableListOf<String>()
        fun chk(name: String, fg: Color, bg: Color) { val c = cr(fg, bg); if (c < 4.5f) bad += "${s.name} $name %.2f".format(c) }
        with(s) {
            chk("ink/lightBg", lightInk, lightBg)
            chk("dim/lightBg", lightDim, lightBg)
            chk("dim/lightSurface", lightDim, lightSurface)
            chk("accent/lightBg", lightAccent, lightBg)
            chk("accent/lightSurface", lightAccent, lightSurface)
            chk("ink/darkBg", darkInk, darkBg)
            chk("dim/darkBg", darkDim, darkBg)
            chk("dim/darkCard", darkDim, darkCard)
            chk("accent/darkCard", darkAccent, darkCard)
            chk("dim/mist (kartu kaca terang)", lightDim, mist)
            chk("dim/sand (kartu kaca terang)", lightDim, sand)
            chk("dim/darkSurface", darkDim, darkSurface)
            chk("accent/darkBg", darkAccent, darkBg)
            chk("ink/ivory (chip, tombol gelap)", lightInk, ivory)
            chk("ink/white (chip terang)", lightInk, Color.White)
            chk("white/ink (tombol terang)", Color.White, lightInk)
            // Blok warna: tinta dan heroDim di semua warna
            for ((n, c) in listOf("hero" to hero, "tileA" to tileA, "tileB" to tileB, "tileC" to tileC)) {
                chk("heroInk/$n", heroInk, c)
                chk("heroDim/$n", heroDim, c)
            }
        }
        return bad
    }

    @Test fun allSchemesReadable() {
        val bad = listOf(FreshSchemes.EmbunSegar, FreshSchemes.PeachDaun).flatMap { check(it) }
        assertTrue("kontras kurang: $bad", bad.isEmpty())
    }
}
