package com.example

import com.example.data.model.TransactionType
import com.example.voice.VoiceTransactionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTransactionParserTest {

    @Test
    fun testExpenseCoffeeVoiceParse() {
        val result = VoiceTransactionParser.parse("Beli kopi susu 25 ribu")
        assertEquals(25000.0, result.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Makanan & Minuman", result.category)
        assertTrue(result.title.contains("Kopi", ignoreCase = true))
    }

    @Test
    fun testIncomeSalaryVoiceParse() {
        val result = VoiceTransactionParser.parse("Gaji bulanan 8.5 juta via transfer bank")
        assertEquals(8500000.0, result.amount, 0.01)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals("Gaji & Upah", result.category)
        assertEquals("Transfer Bank", result.paymentMethod)
    }

    @Test
    fun testExpenseBillsVoiceParse() {
        val result = VoiceTransactionParser.parse("Bayar listrik pln 250 ribu")
        assertEquals(250000.0, result.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Tagihan & Utilitas", result.category)
    }

    @Test
    fun testExpenseTransportGopayParse() {
        val result = VoiceTransactionParser.parse("Isi bensin motor 35rb pakai gopay")
        assertEquals(35000.0, result.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Transportasi", result.category)
        assertEquals("E-Wallet (GoPay/OVO/DANA)", result.paymentMethod)
    }
}
