package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pelacak aset: qty desimal, konversi qty × harga (pembulatan rupiah), untung/rugi, parsing harga & perubahan 24 jam. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HoldingsTest {
    @Test fun qtyAndSymbol() {
        assertEquals("0.0025", Holdings.normQty("0,0025"))
        assertEquals("1.5", Holdings.normQty(" 1.50 "))
        assertEquals("7", Holdings.normQty("007"))
        assertNull(Holdings.normQty("0")); assertNull(Holdings.normQty("0,000")); assertNull(Holdings.normQty("-1"))
        assertNull(Holdings.normQty("1.2.3")); assertNull(Holdings.normQty("1.12345678901"))
        assertEquals("12.345,678", Holdings.fmtQty("12345.678"))
        assertEquals("BBCA.JK", Holdings.normSymbol(" bbca.jk "))
        assertNull(Holdings.normSymbol("<x>"))
        assertEquals("c:BTC", Holdings.priceKey("CRYPTO", "BTC")); assertEquals("s:SPY", Holdings.priceKey("ETF", "SPY"))
        assertNull(Holdings.fromDoc(1, "NFT", "BTC", "1", "", 0, ""))
        assertEquals("0.5", Holdings.fromDoc(1, "CRYPTO", "eth", "0.50", "", -5, "")!!.qty)
    }

    @Test fun totalPnl() {
        val a = HoldingEntity(id = 1, kind = "CRYPTO", symbol = "BTC", qty = "1", avgCost = 1_000)
        val b = HoldingEntity(id = 2, kind = "CRYPTO", symbol = "ETH", qty = "2", avgCost = 500)
        val noCost = HoldingEntity(id = 3, kind = "CRYPTO", symbol = "SOL", qty = "5", avgCost = 0)
        fun qt(p: Double) = Quote(p, null, "IDR", null)
        val q = mapOf("c:BTC" to qt(1_200.0), "c:ETH" to qt(400.0), "c:SOL" to qt(9_999.0))
        // biaya 1000 + 1000 = 2000, nilai 1200 + 800 = 2000 → impas; SOL tanpa harga beli diabaikan
        assertEquals(0L, Holdings.totalPnl(listOf(a, b, noCost), q)!!.rp)
        assertEquals(20.0, Holdings.totalPnl(listOf(a), q)!!.pct, 1e-9)
        assertNull(Holdings.totalPnl(listOf(noCost), q))
        assertNull(Holdings.totalPnl(listOf(a), emptyMap()))
    }

    @Test fun valueAndPnl() {
        assertEquals(3_800_000L, Holdings.value("0.0025", 1_520_000_000.0))
        assertEquals(0L, Holdings.value("0.333", 0.4567))
        assertEquals(2L, Holdings.value("3", 0.5))
        assertEquals(3_333L, Holdings.value("0.1", 33_333.0))
        val p = Holdings.pnl("0.0025", 1_520_000_000.0, 1_350_000_000)!!
        assertEquals(425_000L, p.rp); assertEquals(425_000.0 / 3_375_000 * 100, p.pct, 1e-9)
        assertEquals(-200L, Holdings.pnl("2", 900.0, 1_000)!!.rp)
        assertNull(Holdings.pnl("2", 900.0, 0))
        val hs = listOf(HoldingEntity(1, "CRYPTO", "BTC", qty = "0.0025"), HoldingEntity(2, "ETF", "SPY", qty = "1"))
        assertEquals(3_800_000L, Holdings.total(hs, mapOf("c:BTC" to Quote(1_520_000_000.0, 1.0, "IDR", null))))
    }

    @Test fun parsePricesAndChange() {
        val (q, at) = Holdings.parsePrices("""{"prices":{"c:BTC":{"price":1.5e9,"change24h":-2.345,"currency":"IDR","native":92000},"s:SPY":{"price":9.8e6,"change24h":null,"currency":"USD"},"s:BAD":{"price":"x"},"zz:1":{"price":1}},"updatedAt":123}""")
        assertEquals(setOf("c:BTC", "s:SPY"), q.keys)
        assertEquals(-2.345, q.getValue("c:BTC").change24h!!, 1e-12)
        assertNull(q.getValue("s:SPY").change24h); assertNull(q.getValue("s:SPY").native)
        assertEquals(123L, at)
        assertEquals(emptyMap<String, Quote>(), Holdings.parsePrices("rusak").first)
        assertEquals("−2,35%", Holdings.fmtChange(-2.345)); assertEquals("+1,20%", Holdings.fmtChange(1.2)); assertEquals("–", Holdings.fmtChange(null))
    }

    /** Logo kripto Android == web (CRYPTO_LOGOS & CRYPTO_BADGE di holdings.ts); semua koin populer tercakup. */
    @Test fun cryptoLogosMatchWeb() {
        val f = listOf(java.io.File("../web/src/data/holdings.ts"), java.io.File("web/src/data/holdings.ts")).first { it.exists() }
        val txt = f.readText()
        val web = Regex("'([A-Z]+)'").findAll(txt.substringAfter("export const CRYPTO_LOGOS").substringBefore("\n")).map { it.groupValues[1] }.toSet()
        assertEquals(CryptoIconData.icons.keys + CRYPTO_RASTER.keys, web)
        val badges = Regex("([A-Z]+): \\['(#[0-9A-F]{6})'").findAll(txt.substringAfter("export const CRYPTO_BADGE")).map { it.groupValues[1] to it.groupValues[2] }.toMap()
        assertEquals(Holdings.CRYPTO_BADGE.mapValues { "#%06X".format(it.value.first and 0xFFFFFF) }, badges)
        Holdings.POPULAR.getValue("CRYPTO").forEach { (s, _) -> assert(s in CryptoIconData.icons || s in CRYPTO_RASTER || s in Holdings.CRYPTO_BADGE) { s } }
        val colors = Regex("'([A-Z0-9.-]+)': '(#[0-9A-F]{6})'").findAll(txt.substringAfter("export const TICKER_COLOR").substringBefore("}")).map { it.groupValues[1] to it.groupValues[2] }.toMap()
        assertEquals(Holdings.TICKER_COLOR.mapValues { "#%06X".format(it.value and 0xFFFFFF) }, colors)
        CryptoIconData.icons.values.flatten().forEach { l -> androidx.compose.ui.graphics.vector.PathParser().parsePathString(l.d) } // semua path bisa diurai
    }
}
