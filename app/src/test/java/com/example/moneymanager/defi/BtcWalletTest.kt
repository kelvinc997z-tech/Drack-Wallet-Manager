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

/** Vektor BIP143 (P2WPKH asli): sighash input ke-2 harus c37af311…cb670. */
class BtcSigningTest {
    private fun unhex(h: String) = ByteArray(h.length / 2) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @Test fun bip143Sighash() {
        val txids = listOf(
            unhex("fff7f7881a8099afa6940d42d1e7f6362bec38171ea3edf433541db4e4ad969f"),
            unhex("ef51e1b804cc89d182d279655c3aa89e815b1b309fe287d9b2b55d57b90ec68a")
        )
        val outs = unhex("202cb206000000001976a9148280b37df378db99f66f85c95a783a76ac7a6d5988ac9093510d000000001976a9143bde42dbee7e4dbe6a21b2d50ce2f0167faa815988ac")
        val h = BtcWallet.sighash(1, txids, listOf(0, 1), listOf(0xffffffeeL, 0xffffffffL), outs, 1,
            unhex("1d0f172a0ecb48aee1be1f2687d2963ae33f71a1"), 600_000_000, 0x11)
        assertEquals("c37af31116d1b27caf68aae9e3ac82f1477929014d5b917657d0eb49478cb670", hex(h))
    }

    @Test fun planAndSignProducesVerifiableTx() {
        val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
        val me = BtcWallet.address(phrase, 0)
        val utxos = listOf(BtcWallet.Utxo("a".repeat(64), 0, 50_000), BtcWallet.Utxo("b".repeat(64), 1, 30_000))
        val plan = BtcWallet.plan(utxos, 40_000, false, 10.0).getOrThrow()
        assertEquals(40_000L, plan.amount)
        assertEquals(50_000L + 0 - 40_000 - plan.fee, plan.change) // satu input cukup
        val s = BtcWallet.sign(phrase, 0, plan, "bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4", me)
        assertEquals(64, s.txid.length)
        assertEquals(plan.inputs.sumOf { it.value }, plan.amount + plan.change + plan.fee)
        // marker & flag segwit
        assertEquals("020000000001", s.rawHex.take(12))
    }

    @Test fun maxSendAndInsufficient() {
        val u = listOf(BtcWallet.Utxo("a".repeat(64), 0, 10_000))
        val m = BtcWallet.plan(u, 0, true, 10.0).getOrThrow()
        assertEquals(0L, m.change); assertEquals(10_000L, m.amount + m.fee)
        assertEquals(true, BtcWallet.plan(u, 20_000, false, 10.0).isFailure)
        assertEquals(true, BtcWallet.plan(u, 100, false, 10.0).isFailure) // di bawah dust
    }
}

