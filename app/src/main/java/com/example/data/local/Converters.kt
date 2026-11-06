package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.TransactionType
import java.util.Date

/**
 * Room TypeConverters for DRACK Wallet Manager.
 * Converts custom types such as Date, TransactionType, and String lists
 * into SQLite-compatible primitive types.
 */
class Converters {

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun fromTransactionType(type: TransactionType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toTransactionType(value: String?): TransactionType? {
        return value?.let {
            try {
                TransactionType.valueOf(it)
            } catch (e: IllegalArgumentException) {
                TransactionType.EXPENSE
            }
        }
    }

    @TypeConverter
    fun fromStringList(list: List<String>?): String? {
        return list?.joinToString(separator = ",")
    }

    @TypeConverter
    fun toStringList(data: String?): List<String>? {
        return if (data.isNullOrEmpty()) {
            emptyList()
        } else {
            data.split(",").map { it.trim() }
        }
    }
}
