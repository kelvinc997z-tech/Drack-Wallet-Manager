package com.example.security

import com.example.security.EncryptedDbMigrator.Mode
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Menguji LOGIKA keselamatan migrasi (urutan, verifikasi, fallback) memakai mesin palsu agar berjalan di JVM.
 * Format "berkas" palsu: baris pertama "PLAIN" atau "ENC:<kunci>", sisanya "versi" dan "tabel=jumlah".
 * SQL SQLCipher aslinya (sqlcipher_export + user_version) divalidasi terpisah terhadap SQLCipher sungguhan.
 */
class EncryptedDbMigratorTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var dir: File
    private val key = "KEY1".toByteArray()

    @Before fun setUp() { dir = tmp.newFolder("databases") }

    private fun write(name: String, header: String, version: Int = 13, rows: Map<String, Long> = mapOf("transactions" to 120L, "accounts" to 3L)): File =
        File(dir, name).also { f -> f.writeText((listOf(header, version.toString()) + rows.map { "${it.key}=${it.value}" }).joinToString("\n")) }

    private class FakeEngine(
        val failExport: Boolean = false,
        val corruptCopy: Boolean = false,
        val failPlainRead: Boolean = false,
    ) : DbCipherEngine {
        var exports = 0
        private fun parse(f: File): Pair<String, DbSummary> {
            val l = f.readLines()
            return l[0] to DbSummary(l[1].toInt(), l.drop(2).associate { it.substringBefore('=') to it.substringAfter('=').toLong() })
        }
        override fun summarizePlain(file: File): DbSummary? =
            if (failPlainRead) null else parse(file).takeIf { it.first == "PLAIN" }?.second
        override fun summarizeEncrypted(file: File, key: ByteArray): DbSummary? =
            parse(file).takeIf { it.first == "ENC:" + String(key) }?.second
        override fun exportPlainToEncrypted(plain: File, target: File, key: ByteArray, userVersion: Int) {
            exports++
            if (failExport) { target.writeText("separuh-jadi"); error("disk penuh") }
            val (_, s) = parse(plain)
            val rows = if (corruptCopy) s.rows.mapValues { it.value - 1 } else s.rows
            target.writeText((listOf("ENC:" + String(key), userVersion.toString()) + rows.map { "${it.key}=${it.value}" }).joinToString("\n"))
        }
    }

    private fun names() = dir.list()!!.sorted()

    @Test fun `migrasi sukses - terenkripsi, berkas lama dan wal hilang, isi identik`() {
        write("mm.db", "PLAIN"); File(dir, "mm.db-wal").writeText("w"); File(dir, "mm.db-shm").writeText("s")
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertEquals(listOf("mm_enc.db"), names())
        assertEquals(DbSummary(13, mapOf("transactions" to 120L, "accounts" to 3L)), FakeEngine().summarizeEncrypted(File(dir, "mm_enc.db"), key))
    }

    @Test fun `ekspor gagal - berkas lama utuh dan tetap dipakai, sisa sementara dibersihkan`() {
        write("mm.db", "PLAIN")
        assertEquals(Mode.PLAIN, EncryptedDbMigrator.prepare(dir, key, FakeEngine(failExport = true)))
        assertEquals(listOf("mm.db"), names())
        assertEquals("PLAIN", File(dir, "mm.db").readLines()[0])
    }

    @Test fun `salinan tidak identik - ditolak, berkas lama utuh`() {
        write("mm.db", "PLAIN")
        assertEquals(Mode.PLAIN, EncryptedDbMigrator.prepare(dir, key, FakeEngine(corruptCopy = true)))
        assertEquals(listOf("mm.db"), names())
    }

    @Test fun `berkas lama tak terbaca - tidak disentuh`() {
        write("mm.db", "PLAIN")
        val e = FakeEngine(failPlainRead = true)
        assertEquals(Mode.PLAIN, EncryptedDbMigrator.prepare(dir, key, e))
        assertEquals(0, e.exports); assertEquals(listOf("mm.db"), names())
    }

    @Test fun `kunci tidak tersedia - tidak mengubah apa pun`() {
        write("mm.db", "PLAIN"); write("mm_enc.db", "ENC:KEY1")
        assertEquals(Mode.PLAIN, EncryptedDbMigrator.prepare(dir, null, FakeEngine()))
        assertEquals(listOf("mm.db", "mm_enc.db"), names())
    }

    @Test fun `terputus setelah pemindahan sebelum hapus lama - lama dibersihkan`() {
        write("mm.db", "PLAIN"); write("mm_enc.db", "ENC:KEY1")
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertEquals(listOf("mm_enc.db"), names())
    }

    @Test fun `lama dan terenkripsi berbeda isi - lama disimpan sebagai stale, tidak dihapus`() {
        write("mm.db", "PLAIN", rows = mapOf("transactions" to 5L)); write("mm_enc.db", "ENC:KEY1")
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertEquals(listOf("mm.db.stale", "mm_enc.db"), names())
    }

    @Test fun `terenkripsi tak terbaca kunci hilang - diamankan bukan dihapus, mulai segar`() {
        write("mm_enc.db", "ENC:KUNCI-LAIN")
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertEquals(listOf("mm_enc.db.unreadable"), names())
    }

    @Test fun `terenkripsi tak terbaca tapi ada berkas lama - lama dimigrasi, yang rusak diamankan`() {
        write("mm_enc.db", "ENC:KUNCI-LAIN"); write("mm.db", "PLAIN")
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertEquals(listOf("mm_enc.db", "mm_enc.db.unreadable"), names())
    }

    @Test fun `pemasangan baru - mode terenkripsi tanpa berkas`() {
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, FakeEngine()))
        assertTrue(names().isEmpty())
    }

    @Test fun `sudah terenkripsi - peluncuran berikutnya tidak mengekspor ulang`() {
        write("mm_enc.db", "ENC:KEY1"); val e = FakeEngine()
        assertEquals(Mode.ENCRYPTED, EncryptedDbMigrator.prepare(dir, key, e)); assertEquals(0, e.exports)
    }

    @Test fun `passphrase berbentuk xhex 64 karakter`() {
        val p = String(DbKeyStore.toPassphrase(ByteArray(32) { it.toByte() }), Charsets.US_ASCII)
        assertEquals("x'" + (0 until 32).joinToString("") { "%02x".format(it) } + "'", p)
        assertEquals(67, p.length)
    }
}
