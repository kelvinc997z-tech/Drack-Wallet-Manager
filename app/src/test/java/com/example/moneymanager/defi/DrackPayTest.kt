package com.example.moneymanager.defi

import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DrackPayTest {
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
