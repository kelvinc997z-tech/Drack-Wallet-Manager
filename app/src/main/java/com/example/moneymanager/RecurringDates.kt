package com.example.moneymanager

import java.time.Instant
import java.time.ZoneId

/** Penghitung tanggal transaksi berulang. Bulanan dijepit ke akhir bulan tetapi tidak "bergeser" selamanya. */
object RecurringDates {
    /** Hari-dalam-bulan asli (1..31) dari tanggal aturan, dipakai sebagai jangkar bulanan. */
    fun anchorDayOf(ruleDateMillis: Long, zone: ZoneId): Int =
        Instant.ofEpochMilli(ruleDateMillis).atZone(zone).dayOfMonth

    /**
     * Tanggal jatuh tempo berikutnya setelah [currentMillis]. Untuk bulanan, hari diambil dari [anchorDay]
     * (bukan dari tanggal saat ini) lalu dijepit ke akhir bulan: 31 Jan -> 28 Feb -> 31 Mar.
     */
    fun next(currentMillis: Long, frequency: String?, zone: ZoneId, anchorDay: Int? = null): Long {
        val zdt = Instant.ofEpochMilli(currentMillis).atZone(zone)
        val next = when (frequency?.uppercase()) {
            "DAILY" -> zdt.plusDays(1)
            "WEEKLY" -> zdt.plusWeeks(1)
            else -> {
                val firstOfNext = zdt.toLocalDate().withDayOfMonth(1).plusMonths(1)
                val day = (anchorDay ?: zdt.dayOfMonth).coerceIn(1, firstOfNext.lengthOfMonth())
                firstOfNext.withDayOfMonth(day).atTime(zdt.toLocalTime()).atZone(zone)
            }
        }
        return next.toInstant().toEpochMilli()
    }
}