class TronSigningTest {
    private val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    private fun v(x: Long): ByteArray { val o = java.io.ByteArrayOutputStream(); var n = x; while (n >= 0x80) { o.write(((n and 0x7f) or 0x80).toInt()); n = n ushr 7 }; o.write(n.toInt()); return o.toByteArray() }
    private fun ld(num: Int, b: ByteArray) = byteArrayOf(((num shl 3) or 2).toByte()) + v(b.size.toLong()) + b
    private fun vi(num: Int, x: Long) = byteArrayOf((num shl 3).toByte()) + v(x)
    private fun h(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun id(raw: ByteArray) = h(java.security.MessageDigest.getInstance("SHA-256").digest(raw))

    /** raw_data TransferContract persis seperti yang dibuat node: field 1,4,8,11,14. */
    private fun transfer(from: String, to: String, sun: Long, type: Long = 1, extraInValue: ByteArray = ByteArray(0), url: String = "type.googleapis.com/protocol.TransferContract"): ByteArray {
        val value = ld(1, byteArrayOf(0x41) + TronWallet.decode(from)!!) + ld(2, byteArrayOf(0x41) + TronWallet.decode(to)!!) + vi(3, sun) + extraInValue
        val contract = vi(1, type) + ld(2, ld(1, url.toByteArray()) + ld(2, value))
        return ld(1, byteArrayOf(0x11, 0x22)) + ld(4, ByteArray(8) { 1 }) + vi(8, 1_700_000_060_000) + ld(11, contract) + vi(14, 1_700_000_000_000)
    }

    private val me get() = TronWallet.address(phrase, 0)
    private val dest = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
    private val attacker = "TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7"

    @Test fun verifyAcceptsExactTransfer() {
        val raw = transfer(me, dest, 1_500_000)
        assertNull(TronWallet.verifyTransfer(h(raw), id(raw), me, dest, 1_500_000))
    }

    @Test fun verifyRejectsTampering() {
        val ok = transfer(me, dest, 1_500_000)
        assertNotNull(TronWallet.verifyTransfer(h(ok), id(ok), me, dest, 9_500_000))                // nominal beda
        assertNotNull(TronWallet.verifyTransfer(h(ok), id(ok), me, attacker, 1_500_000))            // penerima beda
        assertNotNull(TronWallet.verifyTransfer(h(ok), "00".repeat(32), me, dest, 1_500_000))       // txID palsu
        val toAttacker = transfer(me, attacker, 1_500_000)
        assertNotNull(TronWallet.verifyTransfer(h(toAttacker), id(toAttacker), me, dest, 1_500_000))
    }

    @Test fun verifyRejectsSmuggledPatternsAndOtherContracts() {
        // Penerima asli diselipkan di memo (field 10 'data'), transfer sebenarnya ke penyerang
        val memo = ld(10, byteArrayOf(0x12, 0x15, 0x41) + TronWallet.decode(dest)!! + vi(3, 1_500_000))
        val smuggled = transfer(me, attacker, 99_000_000_000L) + memo
        assertNotNull(TronWallet.verifyTransfer(h(smuggled), id(smuggled), me, dest, 1_500_000))
        // Transfer benar + data tambahan
        val withData = transfer(me, dest, 1_500_000) + ld(10, "x".toByteArray())
        assertNotNull(TronWallet.verifyTransfer(h(withData), id(withData), me, dest, 1_500_000))
        // Jenis kontrak lain (46 = AccountPermissionUpdate) dengan owner_address yang sama
        val perm = transfer(me, dest, 1_500_000, type = 46, url = "type.googleapis.com/protocol.AccountPermissionUpdateContract")
        assertNotNull(TronWallet.verifyTransfer(h(perm), id(perm), me, dest, 1_500_000))
        // Field tambahan di dalam TransferContract
        val extra = transfer(me, dest, 1_500_000, extraInValue = ld(4, byteArrayOf(1)))
        assertNotNull(TronWallet.verifyTransfer(h(extra), id(extra), me, dest, 1_500_000))
        // Kontrak ganda
        val dual = transfer(me, dest, 1_500_000) + ld(11, ByteArray(0))
        assertNotNull(TronWallet.verifyTransfer(h(dual), id(dual), me, dest, 1_500_000))
    }

    @Test fun signatureRecoversToOwnAddress() {
        val me = TronWallet.address(phrase, 0)
        val id = "ab".repeat(32)
        val sig = TronWallet.sign(phrase, 0, id)
        assertEquals(130, sig.length)
        val b = org.web3j.utils.Numeric.hexStringToByteArray(sig)
        val data = org.web3j.crypto.Sign.SignatureData((b[64] + 27).toByte(), b.copyOfRange(0, 32), b.copyOfRange(32, 64))
        val pub = org.web3j.crypto.Sign.recoverFromSignature((b[64].toInt()), org.web3j.crypto.ECDSASignature(java.math.BigInteger(1, b.copyOfRange(0, 32)), java.math.BigInteger(1, b.copyOfRange(32, 64))), org.web3j.utils.Numeric.hexStringToByteArray(id))
        assertEquals(me, TronWallet.encode(org.web3j.utils.Numeric.hexStringToByteArray(org.web3j.crypto.Keys.getAddress(pub))))
        assertNotNull(data)
    }
}

class FeeBoundsTest {
    @org.junit.Test fun btcRejectsAbsurdFeeRate() {
        val u = listOf(BtcWallet.Utxo("00".repeat(32), 0, 1_000_000))
        org.junit.Assert.assertTrue(BtcWallet.plan(u, 10_000, false, 100_000.0).isFailure)
        org.junit.Assert.assertTrue(BtcWallet.plan(u, 10_000, false, Double.NaN).isFailure)
        org.junit.Assert.assertTrue(BtcWallet.plan(u, 10_000, false, 0.0).isFailure)
        org.junit.Assert.assertTrue(BtcWallet.plan(u, 10_000, false, 10.0).isSuccess)
    }
    @org.junit.Test fun evmFeeCapsAreSane() {
        org.junit.Assert.assertTrue(EvmRpc.MAX_FEE_PER_GAS >= java.math.BigInteger.valueOf(1_000_000_000_000L))
        org.junit.Assert.assertTrue(EvmRpc.MAX_GAS_LIMIT >= java.math.BigInteger.valueOf(500_000))
    }
}

class Trc20SigningTest {
    private val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
    private fun v(x: Long): ByteArray { val o = java.io.ByteArrayOutputStream(); var n = x; while (n >= 0x80) { o.write(((n and 0x7f) or 0x80).toInt()); n = n ushr 7 }; o.write(n.toInt()); return o.toByteArray() }
    private fun ld(num: Int, b: ByteArray) = v(((num shl 3) or 2).toLong()) + v(b.size.toLong()) + b
    private fun vi(num: Int, x: Long) = v((num shl 3).toLong()) + v(x)
    private fun h(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun id(raw: ByteArray) = h(java.security.MessageDigest.getInstance("SHA-256").digest(raw))
    private fun unhex(s: String) = org.web3j.utils.Numeric.hexStringToByteArray(s)

    private val me get() = TronWallet.address(phrase, 0)
    private val dest = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
    private val attacker = "TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7"
    private val usdt = TronWallet.USDT_CONTRACT
    private val amt = java.math.BigInteger.valueOf(12_500_000) // 12,5 USDT
    private val fee = 40_000_000L

    private fun call(
        from: String = me, contract: String = usdt, to: String = dest, amount: java.math.BigInteger = amt,
        feeLimit: Long = fee, type: Long = 31, extraInValue: ByteArray = ByteArray(0),
        data: ByteArray = unhex("a9059cbb" + TronWallet.trc20Param(to, amount)!!)
    ): ByteArray {
        val value = ld(1, byteArrayOf(0x41) + TronWallet.decode(from)!!) + ld(2, byteArrayOf(0x41) + TronWallet.decode(contract)!!) + ld(4, data) + extraInValue
        val c = vi(1, type) + ld(2, ld(1, "type.googleapis.com/protocol.TriggerSmartContract".toByteArray()) + ld(2, value))
        return ld(1, byteArrayOf(0x11, 0x22)) + ld(4, ByteArray(8) { 1 }) + vi(8, 1_700_000_060_000) + ld(11, c) + vi(14, 1_700_000_000_000) + vi(18, feeLimit)
    }
    private fun check(raw: ByteArray, to: String = dest, amount: java.math.BigInteger = amt, contract: String = usdt, maxFee: Long = fee) =
        TronWallet.verifyTrc20Transfer(h(raw), id(raw), me, contract, to, amount, maxFee)

    @Test fun paramEncoding() {
        val p = TronWallet.trc20Param(dest, amt)!!
        assertEquals(128, p.length)
        assertEquals("0".repeat(24), p.take(24))
        assertEquals("%064x".format(12_500_000L), p.drop(64))
        assertNull(TronWallet.trc20Param("bukan-alamat", amt))
        assertNull(TronWallet.trc20Param(dest, java.math.BigInteger.ZERO))
    }

    @Test fun parseTokenAmount() {
        assertEquals(java.math.BigInteger.valueOf(12_500_000), TronWallet.parseToken("12,5"))
        assertEquals(java.math.BigInteger.valueOf(1), TronWallet.parseToken("0.000001"))
        assertNull(TronWallet.parseToken("0.0000001"))
        assertNull(TronWallet.parseToken("0")); assertNull(TronWallet.parseToken("abc"))
    }

    @Test fun acceptsExactTransfer() { assertNull(check(call())) }

    @Test fun rejectsTampering() {
        assertNotNull(check(call(), to = attacker))                                         // penerima diminta beda
        assertNotNull(check(call(to = attacker)))                                           // server mengganti penerima
        assertNotNull(check(call(amount = java.math.BigInteger.valueOf(99_000_000))))       // server mengganti nominal
        assertNotNull(check(call(contract = "TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7")))         // kontrak palsu
        assertNotNull(check(call(), amount = java.math.BigInteger.valueOf(1)))
        assertNotNull(TronWallet.verifyTrc20Transfer(h(call()), "00".repeat(32), me, usdt, dest, amt, fee)) // txID palsu
    }

    @Test fun rejectsBadFeeLimit() {
        assertNotNull(check(call(feeLimit = fee + 1)))        // di atas yang disetujui
        assertNotNull(check(call(feeLimit = 0)))
        val noFee = call().dropLast(vi(18, fee).size).toByteArray()
        assertNotNull(check(noFee))                           // tanpa fee_limit
    }

    @Test fun rejectsSmuggling() {
        assertNotNull(check(call(extraInValue = vi(3, 1_000_000))))                            // call_value
        assertNotNull(check(call(extraInValue = ld(7, byteArrayOf(1)))))                       // field asing
        assertNotNull(check(call(data = unhex("095ea7b3" + TronWallet.trc20Param(attacker, amt)!!)))) // approve, bukan transfer
        assertNotNull(check(call(data = unhex("a9059cbb" + TronWallet.trc20Param(dest, amt)!! + "00"))))  // data kelebihan
        assertNotNull(check(call(type = 1)))                                                   // jenis kontrak lain
        assertNotNull(check(call() + ld(10, "x".toByteArray())))                               // memo
        assertNotNull(check(call() + ld(11, ByteArray(0))))                                    // kontrak ganda
    }

    @Test fun signedTxHexIsRawPlusSignature() {
        val raw = call(); val sig = TronWallet.sign(phrase, 0, id(raw))
        val hex = TronWallet.signedTxHex(h(raw), sig)
        assertEquals("0a", hex.take(2))
        assertEquals(true, hex.contains(h(raw)))
        assertEquals(true, hex.endsWith("1241$sig"))
    }
}
