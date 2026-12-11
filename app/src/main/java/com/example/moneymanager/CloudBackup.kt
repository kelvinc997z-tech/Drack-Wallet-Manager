package com.example.moneymanager

import android.content.Context
import android.os.Build
import android.util.Base64
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Cadangan Cloud DRACK: salinan data (snapshot) per akun di database Firestore aplikasi.
 *
 * - Tempat: `users/{uid}/backups/{id}` (ringkasan) + `parts/{n}` (isi, gzip + base64, dipecah ≤ 700 rb karakter
 *   karena batas 1 MiB per dokumen Firestore). Hanya pemilik akun yang bisa membaca/menghapus; cadangan tidak bisa
 *   diubah setelah dibuat (aturan Firestore).
 * - Berbeda dari sinkronisasi langsung: cadangan adalah titik pemulihan. Bila data terhapus tidak sengaja
 *   (dan penghapusan ikut tersinkron), data bisa dikembalikan dari cadangan.
 * - Pemulihan wajib dikonfirmasi dengan kata sandi akun ([confirmPassword]).
 */
object CloudBackup {
    /** Jumlah cadangan yang disimpan per akun; yang lebih lama dihapus otomatis. */
    const val KEEP = 10
    private const val PART_CHARS = 700_000
    private const val MAX_PARTS = 20
    /** Selang cadangan otomatis: tiap 4 jam. */
    const val AUTO_INTERVAL_HOURS = 4L
    private const val AUTO_INTERVAL_MS = AUTO_INTERVAL_HOURS * 60 * 60 * 1000
    private const val NETWORK_TIMEOUT_MS = 60_000L
    private const val PREFS = "drack_cloud_backup"

    private val lock = Mutex()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    data class Backup(
        val id: String,
        val createdAt: Long,
        val device: String,
        val sizeBytes: Long,
        val parts: Int,
        val txCount: Long,
        val accountCount: Long,
    )

    class BackupException(message: String) : Exception(message)

    // ---------------- status lokal (per perangkat) ----------------
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun autoEnabled(c: Context): Boolean = prefs(c).getBoolean("auto", true)
    fun setAutoEnabled(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("auto", on).apply()
        CloudBackupWorker.sync(c, on)
    }
    private fun lastHash(c: Context): String? = prefs(c).getString("hash_${uid() ?: "-"}", null)
    fun lastBackupAt(c: Context): Long = prefs(c).getLong("last_${uid() ?: "-"}", 0L)
    private fun markBackedUp(c: Context) = prefs(c).edit().putLong("last_${uid() ?: "-"}", System.currentTimeMillis()).apply()

    // ---------------- akun & database ----------------
    private fun uid(): String? = Supa.currentUser()?.uid
    fun signedInEmail(): String? = Supa.currentUser()?.email
    val isSignedIn: Boolean get() = uid() != null

    private fun requireUid(): String = uid() ?: throw BackupException(tr("Masuk dengan email terlebih dulu untuk memakai Cadangan Cloud."))

    private suspend fun <T> net(block: suspend () -> T): T = try {
        withTimeout(NETWORK_TIMEOUT_MS) { block() }
    } catch (_: TimeoutCancellationException) {
        throw BackupException(tr("Koneksi internet terlalu lambat atau terputus. Coba lagi."))
    } catch (e: PostgrestRestException) {
        throw BackupException(
            if (e.code == "42501" || e.statusCode == 401 || e.statusCode == 403) tr("Akses database ditolak. Keluar lalu masuk lagi.")
            else tr("Gagal menghubungi database: {0}", e.message)
        )
    } catch (e: HttpRequestException) {
        throw BackupException(tr("Tidak ada koneksi internet."))
    }

