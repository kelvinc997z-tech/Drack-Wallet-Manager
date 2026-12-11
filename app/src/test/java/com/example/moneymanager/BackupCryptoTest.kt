package com.example.moneymanager

import org.junit.Assert.*
import org.junit.Test

class BackupCryptoTest {
    private val json = """{"app":"DRACK_WALLET","schema_version":2,"transactions":[]}""".toByteArray()
    // Iterasi rendah supaya tes cepat; format sama dengan produksi
    private fun enc(pw: String = "kata-sandi-aman") = BackupCrypto.encrypt(json, pw.toCharArray(), iterations = 1_000)

    @Test fun roundTrip() {
        val e = enc()
        assertTrue(BackupCrypto.isEncrypted(e))
        assertFalse(String(e).contains("DRACK_WALLET"))
        assertArrayEquals(json, BackupCrypto.decrypt(e, "kata-sandi-aman".toCharArray()))
    }

    @Test fun plainJsonIsNotEncrypted() {
        assertFalse(BackupCrypto.isEncrypted(json))
        assertFalse(BackupCrypto.isEncrypted(ByteArray(0)))
    }

    @Test fun wrongPassword() {
        assertThrows(BackupCrypto.WrongPasswordException::class.java) { BackupCrypto.decrypt(enc(), "salah-banget".toCharArray()) }
    }

    @Test fun tamperedCiphertextOrHeader() {
        val body = enc().also { it[it.size - 3] = (it[it.size - 3].toInt() xor 1).toByte() }
        assertThrows(BackupCrypto.WrongPasswordException::class.java) { BackupCrypto.decrypt(body, "kata-sandi-aman".toCharArray()) }
        val hdr = enc().also { it[12] = (it[12].toInt() xor 1).toByte() } // salt
        assertThrows(BackupCrypto.WrongPasswordException::class.java) { BackupCrypto.decrypt(hdr, "kata-sandi-aman".toCharArray()) }
    }

    @Test fun truncatedAndUnknownVersion() {
        assertThrows(BackupCrypto.UnsupportedFormatException::class.java) { BackupCrypto.decrypt(enc().copyOf(20), "x".toCharArray()) }
        val v = enc().also { it[8] = 99 }
        assertThrows(BackupCrypto.UnsupportedFormatException::class.java) { BackupCrypto.decrypt(v, "kata-sandi-aman".toCharArray()) }
    }

    @Test fun uniqueSaltAndIv() {
        assertFalse(enc().contentEquals(enc()))
    }
}
