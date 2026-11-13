package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleMathTest {
    private fun d(s: String) = LocalDate.parse(s)
    private fun flowDays(vararg s: String) = s.map { CycleDay(d(it), flow = 2) }
    /** Haid [len] hari mulai [start]. */
    private fun run(start: String, len: Int) = (0 until len).map { CycleDay(d(start).plusDays(it.toLong()), flow = 2) }
    private val defaults = CycleSettings()

    @Test fun oneMissingDayDoesNotSplitRunTwoDo() {
        val one = CycleMath.periods(flowDays("2026-01-01", "2026-01-02", "2026-01-04", "2026-01-05"))
        assertEquals(listOf(LoggedPeriod(d("2026-01-01"), d("2026-01-05"))), one)
        val two = CycleMath.periods(flowDays("2026-01-01", "2026-01-02", "2026-01-05", "2026-01-06"))
        assertEquals(2, two.size)
        assertEquals(d("2026-01-05"), two[1].start)
    }

    @Test fun zeroFlowDayIsNotAPeriodDayAndInputOrderDoesNotMatter() {
        val days = listOf(CycleDay(d("2026-01-03"), 1), CycleDay(d("2026-01-01"), 3), CycleDay(d("2026-01-02"), 0))
        // 2 Jan (flow 0) bukan hari haid, tetapi satu hari kosong tidak memecah haid
        assertEquals(listOf(LoggedPeriod(d("2026-01-01"), d("2026-01-03"))), CycleMath.periods(days))
    }

    @Test fun cycleLengthsDropOutliers() {
        // 28, 14 (terlalu pendek), 61 (terlalu panjang), 30
        val starts = listOf("2026-01-01", "2026-01-29", "2026-02-12", "2026-04-14", "2026-05-14")
        val p = CycleMath.periods(starts.flatMap { run(it, 1) })
        assertEquals(listOf(28, 30), CycleMath.cycleLengths(p))
        // batas tepat 15 dan 60 dipakai
        val edge = CycleMath.periods(run("2026-01-01", 1) + run("2026-01-16", 1) + run("2026-03-17", 1))
        assertEquals(listOf(15, 60), CycleMath.cycleLengths(edge))
    }

    @Test fun averageRoundsHalfUpAndUsesLastSix() {
        assertEquals(29, CycleMath.average(listOf(28, 29), 99)) // 28,5 -> 29
        assertEquals(28, CycleMath.average(listOf(28, 28, 29), 99)) // 28,33
        assertEquals(29, CycleMath.average(listOf(28, 28, 29, 29, 29), 99)) // 28,6
        assertEquals(30, CycleMath.average(listOf(10, 10, 30, 30, 30, 30, 30, 30), 99)) // hanya 6 terakhir
        assertEquals(26, CycleMath.average(emptyList(), 26))
    }

    @Test fun noHistoryUsesSettingsAndPredictsNothing() {
        val f = CycleMath.forecast(emptyList(), CycleSettings(31, 6), d("2026-03-10"))
        assertTrue(f.predicted.isEmpty())
        assertEquals(31, f.avgCycle); assertEquals(6, f.avgPeriod)
        assertTrue(f.usesDefaultCycle && f.usesDefaultPeriod)
        assertNull(CycleMath.phaseOn(f, d("2026-03-10")))
        assertNull(CycleMath.statusPhase(f, d("2026-03-10")))
        assertNull(CycleMath.share(f, d("2026-03-10"), ""))
    }

    @Test fun singlePeriodUsesDefaultsForPrediction() {
        val f = CycleMath.forecast(run("2026-03-01", 4), CycleSettings(30, 5), d("2026-03-10"))
        assertTrue(f.usesDefaultCycle)
        assertFalse(f.usesDefaultPeriod) // satu haid sudah selesai: panjangnya dipakai (4)
        assertEquals(4, f.avgPeriod)
        assertEquals(d("2026-03-31"), f.nextStart)
        assertEquals(Regularity.BELUM_CUKUP_DATA, f.regularity)
    }

    @Test fun predictionDatesOvulationAndFertileWindow() {
        // 3 haid: awal 1 Jan, 29 Jan, 26 Feb => siklus 28, 28; lama haid 5
        val days = run("2026-01-01", 5) + run("2026-01-29", 5) + run("2026-02-26", 5)
        val f = CycleMath.forecast(days, defaults, d("2026-03-05"))
        assertEquals(28, f.avgCycle); assertEquals(5, f.avgPeriod)
        assertEquals(3, f.predicted.size)
        val n1 = f.predicted[0]
        assertEquals(d("2026-03-26"), n1.start)
        assertEquals(d("2026-03-30"), n1.periodEnd) // 5 hari
        assertEquals(d("2026-03-12"), n1.ovulation) // awal - 14
        assertEquals(d("2026-03-07"), n1.fertileStart) // ovulasi - 5
        assertEquals(d("2026-03-13"), n1.fertileEnd) // ovulasi + 1
        assertEquals(d("2026-04-23"), f.predicted[1].start)
        assertEquals(d("2026-05-21"), f.predicted[2].start)
        assertTrue(CycleMath.isFertile(f, d("2026-03-07")) && CycleMath.isFertile(f, d("2026-03-13")))
        assertFalse(CycleMath.isFertile(f, d("2026-03-06")) || CycleMath.isFertile(f, d("2026-03-14")))
        assertTrue(CycleMath.isOvulation(f, d("2026-03-12")))
        assertTrue(CycleMath.isPredictedPeriod(f, d("2026-03-28")))
    }

    @Test fun phasesAcrossACycle() {
        val days = run("2026-01-01", 5) + run("2026-01-29", 5) + run("2026-02-26", 5)
        val f = CycleMath.forecast(days, defaults, d("2026-03-05"))
        fun ph(s: String) = CycleMath.phaseOn(f, d(s))
        assertEquals(CyclePhase.MENSTRUASI, ph("2026-02-26"))
        assertEquals(CyclePhase.MENSTRUASI, ph("2026-03-02"))
        assertEquals(CyclePhase.FOLIKULAR, ph("2026-03-03"))
        assertEquals(CyclePhase.FOLIKULAR, ph("2026-03-06"))
        assertEquals(CyclePhase.OVULASI, ph("2026-03-07"))
        assertEquals(CyclePhase.OVULASI, ph("2026-03-13"))
        assertEquals(CyclePhase.LUTEAL, ph("2026-03-14"))
        assertEquals(CyclePhase.LUTEAL, ph("2026-03-25"))
        assertEquals(CyclePhase.MENSTRUASI, ph("2026-03-26")) // haid perkiraan
        assertEquals(CyclePhase.FOLIKULAR, ph("2026-04-02"))
        assertNull(ph("2025-12-31")) // sebelum catatan pertama
        assertNull(ph("2026-06-30")) // setelah siklus ke-3
        // tanggal lampau memakai awal haid tercatat berikutnya: 10 Jan antara 1 Jan dan 29 Jan
        assertEquals(CyclePhase.FOLIKULAR, ph("2026-01-09"))
        assertEquals(CyclePhase.OVULASI, ph("2026-01-10")) // 29 Jan - 14 = 15 Jan; jendela 10..16 Jan
        assertEquals(CyclePhase.OVULASI, ph("2026-01-16"))
        assertEquals(CyclePhase.LUTEAL, ph("2026-01-17"))
    }

    @Test fun statusDayAndDaysUntil() {
        val days = run("2026-01-01", 5) + run("2026-01-29", 5) + run("2026-02-26", 5)
        val f = CycleMath.forecast(days, defaults, d("2026-03-05"))
        assertEquals(8, CycleMath.cycleDay(f, d("2026-03-05")))
        assertEquals(21, CycleMath.daysUntilNext(f, d("2026-03-05")))
        assertEquals(CyclePhase.FOLIKULAR, CycleMath.statusPhase(f, d("2026-03-05")))
        val s = CycleMath.share(f, d("2026-03-05"), "t")!!
        assertEquals(CycleShare(CyclePhase.FOLIKULAR, 8, d("2026-03-26"), 21, "t"), s)
    }

    @Test fun overdueIsNotRolledForward() {
        val days = run("2026-01-01", 5) + run("2026-01-29", 5) + run("2026-02-26", 5)
        val today = d("2026-04-10") // 15 hari setelah perkiraan 26 Mar, lebih dari lama haid
        val f = CycleMath.forecast(days, defaults, today)
        assertEquals(d("2026-03-26"), f.nextStart) // tidak bergeser
        assertEquals(-15, CycleMath.daysUntilNext(f, today))
        assertEquals(CyclePhase.LUTEAL, CycleMath.statusPhase(f, today))
        assertEquals(44, CycleMath.cycleDay(f, today))
        assertEquals(-15, CycleMath.share(f, today, "")!!.daysUntil)
    }

    @Test fun periodRunningTodayIsMenstruasiAndDoesNotShrinkAverage() {
        val days = run("2026-01-01", 5) + run("2026-01-29", 5) + run("2026-02-26", 1) // hari pertama saja
        val f = CycleMath.forecast(days, defaults, d("2026-02-26"))
        assertEquals(5, f.avgPeriod) // haid berjalan tidak dihitung
        assertEquals(CyclePhase.MENSTRUASI, CycleMath.statusPhase(f, d("2026-02-26")))
        assertEquals(1, CycleMath.cycleDay(f, d("2026-02-26")))
    }

    @Test fun regularityLabels() {
        assertEquals(Regularity.BELUM_CUKUP_DATA, CycleMath.regularity(listOf(28, 28)))
        assertEquals(Regularity.TERATUR, CycleMath.regularity(listOf(28, 28, 28)))
        assertEquals(Regularity.TERATUR, CycleMath.regularity(listOf(26, 30, 28, 28))) // sd ~1,41
        assertEquals(Regularity.TERATUR, CycleMath.regularity(listOf(26, 30, 26, 30))) // sd tepat 2 => masih teratur
        assertEquals(Regularity.CUKUP_TERATUR, CycleMath.regularity(listOf(24, 30, 24, 30))) // sd 3
        assertEquals(Regularity.CUKUP_TERATUR, CycleMath.regularity(listOf(24, 32, 24, 32))) // sd tepat 4
        assertEquals(Regularity.TIDAK_TERATUR, CycleMath.regularity(listOf(22, 34, 22, 34))) // sd 6
        // hanya 6 terakhir yang dihitung
        assertEquals(Regularity.TERATUR, CycleMath.regularity(listOf(15, 60, 28, 28, 28, 28, 28, 28)))
    }

    @Test fun regularityNeedsThreeCompletedCyclesAfterOutliers() {
        // 4 haid = 3 selisih, tetapi 29 Jan -> 10 Feb (12 hari) dibuang sebagai outlier => hanya 2 siklus
        val days = run("2026-01-01", 1) + run("2026-01-29", 1) + run("2026-02-10", 1) + run("2026-03-10", 1)
        val f = CycleMath.forecast(days, defaults, d("2026-03-11"))
        assertEquals(listOf(28, 28), f.cycleLengths)
        assertEquals(Regularity.BELUM_CUKUP_DATA, f.regularity)
    }

    @Test fun leapYearFebruary() {
        // 2028 kabisat: 1 Feb + 28 = 29 Feb; 2027 bukan: 1 Feb + 28 = 1 Mar
        val leap = CycleMath.forecast(run("2028-02-01", 5), defaults, d("2028-02-10"))
        assertEquals(d("2028-02-29"), leap.nextStart)
        assertEquals(d("2028-02-15"), leap.predicted[0].ovulation)
        val plain = CycleMath.forecast(run("2027-02-01", 5), defaults, d("2027-02-10"))
        assertEquals(d("2027-03-01"), plain.nextStart)
        assertEquals(d("2027-02-15"), plain.predicted[0].ovulation)
        // haid yang melewati 29 Feb
        val across = CycleMath.periods(run("2028-02-27", 4))
        assertEquals(d("2028-03-01"), across[0].end)
        assertEquals(4, across[0].length)
    }

    @Test fun monthAndYearBoundaries() {
        val f = CycleMath.forecast(run("2026-12-28", 5), CycleSettings(30, 5), d("2026-12-30"))
        assertEquals(d("2027-01-27"), f.nextStart)
        assertEquals(d("2027-01-13"), f.predicted[0].ovulation)
        assertEquals(d("2027-01-08"), f.predicted[0].fertileStart)
        // haid yang melewati pergantian tahun adalah satu haid
        assertEquals(1, CycleMath.periods(run("2026-12-30", 5)).size)
        assertEquals(d("2027-01-03"), CycleMath.periods(run("2026-12-30", 5))[0].end)
        assertEquals(d("2027-02-26"), f.predicted[1].start)
        assertEquals(d("2027-03-28"), f.predicted[2].start)
    }

    @Test fun cycleDayIsNullBeforeLastLoggedStart() {
        val f = CycleMath.forecast(run("2026-03-10", 3), defaults, d("2026-03-05"))
        assertNull(CycleMath.cycleDay(f, d("2026-03-05")))
    }

    @Test fun dayIsEmptyHelper() {
        assertTrue(CycleDay(d("2026-01-01")).isEmpty)
        assertFalse(CycleDay(d("2026-01-01"), note = "x").isEmpty)
        assertTrue(CycleDay(d("2026-01-01"), note = "  ").isEmpty)
        assertFalse(CycleDay(d("2026-01-01"), flow = 1).isEmpty)
    }
}