    // ---------------- kompresi ----------------
    private fun gzipBase64(text: String): String {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun gunzipBase64(data: String): String =
        GZIPInputStream(ByteArrayInputStream(Base64.decode(data, Base64.NO_WRAP))).use { it.readBytes().toString(Charsets.UTF_8) }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    // ---------------- operasi ----------------

    /** Membuat cadangan baru dari data di HP ini, lalu menghapus cadangan lama di luar [KEEP] terbaru. */
    suspend fun backupNow(c: Context): Backup = backupInternal(c, onlyIfChanged = false)!!

    /** Hash isi data tanpa cap waktu ekspor, untuk melewati cadangan otomatis bila data tidak berubah. */
    private fun contentHash(json: String): String {
        val o = JSONObject(json)
        o.remove("exported_at"); o.remove("date_formatted")
        return sha256(o.toString())
    }

    /** Null bila [onlyIfChanged] dan data sama dengan cadangan terakhir dari HP ini. */
    private suspend fun backupInternal(c: Context, onlyIfChanged: Boolean): Backup? = lock.withLock {
        val u = requireUid()
        val json = GoogleDriveBackupManager.createBackupPayload(c)
        val hash = contentHash(json)
        if (onlyIfChanged && hash == lastHash(c) && lastBackupAt(c) > 0L) return@withLock null
        val meta = JSONObject(json)
        val encoded = withContext(Dispatchers.Default) { gzipBase64(json) }
        val chunks = encoded.chunked(PART_CHARS)
        if (chunks.size > MAX_PARTS) throw BackupException(tr("Data terlalu besar untuk satu cadangan cloud. Pakai ekspor file."))
        val id = System.currentTimeMillis().toString() + "_" + UUID.randomUUID().toString().take(8)
        val device = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80)
        net {
            Supa.client.from("backups").insert(buildJsonObject {
                put("user_id", u); put("id", id); put("device", device)
                put("schema", meta.optInt("schema_version", 2)); put("format", "gzip-base64")
                put("size_bytes", json.toByteArray(Charsets.UTF_8).size); put("parts", chunks.size)
                put("accounts", meta.optJSONArray("accounts")?.length() ?: 0)
                put("pockets", meta.optJSONArray("pockets")?.length() ?: 0)
                put("categories", meta.optJSONArray("categories")?.length() ?: 0)
                put("transactions", meta.optJSONArray("transactions")?.length() ?: 0)
                put("sha256", sha256(encoded))
            })
            try {
                chunks.forEachIndexed { i, part ->
                    Supa.client.from("backup_parts").insert(buildJsonObject { put("user_id", u); put("backup_id", id); put("idx", i); put("data", part) })
                }
            } catch (e: Exception) {
                // Cadangan setengah jadi tidak boleh tertinggal di daftar
                runCatching { Supa.client.from("backups").delete { filter { eq("user_id", u); eq("id", id) } } }
                throw e
            }
        }
        markBackedUp(c)
        prefs(c).edit().putString("hash_$u", hash).apply()
        runCatching { list(c).drop(KEEP).forEach { delete(c, it) } }
        Backup(id, System.currentTimeMillis(), device, json.length.toLong(), chunks.size,
            (meta.optJSONArray("transactions")?.length() ?: 0).toLong(), (meta.optJSONArray("accounts")?.length() ?: 0).toLong())
    }

