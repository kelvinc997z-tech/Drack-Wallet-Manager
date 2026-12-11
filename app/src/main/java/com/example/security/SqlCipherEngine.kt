package com.example.security

import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File

/** Implementasi [DbCipherEngine] dengan SQLCipher. Butuh pustaka native, jadi hanya berjalan di perangkat/emulator. */
class SqlCipherEngine : DbCipherEngine {
    companion object {
        init { System.loadLibrary("sqlcipher") }
        private fun q(s: String) = s.replace("'", "''")
    }

    override fun summarizePlain(file: File): DbSummary? = runCatching {
        SQLiteDatabase.openDatabase(file.path, "", null, SQLiteDatabase.OPEN_READWRITE, null).use { summarize(it, checkIntegrity = false) }
    }.getOrNull()

    override fun summarizeEncrypted(file: File, key: ByteArray): DbSummary? = runCatching {
        SQLiteDatabase.openDatabase(file.path, key, null, SQLiteDatabase.OPEN_READWRITE, null).use { summarize(it, checkIntegrity = true) }
    }.getOrNull()

    override fun exportPlainToEncrypted(plain: File, target: File, key: ByteArray, userVersion: Int) {
        SQLiteDatabase.openDatabase(plain.path, "", null, SQLiteDatabase.OPEN_READWRITE, null).use { db ->
            db.rawExecSQL("ATTACH DATABASE '${q(target.path)}' AS encrypted KEY \"${String(key, Charsets.US_ASCII)}\"")
            db.rawQuery("SELECT sqlcipher_export('encrypted')").use { it.moveToFirst() }
            // sqlcipher_export TIDAK menyalin user_version; tanpa ini Room mengira basis data baru dan membuangnya.
            db.rawExecSQL("PRAGMA encrypted.user_version = $userVersion")
            db.rawExecSQL("DETACH DATABASE encrypted")
        }
    }

    private fun summarize(db: SQLiteDatabase, checkIntegrity: Boolean): DbSummary {
        if (checkIntegrity) {
            val ok = db.rawQuery("PRAGMA integrity_check").use { it.moveToFirst() && it.getString(0) == "ok" }
            check(ok) { "integrity_check gagal" }
        }
        val version = db.rawQuery("PRAGMA user_version").use { it.moveToFirst(); it.getInt(0) }
        val names = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' ORDER BY name")
            .use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val rows = names.associateWith { n -> db.rawQuery("SELECT COUNT(*) FROM \"${n.replace("\"", "\"\"")}\"").use { it.moveToFirst(); it.getLong(0) } }
        return DbSummary(version, rows)
    }
}
