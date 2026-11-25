package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** Tumpukan kartu: warna & kontras, keluar minggu ini, saldo 30 hari (sama dengan accountCards.test.ts). */
class AccountCardsTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun at(y: Int, m: Int, d: Int) = LocalDateTime.of(y, m, d, 12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun tx(id: Long, amount: Long, date: Long, type: TxType = TxType.OUT, acc: Long = 1, transfer: Boolean = false, pocket: Long? = null) =
        TxEntity(id = id, accountId = acc, categoryId = "food", amount = amount, type = type, date = date, isTransfer = transfer, pocketId = pocket)

    @Test fun colorsReadable() {
        // Palet DRACK, bukan warna merek: BCA tetap aksen lavender Bank
        assertEquals(AccountCards.accent("BANK"), 0xFFC4B5FD)
        AccountType.entries.forEach { t ->
            listOf(true, false).forEach { open ->
                val (top, bottom) = AccountCards.gradient(t.name, open)
                val fg = AccountCards.textOn(top)
                assertEquals(0xFFFFFFFF, fg) // teks putih di atas permukaan gelap DRACK
                assertTrue("${t.name} atas", BrandLogos.contrast(top, fg) >= 4.5)
                assertTrue("${t.name} bawah", BrandLogos.contrast(bottom, fg) >= 4.5)
                // tombol terisi: teks warna permukaan di atas latar fg
                assertTrue(BrandLogos.contrast(fg, AccountCards.CARD_BASE) >= 4.5)
            }
        }
    }

    @Test fun weekAndSpark() {
        val now = at(2026, 11, 25) // Rabu
        val txs = listOf(
            tx(1, 50_000, at(2026, 11, 23)), tx(2, 20_000, at(2026, 11, 22)),
            tx(3, 99_000, at(2026, 11, 24), transfer = true), tx(4, 7_000, at(2026, 11, 24), pocket = 3),
            tx(5, 100_000, at(2026, 11, 24), TxType.IN), tx(6, 1, at(2026, 11, 24), acc = 2)
        )
        val st = AccountCards.stats(1, 1_000_000, txs, now, zone)
        assertEquals(50_000L, st.weekOut)
        assertEquals(30, st.spark.size)
        assertEquals(1_000_000L, st.spark[28])
        assertEquals(1_006_000L, st.spark[27])
        assertEquals(CardStats(0, emptyList()), AccountCards.stats(1, 500, listOf(tx(1, 10, at(2026, 6, 1))), now, zone))
        assertEquals("Rp 48.750" to ".000", AccountCards.splitThousands("Rp 48.750.000"))
    }
}
