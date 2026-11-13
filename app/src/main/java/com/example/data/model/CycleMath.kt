package com.example.data.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.sqrt

/*
 * Kalender siklus: murni Kotlin (tanpa Android) dan deterministik: "hari ini" selalu dikirim sebagai parameter.
 * Semua hasil adalah PERKIRAAN dari rata-rata catatan pengguna, bukan alat kontrasepsi dan bukan diagnosis.
 */

/** Satu hari catatan. [flow] 0 = tidak ada, 1 ringan, 2 sedang, 3 deras. Kunci gejala/suasana hati stabil (bukan teks tampilan). */
data class CycleDay(
    val day: LocalDate,
    val flow: Int = 0,
    val symptoms: List<String> = emptyList(),
    val mood: String? = null,
    val note: String? = null,
) {
    val isEmpty get() = flow == 0 && symptoms.isEmpty() && mood.isNullOrEmpty() && note.isNullOrBlank()
}

data class CycleSettings(
    val cycleLength: Int = 28,
    val periodLength: Int = 5,
    val shareWithPartner: Boolean = false,
)

/** Fase untuk satu tanggal. [code] dipakai di dokumen ringkasan yang dibagikan. */
enum class CyclePhase(val code: String) {
    MENSTRUASI("menstruasi"), FOLIKULAR("folikular"), OVULASI("ovulasi"), LUTEAL("luteal");

    companion object {
        fun fromCode(c: String?): CyclePhase? = entries.firstOrNull { it.code == c }
    }
}

/** Satu haid yang tercatat: deretan hari berurutan dengan flow > 0. */
data class LoggedPeriod(val start: LocalDate, val end: LocalDate) {
    val length get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
}

/** Satu siklus perkiraan ke depan. */
data class PredictedCycle(val start: LocalDate, val periodEnd: LocalDate, val ovulation: LocalDate) {
    val fertileStart: LocalDate get() = ovulation.minusDays(5)
    val fertileEnd: LocalDate get() = ovulation.plusDays(1)
}

enum class Regularity { TERATUR, CUKUP_TERATUR, TIDAK_TERATUR, BELUM_CUKUP_DATA }

/** Ringkasan yang boleh dilihat pasangan (tanpa data harian). */
data class CycleShare(
    val phase: CyclePhase,
    val cycleDay: Int,
    val nextPeriodStart: LocalDate,
    val daysUntil: Int,
    val updatedAt: String = "",
)

data class CycleForecast(
    val periods: List<LoggedPeriod>,
    /** Panjang siklus terpakai (sudah tanpa outlier), urut waktu. */
    val cycleLengths: List<Int>,
    val avgCycle: Int,
    val avgPeriod: Int,
    val usesDefaultCycle: Boolean,
    val usesDefaultPeriod: Boolean,
    val predicted: List<PredictedCycle>,
    val regularity: Regularity,
) {
    val lastStart: LocalDate? get() = periods.lastOrNull()?.start
    val nextStart: LocalDate? get() = predicted.firstOrNull()?.start
}

object CycleMath {
    const val MIN_CYCLE = 15
    const val MAX_CYCLE = 60
    const val PREDICT_AHEAD = 3
    const val LUTEAL_DAYS = 14
    const val MAX_NOTE = 300
    const val MAX_SYMPTOMS = 12

    /** Satu hari kosong di antara dua hari haid tidak memecah haid; dua hari kosong atau lebih memecah. */
    fun periods(days: Collection<CycleDay>): List<LoggedPeriod> {
        val flowDays = days.filter { it.flow > 0 }.map { it.day }.distinct().sorted()
        if (flowDays.isEmpty()) return emptyList()
        val out = ArrayList<LoggedPeriod>()
        var start = flowDays[0]
        var prev = start
        for (d in flowDays.drop(1)) {
            if (ChronoUnit.DAYS.between(prev, d) > 2) { out += LoggedPeriod(start, prev); start = d }
            prev = d
        }
        out += LoggedPeriod(start, prev)
        return out
    }

