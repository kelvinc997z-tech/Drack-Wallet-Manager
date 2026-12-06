package com.example.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatKeyExchangeTest {
    private val cid = "couple-1"
    private val code = "ABCD-EFGH-JKLM-NPQR-STUV"
    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val a = ChatKeyExchange.KeyPair(hex("0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20"), ByteArray(0)).let { ChatKeyExchange.KeyPair(it.d, ChatKeyExchange.pubOf(it.d)) }
    private val b = ChatKeyExchange.KeyPair(hex("2021222324252627282930313233343536373839404142434445464748494a4b"), ByteArray(0)).let { ChatKeyExchange.KeyPair(it.d, ChatKeyExchange.pubOf(it.d)) }

    /** Vektor tetap yang sama dengan web/src/data/chatKeyExchange.test.ts (dihitung dengan pustaka lain). */
    @Test fun matchesSharedVector() {
        assertEquals("BFFcPW6545a5BNP-yn9U_c0MwemXvzddylFa0KbDtANfRTa-OlDzGPv5pUdZAqIhUCvvDVfgjFOyzApW8X2fk1Q", ChatKeyExchange.encodePub(a.pub))
        assertEquals("BImp44Mb7cszXJwflw375fOcHIU67WV-QtTGDXNhQISGFhj_zXRs-O8wp7LsdajHktyJr9X9ps1ifz3CBjvq0W4", ChatKeyExchange.encodePub(b.pub))
        val env = ChatKeyExchange.wrap(a, b.pub, cid, code, iv = ByteArray(12) { (it + 1).toByte() })
        assertEquals("w1.AQIDBAUGBwgJCgsMNE8uQOQLBTYurzY1OWd1pNt0h8baFUX3eN91ZANPotU51aeV", env)
        assertEquals(code, ChatKeyExchange.unwrap(b, a.pub, cid, env))
    }

    @Test fun wrongRecipientOrCoupleCannotOpen() {
        val env = ChatKeyExchange.wrap(a, b.pub, cid, code)
        val c = ChatKeyExchange.newKeyPair()
        assertNull(ChatKeyExchange.unwrap(c, a.pub, cid, env))
        assertNull(ChatKeyExchange.unwrap(b, a.pub, "couple-2", env))
        assertNull(ChatKeyExchange.unwrap(b, a.pub, cid, "w1.AAAA"))
        assertNull(ChatKeyExchange.unwrap(b, a.pub, cid, "e1.x.y"))
    }

    @Test fun pubValidationAndFreshPairs() {
        assertNotNull(ChatKeyExchange.decodePub(ChatKeyExchange.encodePub(a.pub)))
        assertNull(ChatKeyExchange.decodePub("AAAA"))
        val bad = a.pub.copyOf().also { it[10] = (it[10] + 1).toByte() }
        assertNull(ChatKeyExchange.decodePub(ChatKeyExchange.encodePub(bad)))
        val k1 = ChatKeyExchange.newKeyPair(); val k2 = ChatKeyExchange.newKeyPair()
        assertTrue(k1.pub.size == 65 && !k1.pub.contentEquals(k2.pub))
        assertArrayEquals(k1.pub, ChatKeyExchange.pubOf(k1.d))
    }

    @Test fun safetyCodeIsStable() {
        assertEquals("2D38 B4B1", ChatKeyExchange.safetyCode(code))
        assertEquals("", ChatKeyExchange.safetyCode("salah"))
    }
}
