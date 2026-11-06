package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.moneymanager.AppDb
import com.example.moneymanager.AccountEntity
import com.example.moneymanager.PocketEntity
import com.example.moneymanager.TxEntity
import com.example.moneymanager.TxType
import com.example.moneymanager.CATEGORIES
import com.example.moneymanager.categoryOf
import com.example.moneymanager.rp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MoneyManagerPocketTest {

    private lateinit var db: AppDb

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testRupiahFormatting() {
        val formatted = 1500000L.rp()
        assertTrue(formatted.contains("Rp"))
        assertTrue(formatted.contains("1.500.000"))
    }

    @Test
    fun testCategoriesList() {
        assertEquals(9, CATEGORIES.size)
        val foodCat = categoryOf("food")
        assertEquals("Makan", foodCat.name)
        val salaryCat = categoryOf("sal")
        assertEquals("Gaji", salaryCat.name)
        assertTrue(salaryCat.income)
    }

    @Test
    fun testPocketAndTransferTransactions() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(AccountEntity(name = "Bank Utama", initialBalance = 10000000L))
        val pocketId = dao.insertPocket(PocketEntity(name = "Tabungan Liburan", goal = 5000000L, color = 0xFF5AA9F0L))

        // Setor ke kantong: OUT dari rekening, pocketId terisi, isTransfer = true
        dao.insertTx(
            TxEntity(
                accountId = accId,
                categoryId = "tf",
                amount = 2000000L,
                type = TxType.OUT,
                note = "Setor ke Tabungan Liburan",
                date = System.currentTimeMillis(),
                pocketId = pocketId,
                isTransfer = true
            )
        )

        val txs = dao.txs().first()
        assertEquals(1, txs.size)
        assertEquals(pocketId, txs[0].pocketId)
        assertTrue(txs[0].isTransfer)

        val pocketTxs = txs.filter { it.pocketId == pocketId }
        val pocketBalance = pocketTxs.sumOf { if (it.type == TxType.OUT) it.amount else -it.amount }
        assertEquals(2000000L, pocketBalance)
    }
}
