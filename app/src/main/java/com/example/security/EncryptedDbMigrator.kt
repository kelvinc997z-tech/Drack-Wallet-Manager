package com.example.security

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Isi ringkas sebuah basis data: versi skema + jumlah baris tiap tabel. Dipakai untuk membuktikan salinan terenkripsi sama persis. */
data class DbSummary(val userVersion: Int, val rows: Map<String, Long>)

/** Operasi tingkat rendah; implementasi asli memakai SQLCipher, tes memakai pengganti agar logika migrasi bisa diuji di JVM. */
interface DbCipherEngine {
    /** Ringkasan basis data BIASA, atau null bila tidak terbaca. */
    fun summarizePlain(file: File): DbSummary?
    /** Ringkasan basis data terenkripsi; null bila tidak bisa dibuka dengan kunci ini atau integrity_check gagal. */
    fun summarizeEncrypted(file: File, key: ByteArray): DbSummary?
    /** Menyalin seluruh isi [plain] ke berkas baru terenkripsi [target], termasuk versi skema [userVersion]. */
    fun exportPlainToEncrypted(plain: File, target: File, key: ByteArray, userVersion: Int)
}

/**
 * Memigrasikan database Room lama (`mm.db`, tanpa enkripsi) ke salinan terenkripsi (`mm_enc.db`) dengan aman.
 *
 * Aturan keselamatan data:
 * 1. Berkas lama TIDAK disentuh sampai salinan terenkripsi selesai ditulis ke berkas sementara,
 *    dibuka ulang dengan kunci, lolos integrity_check, dan jumlah baris tiap tabel + versi skema SAMA.
 * 2. Pergantian nama berkas sementara -> final bersifat atomik; baru setelah itu berkas lama dihapus.
 * 3. Gagal di langkah mana pun (disk penuh, kunci rusak, proses dimatikan): berkas lama tetap utuh dan
 *    aplikasi tetap memakainya ([Mode.PLAIN]); migrasi dicoba lagi pada peluncuran berikutnya.
 * 4. Tidak pernah menghapus basis data terenkripsi yang tak terbaca; berkas itu hanya diberi nama baru (.unreadable).
 */
object EncryptedDbMigrator {
    const val PLAIN_NAME = "mm.db"
    const val ENC_NAME = "mm_enc.db"
    private const val TMP_NAME = "mm_enc.db.tmp"

    enum class Mode { ENCRYPTED, PLAIN }

    private val SUFFIXES = listOf("", "-wal", "-shm", "-journal")

    fun prepare(dir: File, key: ByteArray?, engine: DbCipherEngine): Mode {
        // Kunci Keystore tidak tersedia: jangan ubah apa pun, pakai jalur lama.
        if (key == null) return Mode.PLAIN

        val plain = File(dir, PLAIN_NAME)
        val enc = File(dir, ENC_NAME)
        val tmp = File(dir, TMP_NAME)
        removeAll(tmp) // sisa percobaan sebelumnya yang terputus

        if (enc.exists()) {
            val es = runCatching { engine.summarizeEncrypted(enc, key) }.getOrNull()
            if (es != null) {
                if (plain.exists()) {
                    val ps = runCatching { engine.summarizePlain(plain) }.getOrNull()
                    if (ps != null && ps == es) removeAll(plain) // sisa migrasi yang terputus tepat sebelum penghapusan
                    else renameAll(plain, File(dir, "$PLAIN_NAME.stale")) // isinya berbeda: simpan, jangan hapus, jangan pakai
                }
                return Mode.ENCRYPTED
            }
            // Ada tapi tidak terbaca (kunci hilang/berkas rusak): amankan, jangan hapus.
            renameAll(enc, File(dir, "$ENC_NAME.unreadable"))
        }

        if (!plain.exists()) return Mode.ENCRYPTED // pemasangan baru: Room membuat basis data terenkripsi

        val ps = runCatching { engine.summarizePlain(plain) }.getOrNull() ?: return Mode.PLAIN
        return try {
            engine.exportPlainToEncrypted(plain, tmp, key, ps.userVersion)
            val ts = engine.summarizeEncrypted(tmp, key)
            check(ts != null && ts == ps) { "Salinan terenkripsi tidak identik dengan aslinya" }
            Files.move(tmp.toPath(), enc.toPath(), StandardCopyOption.ATOMIC_MOVE)
            removeAll(plain)
            Mode.ENCRYPTED
        } catch (t: Throwable) {
            removeAll(tmp)
            // Bila pemindahan sudah terjadi tapi penghapusan lama gagal, prepare() berikutnya membereskannya.
            if (enc.exists() && !plain.exists()) Mode.ENCRYPTED else Mode.PLAIN
        }
    }

    private fun removeAll(base: File) = SUFFIXES.forEach { File(base.path + it).delete() }

    private fun renameAll(base: File, to: File) = SUFFIXES.forEach { s ->
        val f = File(base.path + s)
        if (f.exists()) {
            val target = File(to.path + s)
            target.delete()
            f.renameTo(target)
        }
    }
}
