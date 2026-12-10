package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        RecurringBillEntity::class,
        CategoryEntity::class,
        BudgetSettingsEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kaspintar_database"
                )
                    .addCallback(DatabaseCallback())
                    // Tidak ada fallback destruktif umum: kenaikan versi tanpa migrasi kini gagal keras,
                    // bukan menghapus data diam-diam. Hanya prototipe lama (v1-v4, sebelum skema stabil) boleh dibuat ulang.
                    .fallbackToDestructiveMigrationFrom(1, 2, 3, 4)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database)
                    }
                }
            }

            private suspend fun populateInitialData(database: AppDatabase) {
                // 1. Seed Default Accounts
                val defaultAccounts = listOf(
                    AccountEntity(id = 1, name = "Rekening Utama (BCA)", initialBalance = 0.0, colorHex = "#10B981", iconName = "account_balance"),
                    AccountEntity(id = 2, name = "Dompet Tunai (Cash)", initialBalance = 0.0, colorHex = "#3B82F6", iconName = "account_balance_wallet"),
                    AccountEntity(id = 3, name = "E-Wallet (GoPay / OVO)", initialBalance = 0.0, colorHex = "#8B5CF6", iconName = "credit_card")
                )
                database.accountDao().insertAll(defaultAccounts)

                // 2. Seed Default Categories
                val defaultCategories = listOf(
                    // Expense Categories
                    CategoryEntity(id = 1, name = "Makanan & Minuman", type = "EXPENSE", colorHex = "#F97316", iconName = "fastfood", isDefault = true),
                    CategoryEntity(id = 2, name = "Transportasi", type = "EXPENSE", colorHex = "#3B82F6", iconName = "car", isDefault = true),
                    CategoryEntity(id = 3, name = "Belanja", type = "EXPENSE", colorHex = "#EC4899", iconName = "shopping", isDefault = true),
                    CategoryEntity(id = 4, name = "Tagihan & Utilitas", type = "EXPENSE", colorHex = "#EF4444", iconName = "receipt", isDefault = true),
                    CategoryEntity(id = 5, name = "Hiburan & Rekreasi", type = "EXPENSE", colorHex = "#8B5CF6", iconName = "sports", isDefault = true),
                    CategoryEntity(id = 6, name = "Kesehatan", type = "EXPENSE", colorHex = "#14B8A6", iconName = "hospital", isDefault = true),
                    CategoryEntity(id = 7, name = "Pendidikan", type = "EXPENSE", colorHex = "#6366F1", iconName = "school", isDefault = true),
                    CategoryEntity(id = 8, name = "Keluarga & Anak", type = "EXPENSE", colorHex = "#F59E0B", iconName = "home", isDefault = true),
                    CategoryEntity(id = 9, name = "Lainnya", type = "EXPENSE", colorHex = "#64748B", iconName = "receipt", isDefault = true),
                    // Income Categories
                    CategoryEntity(id = 10, name = "Gaji & Upah", type = "INCOME", colorHex = "#10B981", iconName = "atm", isDefault = true),
                    CategoryEntity(id = 11, name = "Bonus & THR", type = "INCOME", colorHex = "#059669", iconName = "gift", isDefault = true),
                    CategoryEntity(id = 12, name = "Bisnis & Penjualan", type = "INCOME", colorHex = "#06B6D4", iconName = "trending", isDefault = true),
                    CategoryEntity(id = 13, name = "Investasi & Dividen", type = "INCOME", colorHex = "#6366F1", iconName = "trending", isDefault = true),
                    CategoryEntity(id = 14, name = "Hadiah & Hibah", type = "INCOME", colorHex = "#EC4899", iconName = "gift", isDefault = true),
                    CategoryEntity(id = 15, name = "Lainnya (Pemasukan)", type = "INCOME", colorHex = "#64748B", iconName = "receipt", isDefault = true)
                )
                database.categoryDao().insertAll(defaultCategories)
            }
        }
    }
}
