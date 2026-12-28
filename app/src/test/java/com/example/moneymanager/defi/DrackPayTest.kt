package com.example.moneymanager.defi

import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DrackPayTest {
    private val id = "0x" + "a".repeat(64)

    private fun invoice(status: String, received: String = "0", token: String = "KAS") = JSONObject()
        .put("id", id).put("token", token).put("chain", "kaspa-mainnet")
        .put("recipient", "kaspa:" + "a".repeat(61)).put("units", "123456789")
        .put("status", status).put("received", received).put("required", 1200)
        .put("orderRef", "ORDER-1").put("shop", "Toko uji")

    @Test fun recognizesStatusForPreviouslySubmittedKasInvoices() {
        val current = DrackPayClient.parseInvoice(id, invoice("pending"))
        assertEquals(123456789L, current.units)
        assertTrue(current.awaitingPayment)
        for (status in listOf("paid", "confirming", "underpaid")) {
            assertFalse(DrackPayClient.parseInvoice(id, invoice(status, "1")).awaitingPayment)
        }
        assertFalse(DrackPayClient.parseInvoice(id, invoice("pending", "1")).awaitingPayment)
        assertThrows(IllegalStateException::class.java) {
            DrackPayClient.parseInvoice(id, invoice("pending", token = "USDT"))
        }
    }

    @Test fun previouslySavedTransactionIsAvailableForItsAccount() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val tx = "b".repeat(64)
        val prefs = ScopedPrefs(context.getSharedPreferences(DefiStore.PREFS, 0), DefiAccounts.prefix("drackpay-test"))
        prefs.edit().putString("drackpay_tx_$id", tx).putString("drackpay_last_invoice", id).commit()
        val reopened = DefiStore(context, "drackpay-test")
        assertEquals(id, reopened.lastDrackPayInvoice())
        assertEquals(tx, reopened.drackPayTx(id))
        assertNull(DefiStore(context, "another-drackpay-test-account").drackPayTx(id))
    }
}
