package com.example.moneymanager

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ReplaceDateTest {
    private lateinit var old: TimeZone

    @Before fun setZone() { old = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta")) }
    @After fun restoreZone() { TimeZone.setDefault(old) }

    @Test fun pickedDateKeepsTimeOfDayInLocalZone() {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.of(2026, 12, 25, 3, 15).atZone(zone).toInstant().toEpochMilli()
        val out = replaceDate(now, LocalDate.of(2026, 12, 25))
        assertEquals(now, out)
        val back = replaceDate(now, LocalDate.of(2026, 12, 20))
        assertEquals(LocalDateTime.of(2026, 12, 20, 3, 15), java.time.Instant.ofEpochMilli(back).atZone(zone).toLocalDateTime())
    }
}
