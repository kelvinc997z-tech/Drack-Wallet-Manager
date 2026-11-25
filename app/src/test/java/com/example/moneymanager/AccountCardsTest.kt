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
        assertEquals(0xFF005EB8, AccountCards.cardColor(AccountEntity(name = "x", initialBalance = 0, icon = "bk:bca")))
        (AccountType.entries.map { AccountCards.typeColor(it.name) } + BrandLogos.all.map { it.bg }).forEach { c ->
            assertTrue(c.toString(16), BrandLogos.contrast(c, AccountCards.textOn(c)) >= 4.5)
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
