package com.example.moneymanager.defi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Vektor acuan dihasilkan dengan xrpl.js 4 (Wallet.sign) + BIP32 m/44'/144'/{akun}'/0/0. */
class XrplWalletTest {
    private val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    @Test fun addressesMatchReference() {
        assertEquals("rHsMGQEkVNJmpGWs8XUBoTBiAAbwxZN5v3", XrplWallet.address(phrase, 0))
        assertEquals("rNAB7uPziNwZAkdzyeo6xRA9pKTsJxZ6td", XrplWallet.address(phrase, 1))
    }

    @Test fun signedPaymentMatchesXrplJs() {
        val s = XrplWallet.signPayment(phrase, 0, "rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYe", 12_500_000, 12, 7, 99_000_123, 42)
        assertEquals("120000228000000024000000072E0000002A201B05E69F3B614000000000BEBC2068400000000000000C7321031D68BC1A142E6766B2BDFB006CCFE135EF2E0E2E94ABB5CF5C9AB6104776FBAE74463044022031E5FC41AD5AE6E1948CF77A1547892A0E98F0A7D6481026D7421BBAE1192CD2022039CA93198C4CD2628CE7A91481D62AFA029D1B2CBC2B626C7CA52C2759EB38328114AFF3C2E33458B30714CA16FFEE19952DD35C17C88314F667B0CA50CC7709A220B0561B85E53A48461FA8", s.blobHex)
        assertEquals("B184D830C8179249B4F2AD535D1875A30C07BA13C2249476578CDB78377ECE02", s.hash)
    }

    @Test fun signedPaymentWithoutTagMatchesXrplJs() {
        val s = XrplWallet.signPayment(phrase, 0, "rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYe", 12_500_000, 12, 7, 99_000_123, null)
        assertEquals("6D141680831B095907462B9639E0C3CB1C1C1FABCE150A47C65434BF44B593FD", s.hash)
    }

    @Test fun addressValidation() {
        assertNull(XrplWallet.checkAddress("rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYe"))
        assertNotNull(XrplWallet.checkAddress("rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYf")) // checksum salah
        assertNotNull(XrplWallet.checkAddress("XVLhHMPHU98es4dbozjVtdWzVrDjtV18pX8yuPT7y4xaEHi"))
        assertNotNull(XrplWallet.checkAddress("0x1234"))
    }

    @Test fun amountParsing() {
        assertEquals(12_500_000L, XrplWallet.parseAmount("12,5"))
        assertEquals(1L, XrplWallet.parseAmount("0.000001"))
        assertNull(XrplWallet.parseAmount("0.0000001"))
        assertNull(XrplWallet.parseAmount("-1"))
    }
}
