package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CycleNotifyTest {
    private val utc = ZoneId.of("UTC")
    private fun share(next: String, updated: String = "2026-11-10T01:00:00Z", phase: CyclePhase = CyclePhase.FOLIKULAR, day: Int = 5) =
        CycleShare(phase, day, LocalDate.parse(next), 0, updated)
    private fun at(s: String) = LocalDateTime.parse(s)
    private fun due(s: CycleShare, now: String, sent: Set<String> = emptySet()) = CycleNotify.due(s, at(now), sent, utc)

    @Test fun twoDaysBeforeOnlyOnThatDayAndFromNine() {
        val s = share("2026-11-18")
        assertEquals(emptyList<CycleNotice>(), due(s, "2026-11-16T08:59"))
        assertEquals(listOf(CycleNotice(CycleNoticeKind.PRE2, "pre2:2026-11-18")), due(s, "2026-11-16T09:00"))
        assertEquals(listOf(CycleNoticeKind.PRE2), due(s, "2026-11-16T23:59").map { it.kind })
        assertTrue(due(s, "2026-11-15T12:00").isEmpty()) // 3 hari lagi
        assertTrue(due(s, "2026-11-17T12:00").isEmpty()) // lewat hari "2 hari lagi": tidak dikirim terlambat dengan teks salah
    }

    @Test fun onTheDayFromNine() {
        val s = share("2026-11-18")
        assertTrue(due(s, "2026-11-18T08:00").isEmpty())
        assertEquals(listOf(CycleNotice(CycleNoticeKind.TODAY, "today:2026-11-18")), due(s, "2026-11-18T09:00"))
    }

    @Test fun deduplicationBySentKeys() {
        val s = share("2026-11-18")
        assertTrue(due(s, "2026-11-16T10:00", setOf("pre2:2026-11-18")).isEmpty())
        // kunci siklus lain tidak menghalangi
        assertEquals(1, due(s, "2026-11-16T10:00", setOf("pre2:2026-10-21")).size)
        assertEquals(1, due(s, "2026-11-18T10:00", setOf("pre2:2026-11-18")).size)
    }

    @Test fun nextPeriodInThePastGivesNothing() {
        assertTrue(due(share("2026-11-10", updated = "2026-11-01T01:00:00Z"), "2026-11-12T10:00").isEmpty())
    }

    @Test fun newPeriodStartedOncePerPeriodDay1And2() {
        val d1 = share("2026-12-08", updated = "2026-11-10T01:00:00Z", phase = CyclePhase.MENSTRUASI, day = 1)
        assertTrue(due(d1, "2026-11-10T08:59").isEmpty())
        assertEquals(listOf(CycleNotice(CycleNoticeKind.STARTED, "started:2026-11-10")), due(d1, "2026-11-10T09:00"))
        assertEquals(1, due(d1, "2026-11-12T15:00").size) // masih dalam 2 hari
        assertTrue(due(d1, "2026-11-13T10:00").isEmpty()) // terlalu lama
        val d2 = share("2026-12-08", updated = "2026-11-11T05:00:00Z", phase = CyclePhase.MENSTRUASI, day = 2)
        assertEquals("started:2026-11-10", due(d2, "2026-11-11T10:00").single().key) // kunci sama dengan hari ke-1
        assertTrue(due(d2, "2026-11-11T10:00", setOf("started:2026-11-10")).isEmpty())
        // hari ke-3 atau fase lain tidak memicu
        assertTrue(due(d1.copy(cycleDay = 3), "2026-11-10T10:00").isEmpty())
        assertTrue(due(d1.copy(phase = CyclePhase.LUTEAL), "2026-11-10T10:00").isEmpty())
    }

    @Test fun staleSummaryGivesNothing() {
        val old = share("2026-11-18", updated = "2026-10-01T01:00:00Z") // 46 hari pada 16 Nov
        assertTrue(due(old, "2026-11-16T10:00").isEmpty())
        val edge = share("2026-11-18", updated = "2026-10-02T01:00:00Z") // tepat 45 hari
        assertEquals(1, due(edge, "2026-11-16T10:00").size)
        assertTrue(due(share("2026-11-18", updated = "bukan-tanggal"), "2026-11-16T10:00").isEmpty())
    }

    @Test fun boundariesYearAndLeapFebruary() {
        assertEquals("pre2:2027-01-01", due(share("2027-01-01", updated = "2026-12-20T00:00:00Z"), "2026-12-30T09:00").single().key)
        assertEquals("pre2:2028-03-01", due(share("2028-03-01", updated = "2028-02-20T00:00:00Z"), "2028-02-28T09:00").single().key)
        assertTrue(due(share("2028-03-01", updated = "2028-02-20T00:00:00Z"), "2028-02-27T12:00").isEmpty())
        assertEquals("pre2:2027-03-01", due(share("2027-03-01", updated = "2027-02-20T00:00:00Z"), "2027-02-27T09:00").single().key)
        assertEquals("pre2:2028-02-29", due(share("2028-02-29", updated = "2028-02-20T00:00:00Z"), "2028-02-27T09:00").single().key)
        assertEquals("today:2028-02-29", due(share("2028-02-29", updated = "2028-02-20T00:00:00Z"), "2028-02-29T09:00").single().key)
    }

    @Test fun zoneDecidesTheSummaryDate() {
        // 20:00Z pada 10 Nov = 11 Nov 03:00 di Jakarta
        val s = share("2026-12-08", updated = "2026-11-10T20:00:00Z", phase = CyclePhase.MENSTRUASI, day = 1)
        val jkt = ZoneId.of("Asia/Jakarta")
        assertEquals("started:2026-11-11", CycleNotify.due(s, at("2026-11-11T09:00"), emptySet(), jkt).single().key)
    }
}