    /** Selisih awal haid berurutan; di luar 15..60 hari dibuang sebagai outlier. */
    fun cycleLengths(periods: List<LoggedPeriod>): List<Int> =
        periods.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.start, b.start).toInt() }
            .filter { it in MIN_CYCLE..MAX_CYCLE }

    private fun roundHalfUp(v: Double): Int = floor(v + 0.5).toInt()

    /** Rata-rata maksimal 6 terakhir, dibulatkan ke atas pada .5; kosong memakai [default]. */
    fun average(values: List<Int>, default: Int): Int =
        if (values.isEmpty()) default else roundHalfUp(values.takeLast(6).average())

    /** Simpangan baku populasi. */
    fun stdDev(values: List<Int>): Double {
        if (values.isEmpty()) return 0.0
        val m = values.average()
        return sqrt(values.sumOf { (it - m) * (it - m) } / values.size)
    }

    fun regularity(lengths: List<Int>): Regularity {
        if (lengths.size < 3) return Regularity.BELUM_CUKUP_DATA
        val sd = stdDev(lengths.takeLast(6))
        return when {
            sd <= 2.0 -> Regularity.TERATUR
            sd <= 4.0 -> Regularity.CUKUP_TERATUR
            else -> Regularity.TIDAK_TERATUR
        }
    }

    fun forecast(days: Collection<CycleDay>, settings: CycleSettings, today: LocalDate): CycleForecast {
        val all = periods(days)
        val lengths = cycleLengths(all)
        // Haid yang masih berjalan (hari ini atau kemarin masih tercatat) belum lengkap: jangan menurunkan rata-rata
        val last = all.lastOrNull()
        val ongoing = last != null && last.end >= today.minusDays(1)
        val complete = if (ongoing && all.size > 1) all.dropLast(1) else all
        val avgCycle = average(lengths, settings.cycleLength)
        val avgPeriod = average(complete.map { it.length }, settings.periodLength)
        val predicted = if (last == null) emptyList() else (1..PREDICT_AHEAD).map { k ->
            val start = last.start.plusDays((avgCycle.toLong()) * k)
            PredictedCycle(start, start.plusDays(avgPeriod - 1L), start.minusDays(LUTEAL_DAYS.toLong()))
        }
        return CycleForecast(all, lengths, avgCycle, avgPeriod, lengths.isEmpty(), complete.isEmpty(), predicted, regularity(lengths))
    }

    fun isInLoggedPeriod(f: CycleForecast, d: LocalDate) = f.periods.any { !d.isBefore(it.start) && !d.isAfter(it.end) }
    fun isPredictedPeriod(f: CycleForecast, d: LocalDate) = f.predicted.any { !d.isBefore(it.start) && !d.isAfter(it.periodEnd) }
    fun isFertile(f: CycleForecast, d: LocalDate) = f.predicted.any { !d.isBefore(it.fertileStart) && !d.isAfter(it.fertileEnd) }
    fun isOvulation(f: CycleForecast, d: LocalDate) = f.predicted.any { it.ovulation == d }

    /**
     * Fase untuk [d]; null bila di luar rentang yang bisa diperkirakan (sebelum catatan pertama, atau setelah siklus ke-3).
     * Untuk tanggal yang sudah lewat, awal siklus berikutnya adalah awal haid tercatat berikutnya.
     */
    fun phaseOn(f: CycleForecast, d: LocalDate): CyclePhase? {
        if (isInLoggedPeriod(f, d) || isPredictedPeriod(f, d)) return CyclePhase.MENSTRUASI
        val starts = f.periods.map { it.start } + f.predicted.map { it.start }
        val next = starts.firstOrNull { it.isAfter(d) } ?: return null
        if (starts.first().isAfter(d)) return null
        val ovulation = next.minusDays(LUTEAL_DAYS.toLong())
        return when {
            d.isBefore(ovulation.minusDays(5)) -> CyclePhase.FOLIKULAR
            !d.isAfter(ovulation.plusDays(1)) -> CyclePhase.OVULASI
            else -> CyclePhase.LUTEAL
        }
    }

    /** Hari ke-N siklus berjalan (awal haid terakhir = hari 1); null tanpa catatan atau bila [today] sebelum catatan terakhir. */
    fun cycleDay(f: CycleForecast, today: LocalDate): Int? =
        f.lastStart?.let { ChronoUnit.DAYS.between(it, today).toInt() + 1 }?.takeIf { it >= 1 }

    /** Hari ke perkiraan haid berikutnya; negatif bila sudah lewat (terlambat). */
    fun daysUntilNext(f: CycleForecast, today: LocalDate): Int? =
        f.nextStart?.let { ChronoUnit.DAYS.between(today, it).toInt() }

    /**
     * Fase untuk kartu status. Bila perkiraan haid sudah lewat tanpa catatan baru, tidak digulirkan diam-diam:
     * tetap luteal dan dilaporkan terlambat (kecuali hari ini tercatat sebagai haid).
     */
    fun statusPhase(f: CycleForecast, today: LocalDate): CyclePhase? {
        if (isInLoggedPeriod(f, today)) return CyclePhase.MENSTRUASI
        val until = daysUntilNext(f, today) ?: return null
        return if (until < 0) CyclePhase.LUTEAL else phaseOn(f, today)
    }

    fun share(f: CycleForecast, today: LocalDate, updatedAt: String): CycleShare? {
        val phase = statusPhase(f, today) ?: return null
        val day = cycleDay(f, today) ?: return null
        val next = f.nextStart ?: return null
        return CycleShare(phase, day, next, ChronoUnit.DAYS.between(today, next).toInt(), updatedAt)
    }
}

/** Isi tab Siklus untuk UI: catatan sendiri, pengaturan, dan ringkasan pasangan (bila dibagikan). */
data class CycleUiState(
    val days: Map<LocalDate, CycleDay> = emptyMap(),
    val settings: CycleSettings = CycleSettings(),
    val loaded: Boolean = false,
    val loadFailed: Boolean = false,
    val partnerShare: CycleShare? = null,
    /** Pengingat dari pasangan menyala di perangkat ini (lokal, bawaan mati). */
    val partnerNotify: Boolean = false,
)
