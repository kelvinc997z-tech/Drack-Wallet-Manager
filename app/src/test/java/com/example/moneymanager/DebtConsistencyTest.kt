package com.example.moneymanager

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Utang & Piutang harus selalu sinkron dengan transaksi saldo rekening, apa pun jalur penghapusannya. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DebtConsistencyTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = MainViewModel(app)
    private val dao = AppDb.build(app).dao()
    // Database Robolectric dipakai bersama antar tes: tiap tes memakai rekening dan nama orang sendiri
    private var acc = 0L

    private fun settle() { repeat(40) { shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(15) } }
    private fun balance(): Long = runBlocking {
        val a = dao.accountsOnce().first { it.id == acc }
        a.initialBalance + dao.txsOnce().filter { it.accountId == acc }.sumOf { if (it.type == TxType.IN) it.amount else -it.amount }
    }

    /** Setiap tautan menunjuk transaksi yang ada; tidak ada transaksi utang tanpa pemilik. */
    private fun assertConsistent(label: String) = runBlocking {
        val txIds = dao.txsOnce().map { it.id }.toSet()
        val debts = dao.debtsOnce(); val entries = dao.debtEntriesOnce()
        val owned = mutableListOf<Long>()
        debts.forEach { d ->
            d.linkedTxId?.let { assertTrue("$label: linkedTxId hilang", it in txIds); owned += it }
            d.settleTxId?.let { assertTrue("$label: settleTxId hilang", it in txIds); owned += it }
            if (d.recordToBalance && d.accountId != null && d.settleTxId == null) assertTrue("$label: dicatat ke saldo tapi tanpa transaksi", d.linkedTxId != null)
        }
        entries.forEach { e -> e.txId?.let { assertTrue("$label: txId entri hilang", it in txIds); owned += it } }
        val orphan = dao.txsOnce().filter { it.note.startsWith("[Utang]") || it.note.startsWith("[Piutang]") || it.note.startsWith("[Bayar Utang]") ||
            it.note.startsWith("[Terima Piutang]") || it.note.startsWith("[Tambah") || it.note.startsWith("[Piutang Lunas]") }
        assertEquals("$label: transaksi utang tanpa pemilik", emptyList<Long>(), orphan.map { it.id }.filter { it !in owned })
        debts.forEach { d ->
            val es = entries.filter { it.debtId == d.id }
            assertTrue("$label: dibayar melebihi total", d.paidOf(es) <= d.totalOf(es))
        }
    }

    private fun prepare(id: Long) { acc = id; runBlocking { dao.insertAccounts(listOf(AccountEntity(id = acc, name = "Uji$id", initialBalance = 1_000_000))) }; settle() }
    private fun debtOf(name: String) = runBlocking { dao.debtsOnce().first { it.personName == name } }

    @Test fun deletingDebtOwnedTxFromTransactionListIsRefused() {
        prepare(4241)
        vm.saveDebt(null, DEBT_TYPE_LEND, "Budi", 300_000, acc, System.currentTimeMillis(), null, "", true); settle()
        assertEquals(700_000L, balance())
        val opening = runBlocking { dao.txsOnce().first { it.accountId == acc && it.note.startsWith("[Piutang]") } }
        vm.deleteTx(opening); settle()
        assertEquals("transaksi milik piutang tidak boleh terhapus dari daftar transaksi", 700_000L, balance())
        assertConsistent("hapus pembukaan dari daftar")
        val d = debtOf("Budi")
        vm.addDebtEntry(d.id, DEBT_ENTRY_PAY, 100_000, acc, System.currentTimeMillis(), ""); settle()
        val pay = runBlocking { dao.txsOnce().first { it.accountId == acc && it.note.startsWith("[Terima Piutang]") } }
        vm.deleteTx(pay); settle()
        assertEquals(800_000L, balance())
        assertConsistent("hapus cicilan dari daftar")
    }

    @Test fun debtMenuOperationsKeepBalanceInSync() {
        prepare(4242)
        vm.saveDebt(null, DEBT_TYPE_DEBT, "Sari", 500_000, acc, System.currentTimeMillis(), null, "", true); settle()
        assertEquals(1_500_000L, balance()); assertConsistent("utang dicatat")
        val d = debtOf("Sari")
        vm.addDebtEntry(d.id, DEBT_ENTRY_ADD, 200_000, acc, System.currentTimeMillis(), ""); settle()
        assertEquals(1_700_000L, balance()); assertConsistent("tambah")
        vm.addDebtEntry(d.id, DEBT_ENTRY_PAY, 700_000, acc, System.currentTimeMillis(), ""); settle()
        assertEquals(1_000_000L, balance()); assertConsistent("lunas lewat bayar")
        assertTrue(debtOf("Sari").isSettled)
        // menghapus penambahan setelah lunas = pembayaran melebihi total; harus ditolak
        val add = runBlocking { dao.debtEntriesOnce().first { it.debtId == d.id && !it.isPayment } }
        vm.deleteDebtEntry(add.id); settle()
        assertConsistent("hapus penambahan setelah dibayar")
        // batalkan lunas lalu hapus seluruh catatan: saldo kembali seperti awal
        vm.setDebtSettled(d.id, false); settle(); assertConsistent("batal lunas")
        vm.deleteDebt(d.id); settle()
        assertEquals(1_000_000L, balance()); assertConsistent("hapus catatan")
    }

    @Test fun orphanLinksFromOldDeletionsAreRepaired() {
        prepare(4243)
        runBlocking {
            val tx = TxEntity(id = 777_101L, accountId = acc, categoryId = "tf", amount = 50_000, type = TxType.OUT, note = "[Piutang] Lama", date = 1L, isTransfer = true)
            dao.insertTxs(listOf(tx))
            dao.upsertDebt(DebtEntity(id = 777_102L, type = DEBT_TYPE_LEND, personName = "Lama", amount = 50_000, accountId = acc, date = 1L, recordToBalance = true, linkedTxId = 777_101L))
            dao.deleteByIds(listOf(777_101L)) // transaksi dihapus dari daftar oleh versi lama aplikasi
        }
        vm.repairDebtLinks(); settle()
        assertConsistent("perbaikan tautan yatim")
    }
}
