package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penjaga kontras tema bawaan "Embun Segar": teks dan ikon di atas latar, kartu kaca, blok pastel, dan pil harus >= 4,5:1. */
class FreshPaletteContrastTest {
    private fun cr(a: Color, b: Color): Float {
        val (hi, lo) = if (a.luminance() > b.luminance()) a to b else b to a
        return (hi.luminance() + 0.05f) / (lo.luminance() + 0.05f)
    }

    @Test fun embunSegarReadable() {
        val bad = mutableListOf<String>()
        fun chk(name: String, fg: Color, bg: Color) { val c = cr(fg, bg); if (c < 4.5f) bad += "$name %.2f".format(c) }
        with(Fresh) {
            chk("ink/lightBg", LightInk, LightBg)
            chk("dim/lightBg", LightDim, LightBg)
            chk("dim/lightSurface", LightDim, LightSurface)
            chk("accent/lightBg", LightAccent, LightBg)
            chk("accent/lightSurface", LightAccent, LightSurface)
            chk("ink/darkBg", DarkInk, DarkBg)
            chk("dim/darkBg", DarkDim, DarkBg)
            chk("dim/darkCard", DarkDim, DarkCard)
            chk("accent/darkCard", DarkAccent, DarkCard)
            chk("dim/mist (kartu kaca terang)", LightDim, Mist)
            chk("dim/sand (kartu kaca terang)", LightDim, Sand)
            chk("dim/darkSurface", DarkDim, DarkSurface)
            chk("accent/darkBg", DarkAccent, DarkBg)
            chk("ink/ivory (chip, tombol gelap)", LightInk, Ivory)
            chk("ink/white (chip terang)", LightInk, Color.White)
            chk("white/ink (tombol terang)", Color.White, LightInk)
            // Blok pastel: tinta dan HeroDim di semua warna, juga tinta di pil putih 62% di atas blok
            for ((n, c) in listOf("pucuk" to Pucuk, "mentega" to Mentega, "senja" to Senja, "lavender" to Lavender)) {
                chk("heroInk/$n", HeroInk, c)
                chk("heroDim/$n", HeroDim, c)
            }
            chk("white/ink (ikon di tombol bulat ubin)", Color.White, LightInk)
        }
        assertTrue("kontras kurang: $bad", bad.isEmpty())
    }
}
