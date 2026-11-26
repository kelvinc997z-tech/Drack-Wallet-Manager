package com.example.moneymanager

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** Mata uang tampilan: format, pembulatan, kurs hilang → rupiah; Long.rp() mengikuti pilihan, idr() selalu rupiah. */
class MoneyTest {
    @After fun reset() { DisplayCurrency.code = "IDR"; DisplayCurrency.rate = null }

    @Test fun format() {
        assertEquals("Rp 1.250.000", Money.format(1_250_000, "IDR", 16_300.0))
        assertEquals("US$ 61,35", Money.format(1_000_000, "USD", 16_300.0)) // 61,349… → 61,35
        assertEquals("-US$ 61,35", Money.format(-1_000_000, "USD", 16_300.0))
        assertEquals("¥ 9.488", Money.format(1_000_000, "JPY", 105.4)) // tanpa desimal
        assertEquals("€ 0,00", Money.format(10, "EUR", 18_000.0))
        assertEquals("Rp 1.000.000", Money.format(1_000_000, "SGD", null)) // kurs hilang → rupiah
        assertEquals("Rp 1.000.000", Money.format(1_000_000, "SGD", 0.0))
        assertEquals("RM 285,71", Money.format(1_000_000, "MYR", 3_500.0))
    }

    @Test fun centralFormatter() {
        assertEquals("Rp 50.000", 50_000L.rp())
        DisplayCurrency.code = "USD"; DisplayCurrency.rate = 16_000.0
        assertEquals("US$ 3,13", 50_000L.rp())
        assertEquals("Rp 50.000", 50_000L.idr())
    }
}
