package com.example.moneymanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes JVM murni untuk [BankNotificationParser]. SEMUA teks di sini SINTETIK: dibuat sendiri mengikuti pola umum bahasa
 * notifikasi bank, BUKAN salinan notifikasi asli aplikasi mana pun. Lolos tes ini tidak membuktikan format asli terbaca.
 */
class BankNotificationParserTest {
    private val pkg = "com.bca"

    private fun parse(title: String?, text: String?) = BankNotificationParser.parse(pkg, title, text)

    private fun expect(title: String?, text: String?, amount: Long, expense: Boolean, note: String = "") {
        val d = parse(title, text)
        assertEquals("draf null untuk sintetik: $title / $text", NotifDraft(amount, expense, note, "BCA mobile"), d)
    }

    private fun reject(title: String?, text: String?) {
        assertNull("seharusnya ditolak: $title / $text", parse(title, text))
    }

    // Pengeluaran ------------------------------------------------------------------------------------------

    @Test fun syntheticTransferOut() =
        expect("Transfer Berhasil", "Anda telah mentransfer Rp1.250.000 ke Budi Santoso. Saldo Rp5.000.000", 1_250_000, true, "Budi Santoso")

    @Test fun syntheticPaymentWithDecimalsAndMerchant() =
        expect("Pembayaran Berhasil", "Rp 45.000,00 di Warung Makan Sederhana", 45_000, true, "Warung Makan Sederhana")

    @Test fun syntheticQris() =
        expect("Pembayaran QRIS", "Pembayaran QRIS Rp 25.500 di KOPI KENANGAN berhasil", 25_500, true, "KOPI KENANGAN")

    @Test fun syntheticYouPaid() = expect(null, "Kamu membayar Rp18.000 ke GoFood", 18_000, true, "GoFood")

    @Test fun syntheticTopUpIsExpense() = expect("Top up berhasil", "Top up GoPay Rp50rb berhasil", 50_000, true)

    @Test fun syntheticCashWithdrawal() =
        expect("Tarik tunai", "Tarik tunai Rp500.000 di ATM BCA berhasil", 500_000, true, "ATM BCA")

    @Test fun syntheticDebit() = expect("Debit", "Debit kartu Rp 75.000 di INDOMARET", 75_000, true, "INDOMARET")

    @Test fun syntheticPurchase() = expect("Pembelian", "Pembelian pulsa Rp100.000 sukses", 100_000, true)

    @Test fun syntheticAccountNumberNotInNote() =
        expect("Transfer berhasil", "Rp 50.000 ke rekening 1234567890 atas nama Siti Aminah", 50_000, true, "Siti Aminah")

    @Test fun syntheticCashbackAmountIgnoredWhenPaymentCompleted() =
        expect("Pembayaran berhasil", "Rp45.000 ke Warung X. Kamu dapat cashback Rp2.000", 45_000, true, "Warung X")

    // Pemasukan --------------------------------------------------------------------------------------------

    @Test fun syntheticFundsIn() = expect("Dana Masuk", "Kamu menerima Rp 100.000 dari Budi.", 100_000, false, "Budi")

    @Test fun syntheticEnglishFormatIncome() = expect("Transfer masuk", "IDR 2,500,000.00 dari PT MAJU JAYA", 2_500_000, false, "PT MAJU JAYA")

    @Test fun syntheticTopUpReceivedIsIncome() = expect("Top up diterima", "Top up diterima Rp 200.000", 200_000, false)

    @Test fun syntheticCashDeposit() = expect("Setoran", "Setoran tunai Rp1,5jt berhasil", 1_500_000, false)

    @Test fun syntheticMerchantPaymentReceived() = expect("Pembayaran diterima", "Pembayaran diterima Rp 35.000", 35_000, false)

    // Ditolak ----------------------------------------------------------------------------------------------

    @Test fun rejectsOtpAndVerification() {
        reject("OTP", "Kode OTP 123456 untuk transfer Rp500.000. Jangan berikan kode ke siapa pun")
        reject("Kode verifikasi", "Kode verifikasi Anda 4821")
        reject("Masukkan PIN", "Masukkan PIN untuk transaksi Rp 10.000")
        reject("Login", "Login baru dari perangkat baru, transfer Rp 10.000 diblokir")
    }

    @Test fun rejectsPromos() {
        reject("Promo", "Cashback Rp50.000 untuk pembayaran QRIS pertama!")
        reject("Diskon", "Diskon 50% hingga Rp100.000 khusus hari ini")
        reject("Voucher", "Dapatkan voucher belanja Rp25.000")
    }

    @Test fun rejectsBillRemindersWithoutCompletedPayment() {
        reject("Tagihan", "Tagihan listrik Rp150.000 jatuh tempo besok")
        reject("Pengingat", "Jangan lupa bayar tagihan kartu Rp 1.200.000")
        reject("Menunggu", "Menunggu pembayaran Rp 150.000, selesaikan sebelum pukul 12.00")
        reject("Kartu kredit", "Tagihan kartu kredit Rp 2.000.000 jatuh tempo")
    }

