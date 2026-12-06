package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatCryptoTest {
    private val code = "ABCD-EFGH-JKLM-NPQR-STUV"
    private val cid = "couple-123"

    @Test fun codeShapeAndNormalize() {
        val c = ChatCrypto.newCode()
        assertTrue(Regex("^([A-HJ-NP-Z2-9]{4}-){4}[A-HJ-NP-Z2-9]{4}$").matches(c))
        assertEquals(c.replace("-", ""), ChatCrypto.normalize(c.lowercase().replace("-", " ")))
        assertNull(ChatCrypto.normalize("ABCD-EFGH"))
        assertNull(ChatCrypto.normalize("0000-0000-0000-0000-0000"))
    }

    @Test fun roundTripAndLocked() {
        val k = ChatCrypto.deriveKey(code, cid)
        val body = ChatCrypto.seal(k, cid, ChatCrypto.Payload("sticker", "cinta"))
        assertFalse(body.contains("cinta"))
        assertEquals(ChatCrypto.Opened.Ok(ChatCrypto.Payload("sticker", "cinta")), ChatCrypto.open(k, cid, body))
        assertTrue(ChatCrypto.open(ChatCrypto.deriveKey(ChatCrypto.newCode(), cid), cid, body) is ChatCrypto.Opened.Locked)
        assertTrue(ChatCrypto.open(k, "couple-lain", body) is ChatCrypto.Opened.Locked)
        assertTrue(ChatCrypto.open(null, cid, body) is ChatCrypto.Opened.Locked)
        assertEquals(ChatCrypto.Opened.Plain("pesan lama"), ChatCrypto.open(k, cid, "pesan lama"))
    }

    /** Vektor yang sama dengan chatCrypto.test.ts: web dan Android harus saling membaca. */
    @Test fun readsAndWritesWebVector() {
        val vector = "e1.5d411347.AAAAAAAAAAAAAAAAWXNIxJoH5UWhN21ITZkIJ9EJlVuIRsY_J7a_82dw-xSJhW-ELMRQB8rHq4y0Uw"
        val k = ChatCrypto.deriveKey(code, cid)
        assertEquals(ChatCrypto.Opened.Ok(ChatCrypto.Payload("text", "Halo sayang")), ChatCrypto.open(k, cid, vector))
        assertEquals(vector, ChatCrypto.seal(k, cid, ChatCrypto.Payload("text", "Halo sayang"), ByteArray(12)))
        assertNotNull(k.id)
    }
}
