package com.example.moneymanager.defi

import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DrackPayTest {
    @Test fun qrisValidatesWalletRateAndSandboxBeforeOpening() {
        val address = "kaspa:" + "q".repeat(61)
        val id = java.util.UUID.randomUUID().toString()
        val purchase = JSONObject().put("address",address).put("units","1250000000").put("step","unsettled")
        val data = JSONObject().put("id",id).put("amount",25000).put("sandbox",true).put("status","pending").put("purchase",purchase)
        fun checkout() = KasQrisClient.checkout(data,address,25000,2000)
        assertEquals("https://pay.drackpay.online/qris#$id",checkout())
        assertEquals(33333333L,KasQrisClient.units(1500,4500))
        assertTrue(runCatching { KasQrisClient.units(1499,2000) }.isFailure)
        assertTrue(runCatching { KasQrisClient.units(10000001,2000) }.isFailure)
        purchase.put("address","other")
        assertTrue(runCatching { checkout() }.isFailure)
        purchase.put("address",address).put("units","1")
        assertTrue(runCatching { checkout() }.isFailure)
        purchase.put("units","1250000000")
        data.put("sandbox",false)
        assertTrue(runCatching { checkout() }.isFailure)
    }

    @Test fun qrisPollingStopsForFinalStates() {
        val order = KasQrisClient.Order("test", 25000L, 1250000000L, "pending", "unsettled")
        assertTrue(order.awaitingUpdate)
        assertTrue(order.copy(status = "paid", step = "review").awaitingUpdate)
        assertTrue(order.copy(status = "paid", step = "reviewed").awaitingUpdate)
        assertFalse(order.copy(status = "paid", step = "simulated").awaitingUpdate)
        for (state in listOf("expired", "failed", "cancelled", "refunded", "partially_refunded")) {
            assertFalse(order.copy(status = state).awaitingUpdate)
        }
    }

    @Test fun qrisRetryKeepsIdUntilNewOrderOrWalletChange() {
        val store = DefiStore(ApplicationProvider.getApplicationContext(),"qris-test")
        val first = store.qrisRequest("wallet-a",25000,2000)
        store.rememberQrisOrder("wallet-a", first)
        assertEquals(first, store.lastQrisOrder("wallet-a"))
        assertNull(store.lastQrisOrder("wallet-b"))
        assertEquals(first,store.qrisRequest("wallet-a",25000,2000))
        assertNotEquals(first,store.qrisRequest("wallet-b",25000,2000))
        store.resetQrisRequest("wallet-a")
        assertNotEquals(first,store.qrisRequest("wallet-a",25000,2000))
    }

    @Test fun paymentReferenceIsSignedWithExactUsdtAmount() {
        val id = "0x" + "1".repeat(64)
        val tag = "44504701" + "ab".repeat(16)
        assertEquals(id,DrackPayClient.checkoutId("https://pay.drackpay.online/checkout/v2#$id"))
        val data = JSONObject().put("id",id).put("token","USDT").put("chain","0x38").put("contract",BSC_USDT)
            .put("recipient","0x" + "a".repeat(40)).put("units","1000000000000000000").put("status","pending").put("paymentTag",tag)
        val bill = DrackUsdt.parse(id,data)
        assertEquals("1",bill.amount)
        assertEquals("0xa9059cbb" + "0".repeat(24) + "a".repeat(40) + "de0b6b3a7640000".padStart(64,'0') + tag,bill.transferData())
        assertTrue(runCatching { DrackUsdt.parse(id,data.put("paymentTag","")) }.isFailure)
    }

    @Test fun scannerPrefillsOnlySupportedDestinationsOnSelectedChain() {
        val evm = "0x" + "a".repeat(40)
        val bsc = Chains.byId("bsc")
        assertEquals(evm, SendQr.parse(evm,bsc)?.address)
        assertEquals(evm, SendQr.parse("ethereum:$evm@56?value=123",bsc)?.address)
        assertNull(SendQr.parse("ethereum:$evm@1",bsc))
        assertNull(SendQr.parse("ethereum:$evm@56/transfer?address=$evm",bsc))
        assertNull(SendQr.parse("https://example.org/$evm",bsc))
        assertNull(SendQr.parse("bitcoin:$evm",bsc))
        val btc = "bc1qcr8te4kr609gcawutmrza0j4xv80jy8z306fyu"
        assertEquals(btc,SendQr.parse("bitcoin:$btc?amount=0.5",Chains.byId("btc"))?.address)
        val trx = "TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC"
        assertEquals(trx,SendQr.parse(trx,Chains.byId("trx"))?.address)
        val xrp = "rHsMGQEkVNJmpGWs8XUBoTBiAAbwxZN5v3"
        assertEquals(SendQr(xrp,"123"),SendQr.parse("ripple:$xrp?dt=123",Chains.byId("xrp")))
        assertNull(SendQr.parse("ripple:$xrp?dt=123&dt=999",Chains.byId("xrp")))
        val kas = "kaspa:q" + "a".repeat(60)
        assertEquals(kas,SendQr.parse("$kas?amount=2",Chains.byId("kaspa"))?.address)
        val sol = "So11111111111111111111111111111111111111112"
        assertEquals(sol,SendQr.parse("solana:$sol",Chains.byId("sol"))?.address)
        assertNull(SendQr.parse("solana:$sol?spl-token=$sol",Chains.byId("sol")))
    }
    @Test fun pilotTransferIsExactAndLimitedToValidWaitingDeposits() {
        val deposit = "0x" + "a".repeat(40)
        val order = SwapOrder(id,"1.00000001","42","kaspa:test","0x"+"b".repeat(40),"waiting",
            System.currentTimeMillis()+180000,deposit,null)
        val payload = order.transferData()
        assertEquals("0xa9059cbb" + "0".repeat(24) + "a".repeat(40),payload.take(74))
        assertEquals("1000000010000000000",payload.drop(74).toBigInteger(16).toString())
        for (bad in listOf(order.copy(status="finished"),order.copy(expires=0),order.copy(deposit=BSC_USDT),
            order.copy(deposit=order.refund),order.copy(deposit=null),order.copy(deposit="0x"+"0".repeat(40)))) {
            assertTrue(runCatching { bad.transferData() }.isFailure)
        }
    }
    @Test fun estimateRequiresMatchingRouteAmountAndExpiry() {
        val data = JSONObject().put("amount", "100").put("receive", "123.456")
            .put("from", "USDT").put("network", "bsc").put("to", "KAS")
            .put("destination", "kaspa-mainnet").put("expiresAt", System.currentTimeMillis() + 60000)
        assertEquals("123.456", DrackPayClient.parseEstimate("100.00", data).first)
        assertTrue(runCatching { DrackPayClient.parseEstimate("10", data) }.isFailure)
        assertTrue(runCatching { DrackPayClient.parseEstimate("100", data.put("network", "eth")) }.isFailure)
        assertTrue(runCatching { DrackPayClient.parseEstimate("100", data.put("network", "bsc").put("expiresAt", 0)) }.isFailure)
    }

    private val id = "0x" + "a".repeat(64)

    private fun invoice(status: String, received: String = "0", token: String = "KAS") = JSONObject()
        .put("id", id).put("token", token).put("chain", "kaspa-mainnet")
        .put("recipient", "kaspa:" + "a".repeat(61)).put("units", "123456789")
        .put("status", status).put("received", received).put("required", 1200)
        .put("orderRef", "ORDER-1").put("shop", "Toko uji")

    @Test fun acceptsOnlyOfficialCheckout() {
        assertEquals(id, DrackPayClient.checkoutId("https://pay.drackpay.online/checkout#$id"))
        for (url in listOf(
            "http://pay.drackpay.online/checkout#$id",
            "https://pay.drackpay.online.example.com/checkout#$id",
            "https://other.example@pay.drackpay.online/checkout#$id",
            "https://pay.drackpay.online:443/checkout#$id",
            "https://pay.drackpay.online/checkout?amount=1#$id",
            "https://pay.drackpay.online/login#$id",
        )) assertNull(url, DrackPayClient.checkoutId(url))
    }

    @Test fun onlyUnpaidKasInvoiceCanBePaid() {
        val current = DrackPayClient.parseInvoice(id, invoice("pending"))
        assertEquals(123456789L, current.units)
        assertTrue(current.canPay)
        assertFalse(current.matchesPayment(DrackPayClient.parseInvoice(id, invoice("pending").put("units", "10"))))
        for (status in listOf("paid", "confirming", "underpaid")) {
            assertFalse(DrackPayClient.parseInvoice(id, invoice(status, "1")).canPay)
        }
        assertFalse(DrackPayClient.parseInvoice(id, invoice("pending", "1")).canPay)
        assertThrows(IllegalStateException::class.java) {
            DrackPayClient.parseInvoice(id, invoice("pending", token = "USDT"))
        }
    }

    @Test fun broadcastAttemptPersistsAndCannotBeReplaced() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = DefiStore(context, "drackpay-test")
        val tx = "b".repeat(64)
        assertTrue(store.recordDrackPayAttempt(id, tx))
        val reopened = DefiStore(context, "drackpay-test")
        assertEquals(id, reopened.lastDrackPayInvoice())
        assertEquals(tx, reopened.drackPayTx(id))
        assertFalse(reopened.recordDrackPayAttempt(id, "c".repeat(64)))
        assertNull(DefiStore(context, "another-drackpay-test-account").drackPayTx(id))
    }
}
