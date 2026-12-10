package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Logo rekening: kunci → merek, fallback emoji, kontras teks, dan daftar Android == web. */
class BrandLogosTest {
    @Test fun lookupAndFallback() {
        assertEquals("BCA", BrandLogos.find("bk:bca")?.name)
        assertEquals("Bibit", BrandLogos.find("iv:bibit")?.short)
        assertNull(BrandLogos.find("bk:tidakada"))
        assertNull(BrandLogos.find("🏦"))
        assertEquals("📱", accountEmoji("bk:tidakada", "EWALLET"))
        assertEquals("🏦", accountEmoji("bk:bca", "BANK"))
        assertEquals("📈", accountEmoji("", "investasi"))
        assertEquals("🐷", accountEmoji("🐷", "BANK"))
        assertEquals("🐷", AccountEntity(name = "x", initialBalance = 0, icon = "🐷").displayIcon)
        assertEquals("💳", AccountEntity(name = "x", initialBalance = 0, type = "KARTU_KREDIT", icon = "bk:bca").displayIcon)
    }

    @Test fun keysValidAndReadable() {
        val keys = BrandLogos.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        BrandLogos.all.forEach { b ->
            assertTrue(b.key, b.key.length <= 16 && Regex("^(bk|ew|iv):[a-z]+$").matches(b.key))
            assertTrue(b.key, BrandLogos.contrast(b.bg, b.fg) >= 4.5)
        }
        assertTrue(BrandLogos.forType("EWALLET").all { it.key.startsWith("ew:") })
        assertTrue(BrandLogos.forType("INVESTASI").all { it.key.startsWith("iv:") })
        assertTrue(BrandLogos.forType("TUNAI").isEmpty())
    }

    @Test fun sameListAsWeb() {
        val f = listOf(File("../web/src/data/brands.ts"), File("web/src/data/brands.ts")).first { it.exists() }
        val web = Regex("""\['([a-z:]+)', '([^']+)', '([^']+)', '#([0-9A-F]{6})'\]""").findAll(f.readText())
            .map { it.groupValues.drop(1) }.toList()
        val android = BrandLogos.all.map { listOf(it.key, it.name, it.short, "%06X".format(it.bg and 0xFFFFFF)) }
        assertEquals(android, web)
        val glyphs = Regex("""\['(\S+?)', '([^']+)'\]""").findAll(f.readText().substringAfter("INVEST_GLYPHS")).take(6).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(BrandLogos.investGlyphs, glyphs)
    }
}

/** Pembacaan logo jarak jauh dibatasi ukuran tanpa InputStream.readNBytes (API 33). */
class ReadAtMostTest {
    @Test fun readsAllWhenShorterThanMax() {
        val data = ByteArray(20_000) { (it % 251).toByte() }
        assertTrue(data.contentEquals(readAtMost(data.inputStream(), 200_001)))
    }
    @Test fun stopsAtMax() {
        val data = ByteArray(300_000)
        assertEquals(200_001, readAtMost(data.inputStream(), 200_001).size)
    }
    @Test fun emptyStream() {
        assertEquals(0, readAtMost(ByteArray(0).inputStream(), 10).size)
    }
}
