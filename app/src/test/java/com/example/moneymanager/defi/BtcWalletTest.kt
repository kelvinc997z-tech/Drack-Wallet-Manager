package com.example.moneymanager.defi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Vektor BIP84 resmi (seed "abandon … about"). */
class BtcWalletTest {
    private val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    @Test fun bip84Vectors() {
        assertEquals("bc1qcr8te4kr609gcawutmrza0j4xv80jy8z306fyu", BtcWallet.address(phrase, 0))
    }

    @Test fun bip173Validation() {
        assertNull(BtcWallet.checkAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4"))
        assertNotNull(BtcWallet.checkAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t5"))
        assertNotNull(BtcWallet.checkAddress("bc1qW508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4")) // huruf campur
        assertNotNull(BtcWallet.checkAddress("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")) // legacy belum didukung
    }

    @Test fun amountParsing() {
        assertEquals(150_000_000L, BtcWallet.parseAmount("1,5"))
        assertNull(BtcWallet.parseAmount("0.123456789"))
        assertEquals("0,00012345", BtcWallet.format(12_345))
    }
}

class TronWalletTest {
    @Test fun addressFromKnownEthAddress() {
        // Kunci privat 1: 0x7E5F4552091A69125d5DfCb7b8C2659029395Bdf → TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC (TronLink)
        val b = org.web3j.utils.Numeric.hexStringToByteArray("7E5F4552091A69125d5DfCb7b8C2659029395Bdf")
        assertEquals("TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC", TronWallet.encode(b))
        assertEquals(null, TronWallet.checkAddress("TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"))
        assertNotNull(TronWallet.checkAddress("TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HD"))
    }
    @Test fun derivesValidAddress() {
        val a = TronWallet.address("abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about", 0)
        assertEquals(null, TronWallet.checkAddress(a))
    }
}