    /** Daftar cadangan akun ini, terbaru dulu. */
    suspend fun list(@Suppress("UNUSED_PARAMETER") c: Context): List<Backup> {
        val u = requireUid()
        val rows = net {
            Supa.client.from("backups").select(Columns.list("id", "created_at", "device", "size_bytes", "parts", "transactions", "accounts")) {
                filter { eq("user_id", u) }
                order("created_at", Order.DESCENDING)
                limit(50)
            }.decodeList<JsonObject>()
        }
        fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
        fun JsonObject.l(k: String) = (this[k] as? JsonPrimitive)?.longOrNull ?: 0L
        return rows.map { r ->
            Backup(
                id = r.s("id").orEmpty(),
                createdAt = r.s("created_at")?.let { runCatching { java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() } ?: 0L,
                device = r.s("device").orEmpty(),
                sizeBytes = r.l("size_bytes"),
                parts = ((r["parts"] as? JsonPrimitive)?.intOrNull ?: 0),
                txCount = r.l("transactions"),
                accountCount = r.l("accounts"),
            )
        }
    }

    /** Memulihkan satu cadangan ke database lokal (lalu ikut tersinkron ke akun). Panggil hanya setelah [confirmPassword]. */
    suspend fun restore(c: Context, backup: Backup): Result<BackupStats> = try {
        val u = requireUid()
        val (encoded, expected) = net {
            val meta = Supa.client.from("backups").select(Columns.list("parts", "sha256")) {
                filter { eq("user_id", u); eq("id", backup.id) }
            }.decodeList<JsonObject>().firstOrNull() ?: throw BackupException(tr("Cadangan tidak ditemukan."))
            val parts = (meta["parts"] as? JsonPrimitive)?.intOrNull ?: 0
            val rows = Supa.client.from("backup_parts").select(Columns.list("idx", "data")) {
                filter { eq("user_id", u); eq("backup_id", backup.id) }
                order("idx", Order.ASCENDING)
            }.decodeList<JsonObject>()
            val byIdx = rows.associate { ((it["idx"] as? JsonPrimitive)?.intOrNull ?: -1) to (it["data"] as? JsonPrimitive)?.contentOrNull }
            val text = StringBuilder()
            for (i in 0 until parts) text.append(byIdx[i] ?: throw BackupException(tr("Cadangan rusak (bagian {0} hilang).", i + 1)))
            text.toString() to (meta["sha256"] as? JsonPrimitive)?.contentOrNull
        }
        if (expected != null && expected != sha256(encoded)) throw BackupException(tr("Cadangan rusak (checksum tidak cocok)."))
        val json = withContext(Dispatchers.Default) { gunzipBase64(encoded) }
        GoogleDriveBackupManager.restoreFromInputStream(c, json.byteInputStream(Charsets.UTF_8))
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Menghapus cadangan (bagiannya ikut terhapus lewat foreign key). */
    suspend fun delete(@Suppress("UNUSED_PARAMETER") c: Context, backup: Backup) {
        val u = requireUid()
        net { Supa.client.from("backups").delete { filter { eq("user_id", u); eq("id", backup.id) } } }
    }

    /**
     * Konfirmasi pemilik akun sebelum memulihkan: kata sandi akun diperiksa ulang oleh Supabase Auth.
     */
    suspend fun confirmPassword(password: String) {
        val email = Supa.currentUser()?.email ?: throw BackupException(tr("Masuk dengan email terlebih dulu."))
        try {
            // Masuk ulang dengan kata sandi yang sama = konfirmasi pemilik akun (sesi tetap akun yang sama)
            withTimeout(30_000) { Supa.client.auth.signInWith(Email) { this.email = email; this.password = password } }
        } catch (_: TimeoutCancellationException) {
            throw BackupException(tr("Koneksi internet terlalu lambat. Coba lagi."))
        } catch (e: AuthRestException) {
            throw BackupException(if (e.error.startsWith("over_")) tr("Terlalu banyak percobaan. Tunggu beberapa menit lalu coba lagi.") else tr("Kata sandi salah."))
        } catch (_: HttpRequestException) {
            throw BackupException(tr("Tidak ada koneksi internet."))
        }
    }

    /**
     * Satu putaran cadangan otomatis (dipanggil [CloudBackupWorker] tiap 4 jam dan saat aplikasi ke latar belakang).
     * Dilewati bila belum masuk akun, dimatikan pengguna, belum ada transaksi, atau data tidak berubah.
     * Mengembalikan false bila gagal dan perlu dicoba lagi.
     */
    suspend fun autoBackupRun(app: Context): Boolean {
        if (!autoEnabled(app)) return true
        // Tunggu sesi tersimpan dimuat (proses latar belakang baru mulai)
        withTimeoutOrNull(15_000) {
            Supa.client.auth.sessionStatus.first { it !is io.github.jan.supabase.auth.status.SessionStatus.Initializing }
        }
        if (!isSignedIn) return true
        if (System.currentTimeMillis() - lastBackupAt(app) < AUTO_INTERVAL_MS - 10 * 60 * 1000) return true
        return try {
            if (AppDb.build(app).dao().txsOnce().isEmpty()) return true
            backupInternal(app, onlyIfChanged = true)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Cadangan otomatis saat aplikasi ke latar belakang bila sudah lewat 4 jam (cadangan latar belakang ditangani [CloudBackupWorker]). */
    fun autoBackupIfDue(context: Context) {
        val app = context.applicationContext
        if (!isSignedIn || !autoEnabled(app)) return
        if (System.currentTimeMillis() - lastBackupAt(app) < AUTO_INTERVAL_MS) return
        appScope.launch { autoBackupRun(app) }
    }
}
