package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptDateTest {
    private val now = java.time.LocalDate.of(2026, 12, 9).atTime(19, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    @Test fun keepsCurrentTimeOfDay() {
        val t = receiptDateMillis("2026-12-09", now)!!
        assertEquals(now, t)                                   // hari ini → persis jam sekarang, bukan 12:00
        val y = java.time.Instant.ofEpochMilli(receiptDateMillis("2026-12-07", now)!!).atZone(java.time.ZoneId.systemDefault())
        assertEquals(19, y.hour); assertEquals(7, y.dayOfMonth)
    }
    @Test fun acceptsRecentDate() { assertNotNull(receiptDateMillis("2026-12-07", now)); assertNotNull(receiptDateMillis("2026-12-09", now)) }
    @Test fun rejectsFutureOldOrBroken() {
        assertNull(receiptDateMillis("2026-12-20", now))   // masa depan
        assertNull(receiptDateMillis("2023-12-07", now))   // tahun keliru → transaksi akan jatuh ke bulan lain
        assertNull(receiptDateMillis("2026-10-01", now))   // > 31 hari
        assertNull(receiptDateMillis("", now)); assertNull(receiptDateMillis("bukan-tanggal", now))
        assertEquals(null, receiptDateMillis("2026-02-30", now))
    }
}

class ReceiptCategoryTest {
    private val cats = listOf("Makan", "Transport", "Belanja", "Hutang", "Motor", "Pribadi", "Lain-lain")
    private fun m(c: String, hint: String = "") = matchReceiptCategory(c, cats, { it }, hint)
    @org.junit.Test fun workerCategoriesMapToOwn() {
        org.junit.Assert.assertEquals("Makan", m("Makanan & Minuman"))
        org.junit.Assert.assertEquals("Belanja", m("Kebutuhan Rumah Tangga"))
        org.junit.Assert.assertEquals("Transport", m("Transportasi"))
    }
    @org.junit.Test fun hintFindsOwnCategoryName() = org.junit.Assert.assertEquals("Motor", m("Lainnya", "Bengkel Motor Jaya Oli"))
    @org.junit.Test fun fallsBackToLain() = org.junit.Assert.assertEquals("Lain-lain", m("Lainnya", "Toko Abc"))
    @org.junit.Test fun noMatchIsNull() = org.junit.Assert.assertNull(matchReceiptCategory("Tagihan", listOf("Makan"), { it }))
}
