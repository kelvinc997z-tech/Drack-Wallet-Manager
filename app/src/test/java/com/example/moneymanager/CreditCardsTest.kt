package com.example.moneymanager

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

/** Tes JVM murni logika kartu kredit & cicilan. */
class CreditCardsTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun ms(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun inst(start: LocalDate, months: Int, monthly: Long = 500_000) =
        InstallmentEntity(id = 1, accountId = 1, name = "HP", monthlyAmount = monthly, months = months, startDate = ms(start))

    @Test fun usageFromNegativeBalance() {
        val u = CreditCards.usage(10_000_000, -3_000_000)
        assertEquals(3_000_000, u.used); assertEquals(7_000_000, u.available); assertFalse(u.over)
        assertEquals(0.3f, u.fraction, 0.001f)
    }

    @Test fun overLimitAndOverpay() {
        val over = CreditCards.usage(1_000_000, -1_500_000)
        assertTrue(over.over); assertEquals(-500_000, over.available); assertEquals(1f, over.fraction, 0f)
        val paid = CreditCards.usage(1_000_000, 200_000)
        assertEquals(0, paid.used); assertEquals(1_000_000, paid.available)
    }

    @Test fun noLimitMeansNoBar() = assertEquals(0f, CreditCards.usage(0, -5).fraction, 0f)

    @Test fun nextDueClampsShortMonths() {
        assertEquals(LocalDate.of(2026, 12, 20), CreditCards.nextDue(20, LocalDate.of(2026, 12, 15)))
        assertEquals(LocalDate.of(2027, 1, 5), CreditCards.nextDue(5, LocalDate.of(2026, 12, 15)))
        assertEquals(LocalDate.of(2027, 2, 28), CreditCards.nextDue(31, LocalDate.of(2027, 2, 1)))
        assertEquals(LocalDate.of(2026, 12, 15), CreditCards.nextDue(15, LocalDate.of(2026, 12, 15)))
        assertNull(CreditCards.nextDue(0, LocalDate.of(2026, 12, 15)))
    }

    @Test fun installmentProgress() {
        val i = inst(LocalDate.of(2026, 10, 15), 6)
        val today = LocalDate.of(2026, 12, 15)
        assertEquals(3, CreditCards.billed(i, today, zone)) // 15 Okt, Nov, Des
        assertEquals(3, CreditCards.remainingMonths(i, today, zone))
        assertEquals(1_500_000, CreditCards.remainingAmount(i, today, zone))
        assertTrue(CreditCards.isActive(i, today, zone))
        assertEquals(0, CreditCards.remainingMonths(i, LocalDate.of(2027, 6, 1), zone))
    }

    @Test fun monthlyDueAndTotals() {
        val a = inst(LocalDate.of(2026, 10, 15), 6, 500_000)
        val b = inst(LocalDate.of(2026, 12, 1), 3, 300_000).copy(id = 2)
        val done = inst(LocalDate.of(2026, 1, 1), 3, 900_000).copy(id = 3)
        assertEquals(800_000, CreditCards.monthlyDue(listOf(a, b, done), YearMonth.of(2026, 12), zone))
        assertEquals(0, CreditCards.monthlyDue(listOf(done), YearMonth.of(2026, 12), zone))
        assertEquals(1_500_000 + 600_000, CreditCards.remainingTotal(listOf(a, b, done), LocalDate.of(2026, 12, 15), zone))
    }

    @Test fun validation() {
        assertTrue(CreditCards.checkInstallment("HP", 1, 12) is Check.Ok)
        assertTrue(CreditCards.checkInstallment("", 1, 12) is Check.Error)
        assertTrue(CreditCards.checkInstallment("HP", 0, 12) is Check.Error)
        assertTrue(CreditCards.checkInstallment("HP", 1, 0) is Check.Error)
        assertTrue(CreditCards.checkInstallment("HP", 1, 61) is Check.Error)
        assertTrue(CreditCards.checkLimit(0) is Check.Error)
        assertTrue(CreditCards.checkLimit(5_000_000) is Check.Ok)
    }

    @Test fun negativeInitialOnlyForCards() {
        assertTrue(Ledger.checkInitialBalance(-1) is Check.Error)
        assertTrue(Ledger.checkInitialBalance(-1, allowNegative = true) is Check.Ok)
    }
}
