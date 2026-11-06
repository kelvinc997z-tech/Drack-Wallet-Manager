package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.moneymanager.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecurringTxAndSpendLimitTest {

    private lateinit var db: AppDb
    private lateinit var dao: AppDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.dao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testInsertAndQueryRecurringTransaction() = runBlocking {
        val accId = dao.insertAccount(AccountEntity(name = "Bank BCA", initialBalance = 5_000_000L))

        val now = System.currentTimeMillis()
        val nextMonth = now + 30L * 24 * 60 * 60 * 1000

        val recurringTx = TxEntity(
            accountId = accId,
            categoryId = "sub",
            amount = 150_000L,
            type = TxType.OUT,
            note = "Langganan Netflix Bulanan",
            date = now,
            isRecurring = true,
            recurringFrequency = "MONTHLY",
            nextRecurringDate = nextMonth
        )

        val txId = dao.insertTx(recurringTx)
        assertTrue(txId > 0)

        val allTxs = dao.txs().first()
        assertEquals(1, allTxs.size)

        val saved = allTxs.first()
        assertEquals("Langganan Netflix Bulanan", saved.note)
        assertTrue(saved.isRecurring)
        assertEquals("MONTHLY", saved.recurringFrequency)
        assertEquals(nextMonth, saved.nextRecurringDate)
    }

    @Test
    fun testSpendLimitCrudAndGlobalQuery() = runBlocking {
        // Initial state: no limit
        val initialLimit = dao.globalSpendLimit().first()
        assertNull(initialLimit)

        // Insert global spend limit
        val limitId = dao.upsertSpendLimit(
            SpendLimitEntity(categoryId = null, monthlyLimit = 4_500_000L)
        )
        assertTrue(limitId > 0)

        // Query global limit
        val activeLimit = dao.globalSpendLimit().first()
        assertNotNull(activeLimit)
        assertEquals(4_500_000L, activeLimit?.monthlyLimit)

        // Update limit
        dao.upsertSpendLimit(activeLimit!!.copy(monthlyLimit = 6_000_000L))
        val updatedLimit = dao.globalSpendLimit().first()
        assertEquals(6_000_000L, updatedLimit?.monthlyLimit)

        // Delete global limit
        dao.deleteGlobalSpendLimit()
        val deletedLimit = dao.globalSpendLimit().first()
        assertNull(deletedLimit)
    }
}
