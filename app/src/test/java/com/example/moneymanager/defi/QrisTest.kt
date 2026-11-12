package com.example.moneymanager.defi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrisTest {
    private fun tag(id: String, v: String) = id + "%02d".format(v.length) + v
    private fun build(amount: String?, dynamic: Boolean): String {
        val acct = tag("00", "ID.CO.QRIS.WWW") + tag("02", "ID1023123456789") + tag("03", "UMI")
        val body = tag("00", "01") + tag("01", if (dynamic) "12" else "11") + tag("26", tag("00", "ID.CO.BANKCONTOH.WWW") + tag("01", "9360001234567890")) +
            tag("51", acct) + tag("52", "5812") + tag("53", "360") + (amount?.let { tag("54", it) } ?: "") + tag("58", "ID") +
            tag("59", "WARUNG KOPI CONTOH") + tag("60", "JAKARTA") + tag("61", "12345") + "6304"
        return body + Qris.crc16(body)
    }

    @Test fun crcMatchesCcittFalseCheckValue() = assertEquals("29B1", Qris.crc16("123456789"))

    @Test fun parsesDynamicQris() {
        val r = Qris.parse(build("25000", dynamic = true)) as Qris.Result.Ok
        assertEquals("WARUNG KOPI CONTOH", r.info.merchantName)
        assertEquals("JAKARTA", r.info.city)
        assertEquals("ID1023123456789", r.info.nmid)
        assertEquals(25_000L, r.info.amount)
        assertTrue(r.info.dynamic)
        assertTrue(r.info.crcValid)
    }

    @Test fun staticQrisHasNoAmount() {
        val r = Qris.parse(build(null, dynamic = false)) as Qris.Result.Ok
        assertEquals(null, r.info.amount)
        assertFalse(r.info.dynamic)
    }

    @Test fun detectsTamperedCrc() {
        val s = build("25000", dynamic = true).replace("25000", "95000")
        val r = Qris.parse(s) as Qris.Result.Ok
        assertFalse(r.info.crcValid)
    }

    @Test fun rejectsNonQris() {
        assertTrue(Qris.parse("https://contoh.id") is Qris.Result.Error)
        assertTrue(Qris.parse("rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYe") is Qris.Result.Error)
    }
}
