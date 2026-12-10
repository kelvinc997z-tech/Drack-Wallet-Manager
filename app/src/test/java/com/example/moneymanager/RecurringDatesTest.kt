package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RecurringDatesTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun ms(y: Int, m: Int, d: Int) = LocalDateTime.of(y, m, d, 9, 30).atZone(zone).toInstant().toEpochMilli()
    private fun date(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    private fun chain(start: LocalDate, n: Int): List<LocalDate> {
        val anchor = start.dayOfMonth
        var cur = ms(start.year, start.monthValue, start.dayOfMonth)
        return List(n) { cur = RecurringDates.next(cur, "MONTHLY", zone, anchor); date(cur) }
    }

    @Test fun `31 Jan tidak bergeser setelah bulan pendek`() {
        assertEquals(
            listOf(LocalDate.of(2025, 2, 28), LocalDate.of(2025, 3, 31), LocalDate.of(2025, 4, 30), LocalDate.of(2025, 5, 31)),
            chain(LocalDate.of(2025, 1, 31), 4)
        )
    }

    @Test fun `tahun kabisat Februari 29`() {
        assertEquals(listOf(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 31)), chain(LocalDate.of(2024, 1, 31), 2))
        assertEquals(LocalDate.of(2025, 2, 28), chain(LocalDate.of(2025, 1, 29), 1).single())
    }

    @Test fun `jangkar 30 dan 29 melewati Februari`() {
        assertEquals(listOf(LocalDate.of(2025, 2, 28), LocalDate.of(2025, 3, 30)), chain(LocalDate.of(2025, 1, 30), 2))
        assertEquals(LocalDate.of(2026, 3, 29), chain(LocalDate.of(2024, 2, 29), 25).last())
    }

    @Test fun `tanggal biasa tetap dan lewat tahun baru`() {
        assertEquals(LocalDate.of(2026, 1, 15), RecurringDates.next(ms(2025, 12, 15), "MONTHLY", zone, 15).let(::date))
    }

    @Test fun `tanpa jangkar memakai hari saat ini dan jam dipertahankan`() {
        val r = RecurringDates.next(ms(2025, 1, 10), "MONTHLY", zone)
        assertEquals(LocalDate.of(2025, 2, 10), date(r))
        assertEquals(9, java.time.Instant.ofEpochMilli(r).atZone(zone).hour)
    }

    @Test fun `harian dan mingguan tidak berubah`() {
        assertEquals(LocalDate.of(2025, 3, 1), date(RecurringDates.next(ms(2025, 2, 28), "DAILY", zone)))
        assertEquals(LocalDate.of(2025, 3, 7), date(RecurringDates.next(ms(2025, 2, 28), "WEEKLY", zone)))
    }
}
