package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penjaga kontras tema bawaan "Volt": teks dan ikon di atas latar, kartu, dan kartu saldo limau harus >= 4,5:1. */
class FreshPaletteContrastTest {
    private fun cr(a: Color, b: Color): Float {
        val (hi, lo) = if (a.luminance() > b.luminance()) a to b else b to a
        return (hi.luminance() + 0.05f) / (lo.luminance() + 0.05f)
    }

    @Test fun voltReadable() {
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
            chk("heroInk/top", HeroInk, HeroTop)
            chk("heroInk/bottom", HeroInk, HeroBottom)
            chk("heroDim/top", HeroDim, HeroTop)
            chk("heroDim/bottom", HeroDim, HeroBottom)
            chk("volt/ink (tombol terang)", Volt, LightInk)
            chk("ink/volt (tombol gelap)", LightInk, Volt)
            chk("white/violet", Color.White, LightAccent)
            chk("ink/lilac", LightInk, DarkAccent)
        }
        assertTrue("kontras kurang: $bad", bad.isEmpty())
    }
}
