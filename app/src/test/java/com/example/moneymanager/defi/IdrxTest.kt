package com.example.moneymanager.defi

import androidx.test.core.app.ApplicationProvider
import java.math.BigInteger
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.web3j.crypto.ECKeyPair
import org.web3j.crypto.SignedRawTransaction
import org.web3j.crypto.TransactionDecoder
import org.web3j.utils.Numeric

@RunWith(RobolectricTestRunner::class)
class IdrxTest {
    private val recipient = "0x"+"a".repeat(40)

    @Test fun contractsAndPrecisionAreNetworkSpecific() {
        assertNull(Idrx.on(1L))
        assertNull(Idrx.on(null))
        for (chain in listOf(56L,137L)) {
            val token = requireNotNull(Idrx.on(chain))
            assertEquals("0x649a2DA7B28E0D54c13D5eFf95d3A660652742cC".lowercase(),token.contract)
            assertEquals(BigInteger.valueOf(12500),token.parse("12500"))
            assertNull(token.parse("12.5"))
            assertNull(token.parse("12,50"))
        }
        val base = requireNotNull(Idrx.on(8453L))
        assertEquals("0x18Bc5bcC660cf2B9cE3cd51a404aFe1a0cBD3C22".lowercase(),base.contract)
        assertEquals(BigInteger.valueOf(1250),base.parse("12,50"))
        assertEquals(BigInteger.ONE,base.parse("0.01"))
        for (bad in listOf("0","-2","1e5","0.001","1.500","1,000.00")) assertNull(base.parse(bad))
        for (token in Idrx.values()) assertTrue(runCatching { Idrx.transfer(token.contract,BigInteger.ONE) }.isFailure)
        assertTrue(runCatching { Idrx.transfer(recipient,BigInteger.ZERO) }.isFailure)
    }

    @Test fun signedTokenTransfersHaveNoNativeValueAndPreserveOrder() {
        val key = ECKeyPair.create(BigInteger.ONE)
        val gas = EvmWallet.GasQuote(BigInteger.valueOf(96000),false,BigInteger.TEN,BigInteger.TEN)
        for (token in Idrx.values()) {
            val raw = token.sign(key,EvmWallet.addressOf(key),BigInteger.ZERO,recipient,BigInteger.TEN,gas)
            val signed = TransactionDecoder.decode(raw) as SignedRawTransaction
            assertEquals(token.contract,signed.to.lowercase())
            assertEquals(BigInteger.ZERO,signed.value)
            assertEquals("a9059cbb"+"0".repeat(24)+"a".repeat(40)+"a".padStart(64,'0'),Numeric.cleanHexPrefix(signed.data))
            assertTrue(signed.chainId == token.chainId)
        }
    }

    @Test fun historyKeepsTokenSeparateFromGasAsset() {
        val store = DefiStore(ApplicationProvider.getApplicationContext(),"idrx-test")
        val item = DefiStore.SentTx("test",137L,recipient,BigInteger.ONE,1L,"pending",true)
        store.add(item)
        store.setStatus(item.hash,"success")
        assertEquals("IDRX",store.history().first().symbolOverride)
        assertEquals("polygon",store.history().first().chain?.id)
        assertNull(item.copy(idrx=false).symbolOverride)
    }
}
