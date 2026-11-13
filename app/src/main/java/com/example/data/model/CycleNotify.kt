package com.example.data.model

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Pengingat untuk pasangan, hanya dari ringkasan yang dibagikan (tanpa data harian). Murni Kotlin, deterministik. */
enum class CycleNoticeKind { PRE2, TODAY, STARTED }

/** [key] dicatat sebagai terkirim agar tiap kejadian hanya sekali per siklus, mis. "pre2:2026-11-18". */
data class CycleNotice(val kind: CycleNoticeKind, val key: String)

object CycleNotify {
    const val NOTIFY_HOUR = 9
    const val STALE_DAYS = 45L
    /** Haid baru dianggap "baru mulai" bila ringkasan diperbarui paling lama 2 hari lalu. */
    private const val STARTED_WINDOW_DAYS = 2L

    fun due(
        s: CycleShare,
        now: LocalDateTime,
        alreadySent: Set<String>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<CycleNotice> {
        val updated = runCatching { Instant.parse(s.updatedAt).atZone(zone).toLocalDate() }.getOrNull() ?: return emptyList()
        val today = now.toLocalDate()
        if (updated.plusDays(STALE_DAYS).isBefore(today)) return emptyList()
        fun atNine(d: java.time.LocalDate) = !now.isBefore(d.atTime(NOTIFY_HOUR, 0))
        val out = ArrayList<CycleNotice>()
        val next = s.nextPeriodStart
        if (today == next.minusDays(2) && atNine(today)) out += CycleNotice(CycleNoticeKind.PRE2, "pre2:$next")
        if (today == next && atNine(today)) out += CycleNotice(CycleNoticeKind.TODAY, "today:$next")
        if (s.phase == CyclePhase.MENSTRUASI && s.cycleDay in 1..2 && !today.isBefore(updated) &&
            !today.isAfter(updated.plusDays(STARTED_WINDOW_DAYS)) && atNine(updated)
        ) {
            // awal haid = tanggal ringkasan dikurangi (hari ke-N - 1): sama untuk hari ke-1 maupun ke-2
            out += CycleNotice(CycleNoticeKind.STARTED, "started:${updated.minusDays(s.cycleDay - 1L)}")
        }
        return out.filter { it.key !in alreadySent }
    }
}
