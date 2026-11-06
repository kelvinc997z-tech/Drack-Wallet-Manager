package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecentTransactionsRoomTest {

    private lateinit var db: AppDatabase

    @Before
    fun createDb() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()

            db.accountDao().insert(
                com.example.data.local.AccountEntity(
                    id = 1,
                    name = "Kas Utama",
                    initialBalance = 10000000.0,
                    colorHex = "#10B981"
                )
            )
            db.categoryDao().insert(
                com.example.data.local.CategoryEntity(
                    id = 1,
                    name = "Umum",
                    type = "EXPENSE",
                    colorHex = "#3B82F6"
                )
            )
        }
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testInsertAndGetRecentTransactionsOrderedByDate() = runBlocking {
        val dao = db.transactionDao()
        val now = System.currentTimeMillis()

        dao.insert(
            TransactionEntity(
                title = "Makan Siang Soto",
                amount = 35000.0,
                type = TransactionType.EXPENSE.name,
                category = "Makanan & Minuman",
                paymentMethod = "Tunai",
                dateMillis = now - 100000,
                notes = "Warung Soto Kudus"
            )
        )

        dao.insert(
            TransactionEntity(
                title = "Gaji Pokok",
                amount = 8000000.0,
                type = TransactionType.INCOME.name,
                category = "Gaji & Upah",
                paymentMethod = "Transfer Bank",
                dateMillis = now,
                notes = "Gaji bulanan"
            )
        )

        val recentFlow = dao.getRecentTransactions(limit = 10)
        val list = recentFlow.first()

        assertEquals(2, list.size)
        // Most recent should be "Gaji Pokok"
        assertEquals("Gaji Pokok", list[0].title)
        assertEquals(8000000.0, list[0].amount, 0.01)
        assertTrue(list[0].dateMillis > list[1].dateMillis)
        // Second should be "Makan Siang Soto"
        assertEquals("Makan Siang Soto", list[1].title)
        assertEquals(35000.0, list[1].amount, 0.01)
    }
}