    @Test fun rejectsBalanceOnly() {
        reject("Saldo", "Saldo Anda Rp1.000.000")
        reject("Info saldo", "Sisa saldo Rp 250.000")
    }

    @Test fun rejectsFailedTransactions() {
        reject("Gagal", "Transfer Rp 100.000 gagal")
        reject("Pembayaran", "Pembayaran Rp 100.000 tidak berhasil karena saldo tidak cukup")
    }

    @Test fun rejectsMissingOrAmbiguousAmount() {
        reject("Tanpa nominal", "Transfer berhasil")
        reject("Dua nominal", "Pembayaran Rp10.000 dan Rp20.000 berhasil")
        reject("Tanpa Rp", "Pembayaran 45K berhasil")
        reject("", "")
        reject(null, null)
    }

    @Test fun rejectsUnclearDirection() = reject("Transaksi", "Transaksi Rp 10.000")

    // Format nominal ---------------------------------------------------------------------------------------

    @Test fun amountFormats() {
        val cases = listOf(
            Triple("1.250.000", null, 1_250_000L), Triple("45.000,00", null, 45_000L), Triple("45,000.00", null, 45_000L),
            Triple("1.250", null, 1_250L), Triple("45,000", null, 45_000L), Triple("45,50", null, 45L),
            Triple("1.234.567,89", null, 1_234_567L), Triple("1,234,567", null, 1_234_567L), Triple("1250000", null, 1_250_000L),
            Triple("100.00", null, 100L), Triple("45.000.", null, 45_000L),
            Triple("45", "rb", 45_000L), Triple("1,5", "jt", 1_500_000L), Triple("1.5", "jt", 1_500_000L),
            Triple("45", "k", 45_000L), Triple("2", "juta", 2_000_000L)
        )
        for ((n, u, want) in cases) assertEquals("$n $u", want, BankNotificationParser.parseAmount(n, u))
    }

    @Test fun ambiguousOrOutOfRangeAmountsAreNull() {
        for (n in listOf("1.2.3", "12.34.567", "0", "1.000.000.000.000")) assertNull(n, BankNotificationParser.parseAmount(n))
        assertNull(BankNotificationParser.parseAmount("50.000", "k"))
    }

    @Test fun rupiahShorthandNeedsPrefix() {
        expect("Pembayaran", "Pembayaran Rp45rb di Toko berhasil", 45_000, true, "Toko")
        expect("Pembayaran", "Pembayaran Rp45K di Toko berhasil", 45_000, true, "Toko")
        reject("Pembayaran", "Pembayaran 45rb di Toko berhasil")
    }

    @Test fun amountAboveFormLimitIsRejected() = reject("Transfer berhasil", "Rp 9.999.999.999.999 ke Budi")

    @Test fun sourceLabelFallsBackToPackageForUnknownApps() {
        val d = BankNotificationParser.parse("com.example.unknown", "Pembayaran berhasil", "Rp 10.000 di Toko")
        assertEquals("com.example.unknown", d?.sourceLabel)
    }

    @Test fun titleAndTextAreCombined() = expect("Dana masuk Rp 20.000", "dari Ani", 20_000, false, "Ani")

    // Anti-duplikat ----------------------------------------------------------------------------------------

    @Test fun dedupeKeyIsDeterministicPerMinute() {
        val t = 1_700_000_000_000L
        val k = BankNotificationParser.dedupeKey(pkg, 45_000, t)
        assertEquals(k, BankNotificationParser.dedupeKey(pkg, 45_000, t + 30_000 - (t % 60_000)))
        assertEquals("com.bca|45000|${t / 60_000L}", k)
        assertNotEquals(k, BankNotificationParser.dedupeKey(pkg, 45_001, t))
        assertNotEquals(k, BankNotificationParser.dedupeKey("id.dana", 45_000, t))
        assertNotEquals(k, BankNotificationParser.dedupeKey(pkg, 45_000, t + 60_000))
    }

    @Test fun repeatsInsideTenMinutesAreSuppressed() {
        val t = 1_700_000_000_000L
        val history = NotifDedupe.record(emptyList(), BankNotificationParser.dedupeKey(pkg, 45_000, t), t)
        assertTrue(NotifDedupe.isRepeat(history, pkg, 45_000, t + 3 * 60_000))
        assertTrue(NotifDedupe.isRepeat(history, pkg, 45_000, t + 9 * 60_000))
        assertFalse(NotifDedupe.isRepeat(history, pkg, 45_000, t + 10 * 60_000))
        assertFalse(NotifDedupe.isRepeat(history, pkg, 46_000, t + 60_000))
        assertFalse(NotifDedupe.isRepeat(history, "id.dana", 45_000, t + 60_000))
    }

    @Test fun recordPrunesOldKeys() {
        val t = 1_700_000_000_000L
        var h = NotifDedupe.record(emptyList(), BankNotificationParser.dedupeKey(pkg, 1_000, t), t)
        h = NotifDedupe.record(h, BankNotificationParser.dedupeKey(pkg, 2_000, t + 20 * 60_000), t + 20 * 60_000)
        assertEquals(1, h.size)
        assertTrue(h[0].contains("|2000|"))
    }
}
