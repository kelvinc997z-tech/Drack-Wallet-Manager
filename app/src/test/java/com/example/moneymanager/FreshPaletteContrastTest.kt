package com.example.moneymanager

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penjaga kontras tema bawaan "Prisma": teks dan ikon di atas latar, kartu, dan kartu saldo prisma harus >= 4,5:1. */
class FreshPaletteContrastTest {
    private fun cr(a: Color, b: Color): Float {
        val (hi, lo) = if (a.luminance() > b.luminance()) a to b else b to a
        return (hi.luminance() + 0.05f) / (lo.luminance() + 0.05f)
    }

    @Test fun prismReadable() {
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
            for ((n, c) in listOf("base" to HeroBase, "aqua" to Aqua, "ice" to Ice, "peach" to Peach, "pink" to Pink)) {
                chk("heroInk/$n", HeroInk, c)
                chk("heroDim/$n", HeroDim, c)
            }
            chk("white/cobalt (tombol terang)", Color.White, Cobalt)
            chk("cobalt/lightBg", Cobalt, LightBg)
            chk("ink/cobaltLight (tombol gelap)", LightInk, CobaltLight)
            chk("cobaltLight/darkBg", CobaltLight, DarkBg)
            chk("cobaltLight/darkCard", CobaltLight, DarkCard)
        }
        assertTrue("kontras kurang: $bad", bad.isEmpty())
    }
}
