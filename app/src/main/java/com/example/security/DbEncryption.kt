package com.example.security

import android.content.Context
import android.os.Build
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

/** Titik masuk enkripsi database: menyiapkan (memigrasi bila perlu) lalu memberi nama berkas + pabrik pembuka untuk Room. */
object DbEncryption {
    class Setup(val name: String, val factory: SupportOpenHelperFactory?)

    fun setup(ctx: Context): Setup {
        val plain = Setup(EncryptedDbMigrator.PLAIN_NAME, null)
        // Robolectric (tes unit) tidak punya pustaka native SQLCipher; logika migrasinya diuji terpisah di EncryptedDbMigratorTest.
        if (Build.FINGERPRINT == "robolectric") return plain
        return runCatching {
            val key = DbKeyStore.passphrase(ctx)
            val engine = if (key != null) SqlCipherEngine() else null
            val dir = ctx.getDatabasePath(EncryptedDbMigrator.PLAIN_NAME).parentFile ?: return plain
            dir.mkdirs()
            val mode = if (engine != null) EncryptedDbMigrator.prepare(File(dir.path), key, engine) else EncryptedDbMigrator.Mode.PLAIN
            if (mode == EncryptedDbMigrator.Mode.ENCRYPTED && key != null) Setup(EncryptedDbMigrator.ENC_NAME, SupportOpenHelperFactory(key)) else plain
        }.getOrDefault(plain)
    }
}
