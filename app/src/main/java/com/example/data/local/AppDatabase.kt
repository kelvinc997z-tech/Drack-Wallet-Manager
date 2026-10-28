package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [TransactionEntity::class, BudgetEntity::class, RecurringBillEntity::class, CategoryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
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
                    .fallbackToDestructiveMigration()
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
                // All user finance pages start completely clean & empty for client input
                // Pre-populate only standard categories so user can pick from or customize them
                val defaultCategories = listOf(
                    // Expense Categories
                    CategoryEntity(name = "Makanan & Minuman", type = "EXPENSE", colorHex = "#F97316", iconName = "fastfood", isDefault = true),
                    CategoryEntity(name = "Transportasi", type = "EXPENSE", colorHex = "#3B82F6", iconName = "car", isDefault = true),
                    CategoryEntity(name = "Belanja", type = "EXPENSE", colorHex = "#EC4899", iconName = "shopping", isDefault = true),
                    CategoryEntity(name = "Tagihan & Utilitas", type = "EXPENSE", colorHex = "#EF4444", iconName = "receipt", isDefault = true),
                    CategoryEntity(name = "Hiburan & Rekreasi", type = "EXPENSE", colorHex = "#8B5CF6", iconName = "sports", isDefault = true),
                    CategoryEntity(name = "Kesehatan", type = "EXPENSE", colorHex = "#14B8A6", iconName = "hospital", isDefault = true),
                    CategoryEntity(name = "Pendidikan", type = "EXPENSE", colorHex = "#6366F1", iconName = "school", isDefault = true),
                    CategoryEntity(name = "Keluarga & Anak", type = "EXPENSE", colorHex = "#F59E0B", iconName = "home", isDefault = true),
                    CategoryEntity(name = "Lainnya", type = "EXPENSE", colorHex = "#64748B", iconName = "receipt", isDefault = true),
                    // Income Categories
                    CategoryEntity(name = "Gaji & Upah", type = "INCOME", colorHex = "#10B981", iconName = "atm", isDefault = true),
                    CategoryEntity(name = "Bonus & THR", type = "INCOME", colorHex = "#059669", iconName = "gift", isDefault = true),
                    CategoryEntity(name = "Bisnis & Penjualan", type = "INCOME", colorHex = "#06B6D4", iconName = "trending", isDefault = true),
                    CategoryEntity(name = "Investasi & Dividen", type = "INCOME", colorHex = "#6366F1", iconName = "trending", isDefault = true),
                    CategoryEntity(name = "Hadiah & Hibah", type = "INCOME", colorHex = "#EC4899", iconName = "gift", isDefault = true),
                    CategoryEntity(name = "Lainnya", type = "INCOME", colorHex = "#64748B", iconName = "receipt", isDefault = true)
                )
                database.categoryDao().insertAll(defaultCategories)
            }
        }
    }
}
