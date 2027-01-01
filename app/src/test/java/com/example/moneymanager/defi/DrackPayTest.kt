package com.example.moneymanager.defi

import androidx.test.core.app.ApplicationProvider
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DrackPayTest {
    @Test fun splitIsBoundToKasInvoice() {
        val id = "0x" + "a".repeat(64)
        val split = JSONObject().put("address", "kaspa:" + "q".repeat(61)).put("units", "200000000")
        val data = JSONObject().put("id", id).put("token", "KAS").put("chain", "kaspa-mainnet")
            .put("recipient", "kaspa:" + "p".repeat(61)).put("units", "10000000000").put("received","0")
            .put("status","pending").put("required",1200).put("paymentTag", "44504702" + "a".repeat(32))
        fun parse() = DrackPayClient.parseInvoice(id, data)
        assertTrue(runCatching { parse() }.isFailure)
        data.put("split", split)
        val bill = parse()
        assertEquals("200000000", bill.split?.units.toString())
        split.put("units", "300000000")
        assertFalse(bill.matchesPayment(parse()))
        split.put("units", "10000000000")
        assertTrue(runCatching { parse() }.isFailure)
    }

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
            .put("required",15)
        val bill = DrackPayClient.parseInvoice(id,data)
        assertEquals("1 USDT",bill.amount())
        assertEquals("0xa9059cbb" + "0".repeat(24) + "a".repeat(40) + "de0b6b3a7640000".padStart(64,'0') + tag,BscUsdt.transferData(bill.recipient,bill.units,bill.paymentTag))
        assertEquals(id,DrackPayClient.checkoutId(DrackPayClient.checkoutUrl(id,tag)))
        // Tagihan dengan penanda lain bukan tagihan yang sama
        assertFalse(bill.matchesPayment(DrackPayClient.parseInvoice(id,JSONObject(data.toString()).put("paymentTag","44504701" + "ac".repeat(16)))))
        for (bad in listOf("", tag.uppercase(), tag + "00", "ab".repeat(20), JSONObject.NULL))
            assertTrue(bad.toString(), runCatching { DrackPayClient.parseInvoice(id,data.put("paymentTag",bad)) }.isFailure)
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
    @Test fun mergedManifestAllowsCameraAndRegistersScanner() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val pm = context.packageManager
        val info = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        assertTrue(info.requestedPermissions.orEmpty().contains(android.Manifest.permission.CAMERA))
        val capture = android.content.ComponentName(context, com.journeyapps.barcodescanner.CaptureActivity::class.java)
        assertFalse(pm.getActivityInfo(capture, 0).exported)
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
        assertEquals(123456789L, current.units.toLong())
        assertEquals("1,23456789 KAS", current.amount())
        assertTrue(current.canPay)
        assertFalse(current.matchesPayment(DrackPayClient.parseInvoice(id, invoice("pending").put("units", "10"))))
        for (status in listOf("paid", "confirming", "underpaid")) {
            assertFalse(DrackPayClient.parseInvoice(id, invoice(status, "1")).canPay)
        }
        assertFalse(DrackPayClient.parseInvoice(id, invoice("pending", "1")).canPay)
        assertThrows(IllegalStateException::class.java) {
            DrackPayClient.parseInvoice(id, invoice("pending", token = "USDC"))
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

    // ---- USDT di BNB Smart Chain ----

    private val seller = "0x" + "a1".repeat(20)

    private fun usdt(status: String = "pending", units: String = "25001300000000000001") = JSONObject()
        .put("id", id).put("token", "USDT").put("chain", "0x38").put("contract", BSC_USDT)
        .put("recipient", seller).put("units", units).put("status", status).put("required", 15)
        .put("orderRef", "ORDER-1").put("shop", "Toko uji").put("tx", JSONObject.NULL)

    @Test fun usdtInvoiceKeepsEveryDigitOfTheAmount() {
        val invoice = DrackPayClient.parseInvoice(id, usdt())
        assertEquals(DrackPayAsset.USDT, invoice.asset)
        assertEquals("25001300000000000001", invoice.units.toString())
        assertEquals("25,001300000000000001 USDT", invoice.amount())
        assertTrue(invoice.canPay)
        assertFalse(DrackPayClient.parseInvoice(id, usdt("paid").put("tx", "0x" + "b".repeat(64))).canPay)
        // Gateway yang mendeteksi transfer sendiri: dana sudah terlihat, jadi tidak boleh dibayar lagi
        assertFalse(DrackPayClient.parseInvoice(id, usdt("confirming").put("received", "25001300000000000001")).canPay)
        assertFalse(DrackPayClient.parseInvoice(id, usdt().put("received", "1")).canPay)
        assertFalse(DrackPayClient.parseInvoice(id, usdt().put("tx", "0x" + "b".repeat(64))).canPay)
    }

    /** Gateway dapat menambah pecahan kecil pada harga sebagai penanda pesanan. Yang dibayar selalu units, bukan price. */
    @Test fun amountWithItsOwnDigitsIsPaidAndShownInFull() {
        val usdt = DrackPayClient.parseInvoice(id, usdt(units = "12007800000000000000").put("price", "12000000000000000000"))
        assertEquals("12,0078 USDT", usdt.amount())
        assertNull(usdt.paymentTag)
        assertEquals("0xa9059cbb" + "0".repeat(24) + "a1".repeat(20) + "12007800000000000000".toBigInteger().toString(16).padStart(64, '0'),
            BscUsdt.transferData(usdt.recipient, usdt.units, usdt.paymentTag))
        assertEquals("https://pay.drackpay.online/checkout#$id", DrackPayClient.checkoutUrl(id, usdt.paymentTag))
        val kas = DrackPayClient.parseInvoice(id, invoice("pending").put("units", "1200780000").put("price", "1200000000"))
        assertEquals(1_200_780_000L, kas.units.longValueExact())
        assertEquals("12,0078 KAS", kas.amount())
    }

    @Test fun usdtInvoiceRejectsAnythingThatIsNotAPlainWalletTransfer() {
        for (bad in listOf(
            usdt().put("chain", "0x1"), usdt().put("contract", "0x" + "c".repeat(40)), usdt().put("contract", JSONObject.NULL),
            usdt().put("recipient", BSC_USDT), usdt().put("recipient", "0x" + "0".repeat(40)), usdt().put("recipient", "0x" + "0".repeat(39) + "1"),
            usdt().put("recipient", "0x" + "0".repeat(36) + "dead"), usdt().put("recipient", "kaspa:" + "a".repeat(61)),
            usdt(units = "0"), usdt(units = "-5"), usdt(units = "1.5"), usdt(units = "01"), usdt(units = "1" + "0".repeat(24)), usdt().put("units", 25),
            usdt("expired"), usdt().put("required", 0), usdt().put("orderRef", "a b"), usdt().put("id", "0x" + "c".repeat(64)),
        )) assertThrows(bad.toString(), IllegalStateException::class.java) { DrackPayClient.parseInvoice(id, bad) }
    }

    private val key = EvmWallet.keyAt("test test test test test test test test test test test junk", 0)
    private val me = EvmWallet.addressOf(key)
    private val gas = EvmWallet.GasQuote(java.math.BigInteger.valueOf(60_000), false, java.math.BigInteger.valueOf(1_000_000_000), java.math.BigInteger.valueOf(1_000_000_000))

    @Test fun signedTransferPaysExactlyTheInvoice() {
        val units = java.math.BigInteger("25001300000000000001")
        val raw = BscUsdt.sign(key, java.math.BigInteger.valueOf(7), gas, seller, units)
        assertTrue(BscUsdt.pays(raw, me, seller, units))
        assertFalse(BscUsdt.pays(raw, me, seller, units + java.math.BigInteger.ONE))
        assertFalse(BscUsdt.pays(raw, me, "0x" + "a2".repeat(20), units))
        assertFalse(BscUsdt.pays(raw, seller, seller, units))
        assertEquals("0xa9059cbb" + "0".repeat(24) + "a1".repeat(20) + units.toString(16).padStart(64, '0'), BscUsdt.transferData(seller, units))
        for (to in listOf(BSC_USDT, "0x" + "0".repeat(40), " $seller")) assertTrue(to, runCatching { BscUsdt.transferData(to, units) }.isFailure)
        assertTrue(runCatching { BscUsdt.transferData(seller, java.math.BigInteger.ZERO) }.isFailure)
    }

    @Test fun taggedTransferIsSignedByteForByte() {
        val units = java.math.BigInteger("25001300000000000001")
        val tag = "44504701" + "0123456789abcdef".repeat(2)
        val raw = BscUsdt.sign(key, java.math.BigInteger.valueOf(7), gas, seller, units, tag)
        assertTrue(BscUsdt.pays(raw, me, seller, units, tag))
        assertFalse("tanpa penanda", BscUsdt.pays(raw, me, seller, units))
        assertFalse("penanda lain", BscUsdt.pays(raw, me, seller, units, tag.dropLast(1) + "0"))
        for (bad in listOf("", "44504702" + "0".repeat(32), "0x$tag")) assertTrue(bad, runCatching { BscUsdt.transferData(seller, units, bad) }.isFailure)
        // Vektor yang sama ada di bsc.test.js repo DPG dan harus lolos verifikasi gateway. Ubah keduanya bersamaan.
        assertEquals("0xa9059cbb000000000000000000000000a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1" +
            "0000000000000000000000000000000000000000000000015af675e32ef94001" + "445047010123456789abcdef0123456789abcdef", BscUsdt.transferData(seller, units, tag))
    }

    @Test fun frozenShopAndSenderBoundInvoicesCannotBePaid() {
        // Toko yang dibekukan: gateway tidak mengirim rincian apa pun
        val frozen = JSONObject().put("id", id).put("orderRef", "ORDER-1").put("token", "USDT").put("status", "suspended")
        assertTrue(assertThrows(IllegalStateException::class.java) { DrackPayClient.parseInvoice(id, frozen) }.message!!.contains("dihentikan"))
        val bound = DrackPayClient.parseInvoice(id, usdt().put("senderBound", true))
        assertTrue(bound.senderBound)
        assertFalse(bound.canPay)
        assertTrue(DrackPayClient.parseInvoice(id, usdt().put("senderBound", false)).canPay)
    }

    /** Bentuk jawaban gateway setelah toko mencabut tautan: tanpa alamat, nominal, penanda, dan kontrak. */
    private fun revoked(tx: String? = null) = JSONObject().put("id", id).put("orderRef", "ORDER-1").put("token", "USDT").put("chain", "0x38")
        .put("status", "revoked").put("revokedAt", 1).put("received", if (tx == null) "0" else "25001300000000000001")
        .put("tx", tx ?: JSONObject.NULL).put("paidAt", JSONObject.NULL).put("required", 15).put("shop", "Toko uji")

    @Test fun revokedLinkIsNeverPayable() {
        val invoice = DrackPayClient.parseInvoice(id, revoked())
        assertEquals(DrackPayInvoice.Status.REVOKED, invoice.status)
        assertFalse(invoice.canPay)
        assertFalse(DrackPayClient.parseInvoice(id, usdt()).matchesPayment(invoice))
        assertFalse(DrackPayClient.parseInvoice(id, revoked().put("token", "KAS").put("chain", "kaspa-mainnet")).canPay)
        // Status yang belum dikenal aplikasi ditolak, bukan ditebak
        assertTrue(runCatching { DrackPayClient.parseInvoice(id, usdt("cancelled")) }.isFailure)
    }

    @Test fun paymentSentBeforeTheLinkWasRevokedIsStillReported() {
        val waiting = track("t-revoked-wait", Fake(mined(true, 113)) { 200 to revoked() })
        assertEquals(14, waiting.second.confirmations)
        assertFalse(waiting.second.canPay)
        assertEquals(listOf(id), waiting.first.openDrackPay())
        val fake = Fake(mined(true, 114)) { 200 to if (it == "verify") revoked(tx) else revoked() }
        val (store, progress) = track("t-revoked", fake)
        assertTrue("verify" in fake.calls)
        assertEquals(tx, progress.invoice.tx)
        assertFalse(progress.canPay)
        assertTrue(store.openDrackPay().isEmpty())
        assertEquals(tx, store.drackPayTx(id))
        // Gagal di jaringan: tautan yang dicabut tetap tidak bisa dibayar
        assertFalse(track("t-revoked-failed", Fake(mined(false, 114)) { 200 to revoked() }).second.canPay)
    }

    @Test fun senderBoundPaymentMadeByAnOlderVersionIsStillReported() {
        val fake = Fake(mined(true, 114)) { 200 to if (it == "verify") usdt("paid").put("tx", tx) else usdt().put("senderBound", true) }
        assertEquals(DrackPayInvoice.Status.PAID, track("t-bound", fake).second.invoice.status)
    }

    /** Node dan gateway tiruan: tidak ada satu pun permintaan yang keluar dari tes. */
    private class Fake(val rpc: (String, org.json.JSONArray) -> Any?, val gateway: (String) -> Pair<Int, JSONObject>) {
        val calls = mutableListOf<String>()
        val http: okhttp3.OkHttpClient = okhttp3.OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val body = request.body?.let { b -> okio.Buffer().also { b.writeTo(it) }.readUtf8() }
            val (code, json) = if (request.url.host == "pay.drackpay.online") {
                val name = if (request.url.encodedPath.endsWith("/verify")) "verify" else "invoice"
                calls += name; gateway(name)
            } else {
                val call = JSONObject(body!!); val method = call.getString("method")
                calls += method
                200 to JSONObject().put("jsonrpc", "2.0").put("id", call.get("id")).put("result", rpc(method, call.getJSONArray("params")) ?: JSONObject.NULL)
            }
            okhttp3.Response.Builder().request(request).protocol(okhttp3.Protocol.HTTP_1_1).code(code).message("tes")
                .body(json.toString().toResponseBody()).build()
        }.build()
    }

    private val tx = "0x" + "b".repeat(64)
    private fun mined(success: Boolean, block: Int) = { method: String, _: org.json.JSONArray ->
        when (method) {
            "eth_getTransactionReceipt" -> JSONObject().put("status", if (success) "0x1" else "0x0").put("blockNumber", "0x64")
            "eth_blockNumber" -> "0x" + block.toString(16)
            else -> error(method)
        }
    }

    private fun track(account: String, fake: Fake, paid: Boolean = true, late: Boolean = false): Pair<DefiStore, DrackPayProgress> {
        val store = DefiStore(ApplicationProvider.getApplicationContext(), account)
        if (paid) assertTrue(store.recordDrackPayAttempt(id, tx, "0xraw"))
        val clock = { System.currentTimeMillis() + if (late) 120_000 else 0 }
        val tracker = DrackPayTracker(store, DrackPayClient(fake.http), EvmRpc(EvmNetworks.byId("bsc"), fake.http), clock)
        return store to kotlinx.coroutines.runBlocking { tracker.check(id) }
    }

    @Test fun waitsForFifteenConfirmationsBeforeAskingTheGateway() {
        val fake = Fake(mined(true, 113)) { 200 to usdt() }
        val (store, progress) = track("t-wait", fake)
        assertEquals(14, progress.confirmations)
        assertFalse(progress.canPay)
        assertFalse("verify" in fake.calls)
        assertEquals(listOf(id), store.openDrackPay())
    }

    @Test fun confirmedPaymentIsHandedToTheGatewayAndClosed() {
        val fake = Fake(mined(true, 114)) { 200 to if (it == "verify") usdt("paid").put("tx", tx) else usdt() }
        val (store, progress) = track("t-paid", fake)
        assertEquals(DrackPayInvoice.Status.PAID, progress.invoice.status)
        assertNull(progress.issue)
        assertTrue(store.openDrackPay().isEmpty())
        assertEquals("tetap tercatat, tidak bisa dibayar lagi", tx, store.drackPayTx(id))
        assertFalse(store.recordDrackPayAttempt(id, "0x" + "c".repeat(64)))
    }

    @Test fun gatewayThatDetectsPaymentsItselfNeedsNoTransactionId() {
        val fake = Fake({ _, _ -> error("tidak perlu node") }) { 200 to usdt("paid").put("tx", tx).put("received", "25001300000000000001") }
        val (store, progress) = track("t-auto", fake)
        assertNull(progress.issue)
        assertEquals(listOf("invoice"), fake.calls)
        assertTrue(store.openDrackPay().isEmpty())
    }

    @Test fun invoicePaidBySomeoneElseIsReported() {
        val fake = Fake({ _, _ -> error("tidak perlu node") }) { 200 to usdt("paid").put("tx", "0x" + "d".repeat(64)) }
        assertEquals(DrackPayProgress.Issue.PAID_BY_OTHER, track("t-other", fake).second.issue)
    }

    @Test fun onlyAFinallyFailedTransactionMayBePaidAgain() {
        val early = track("t-early", Fake(mined(false, 101)) { 200 to usdt() })
        assertEquals(tx, early.first.drackPayTx(id))
        assertFalse(early.second.canPay)
        val (store, progress) = track("t-failed", Fake(mined(false, 114)) { 200 to usdt() })
        assertEquals(DrackPayProgress.Issue.FAILED, progress.issue)
        assertTrue(progress.canPay)
        assertNull(store.drackPayTx(id))
        assertTrue(store.recordDrackPayAttempt(id, "0x" + "c".repeat(64)))
    }

    @Test fun rejectedPaymentStaysBlocked() {
        val (store, progress) = track("t-reject", Fake(mined(true, 200)) { if (it == "verify") 409 to JSONObject() else 200 to usdt() })
        assertEquals(DrackPayProgress.Issue.REJECTED, progress.issue)
        assertFalse(progress.canPay)
        assertEquals(tx, store.drackPayTx(id))
    }

    @Test fun unknownTransactionIsOnlyCalledLostAfterAMinute() {
        val unknown = { _: String, _: org.json.JSONArray -> null }
        assertNull(track("t-new", Fake(unknown) { 200 to usdt() }).second.issue)
        val (store, progress) = track("t-lost", Fake(unknown) { 200 to usdt() }, late = true)
        assertEquals(DrackPayProgress.Issue.NOT_FOUND, progress.issue)
        assertFalse(progress.canPay)
        assertEquals("0xraw", store.drackPayRaw(id))
    }

    private fun quote(usdtBalance: String, bnb: String, chain: String = "0x38", simulated: String = "0x1") = Fake({ method, params ->
        when (method) {
            "eth_chainId" -> chain
            "eth_getBalance" -> bnb
            "eth_call" -> if (params.getJSONObject(0).getString("data").startsWith("0x70a08231")) usdtBalance else simulated
            "eth_estimateGas" -> "0xc350" // 50.000
            "eth_gasPrice" -> "0x3b9aca00" // 1 gwei
            else -> error(method)
        }
    }) { error("tidak perlu gateway") }.let { fake ->
        runCatching { kotlinx.coroutines.runBlocking { EvmRpc(EvmNetworks.byId("bsc"), fake.http).usdtQuote(me, seller, java.math.BigInteger.valueOf(1000)) } } to fake.calls
    }

    @Test fun quoteChecksChainBalancesAndSimulation() {
        val ok = quote("0x3e8", "0xde0b6b3a7640000").first.getOrThrow()
        assertEquals(60_000L, ok.gasLimit.toLong())
        assertEquals("60000000000000", ok.maxCost.toString())
        assertTrue("jaringan salah", quote("0x3e8", "0xde0b6b3a7640000", chain = "0x1").first.isFailure)
        assertTrue("USDT kurang satu unit", quote("0x3e7", "0xde0b6b3a7640000").first.exceptionOrNull()!!.message!!.contains("USDT"))
        assertTrue("tanpa BNB", quote("0x3e8", "0x0").first.exceptionOrNull()!!.message!!.contains("BNB"))
        assertTrue("BNB kurang", quote("0x3e8", "0x1").first.exceptionOrNull()!!.message!!.contains("BNB"))
        assertTrue("simulasi gagal", quote("0x3e8", "0xde0b6b3a7640000", simulated = "0x0").first.isFailure)
        assertFalse("tidak pernah mengirim", "eth_sendRawTransaction" in quote("0x3e8", "0xde0b6b3a7640000").second)
    }

    @Test fun usdtPaymentShowsInHistoryAsUsdt() {
        val sent = DefiStore.SentTx(tx, USDT_BEP20_HISTORY_ID, seller, java.math.BigInteger.ONE, 0, "pending")
        assertEquals("USDT", sent.symbolOverride)
        assertEquals("https://bscscan.com/tx/$tx", sent.chain!!.txUrl(tx))
    }

    // ---- Tautan dari checkout ----

    @Test fun walletLinkCarriesOnlyAnInvoiceId() {
        assertEquals(id, DrackPayLink.parse("drackwallet://pay/$id"))
        for (link in listOf("drackwallet://pay/$id?amount=1", "drackwallet://pay/${id.uppercase()}", "drackwallet://pay/", "drackwallet://couple/$id",
            "https://pay/$id", "drackwallet://pay/$id/x", "drackwallet://pay/$id#x")) assertNull(link, DrackPayLink.parse(link))
    }
}
