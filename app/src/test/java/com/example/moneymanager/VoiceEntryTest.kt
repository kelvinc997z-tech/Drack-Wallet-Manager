package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceEntryTest {
    private val expense = listOf("Makanan & Minuman", "Kebutuhan Rumah Tangga", "Tagihan", "Transportasi", "Kesehatan", "Hiburan", "Lainnya")
    private val income = listOf("Gaji", "Bonus", "Usaha", "Lainnya")

    @Test fun expenseDraft() {
        val d = parseVoiceDraft("beli kopi 25 ribu")
        assertEquals(25_000L, d.amount)
        assertFalse(d.income)
        assertEquals("Makanan & Minuman", matchVoiceCategory(d.category, expense) { it })
    }

    @Test fun incomeDraft() {
        val d = parseVoiceDraft("gaji bulanan 8,5 juta")
        assertEquals(8_500_000L, d.amount)
        assertTrue(d.income)
        assertEquals("Gaji", matchVoiceCategory(d.category, income) { it })
    }

    @Test fun missingAmountDoesNotOverwrite() {
        assertEquals(0L, parseVoiceDraft("beli bensin").amount)
    }

    @Test fun unknownCategoryKeepsChoice() {
        assertNull(matchVoiceCategory("Pendidikan", expense) { it })
        assertNull(matchVoiceCategory("Lainnya", expense) { it })
    }

    @Test fun matchesPersonalCategoryNames() {
        val personal = listOf("Makan", "Transport", "Belanja", "Tagihan", "Hiburan", "Kesehatan")
        assertEquals("Transport", matchVoiceCategory("Transportasi", personal) { it })
        assertEquals("Makan", matchVoiceCategory("Makanan & Minuman", personal) { it })
    }
}
