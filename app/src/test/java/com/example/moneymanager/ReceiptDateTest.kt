package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptDateTest {
    private val now = java.time.LocalDate.of(2026, 12, 9).atTime(19, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    @Test fun acceptsRecentDate() { assertNotNull(receiptDateMillis("2026-12-07", now)); assertNotNull(receiptDateMillis("2026-12-09", now)) }
    @Test fun rejectsFutureOldOrBroken() {
        assertNull(receiptDateMillis("2026-12-20", now))   // masa depan
        assertNull(receiptDateMillis("2023-12-07", now))   // tahun keliru → transaksi akan jatuh ke bulan lain
        assertNull(receiptDateMillis("2026-10-01", now))   // > 31 hari
        assertNull(receiptDateMillis("", now)); assertNull(receiptDateMillis("bukan-tanggal", now))
        assertEquals(null, receiptDateMillis("2026-02-30", now))
    }
}
