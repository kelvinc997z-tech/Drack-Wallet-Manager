package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.moneymanager.AppDb
import com.example.moneymanager.CreditCardEntity
import com.example.moneymanager.InstallmentEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Kartu kredit dan cicilan harus ikut terhapus saat data akun dibersihkan (ganti akun/hapus akun), dan terbaca untuk cadangan. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreditCardWipeTest {
    private lateinit var db: AppDb

    @Before fun create() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDb::class.java).allowMainThreadQueries().build()
    }

    @After fun close() = db.close()

    @Test fun readsAndClearsCardsAndInstallments() = runBlocking {
        val dao = db.dao()
        dao.upsertCreditCard(CreditCardEntity(accountId = 7, creditLimit = 5_000_000, dueDay = 12))
        dao.upsertInstallment(InstallmentEntity(accountId = 7, name = "iPhone", monthlyAmount = 1_000_000, months = 12, startDate = 0L))
        assertEquals(1, dao.creditCardsOnce().size)
        assertEquals(1, dao.installmentsOnce().size)
        dao.clearCreditCards(); dao.clearInstallments()
        assertEquals(0, dao.creditCardsOnce().size)
        assertEquals(0, dao.installmentsOnce().size)
    }
}
