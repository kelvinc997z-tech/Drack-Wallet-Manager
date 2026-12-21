package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionCalculatorTest {
    @Test fun evaluatesWithPrecedenceAndRoundsTheFinalRupiah() {
        assertEquals(26L, calculatorAmount("10+8×2"))
        assertEquals(4L, calculatorAmount("20÷5×2−4"))
        assertEquals(3L, calculatorAmount("9÷4+2÷4"))
        assertEquals(3333L, calculatorAmount("10000÷3"))
    }

    @Test fun rejectsInvalidTransactionAmounts() {
        listOf("", "25+", "1÷0", "1−4", "1−1", "999999999999+1").forEach {
            assertNull(it, calculatorAmount(it))
        }
    }

    @Test fun padsAndReplacesOperatorsWithoutExceedingDigitLimit() {
        assertEquals("0", appendCalculatorKey("", "00"))
        assertEquals("3000", appendCalculatorKey("3", "000"))
        assertEquals("100+2", appendCalculatorKey("100+", "2"))
        assertEquals("100÷", appendCalculatorKey("100+", "÷"))
        assertEquals("999999999999", appendCalculatorKey("999999999999", "9"))
    }
}
