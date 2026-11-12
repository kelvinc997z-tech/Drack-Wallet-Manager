package com.example.moneymanager

import android.content.Context
import android.os.Build
import android.util.Base64
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
    private const val AUTO_INTERVAL_MS = 24L * 60 * 60 * 1000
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
    fun setAutoEnabled(c: Context, on: Boolean) = prefs(c).edit().putBoolean("auto", on).apply()
    fun lastBackupAt(c: Context): Long = prefs(c).getLong("last_${uid() ?: "-"}", 0L)
    private fun markBackedUp(c: Context) = prefs(c).edit().putLong("last_${uid() ?: "-"}", System.currentTimeMillis()).apply()

    // ---------------- akun & database ----------------
    private fun uid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    fun signedInEmail(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.email }.getOrNull()
    val isSignedIn: Boolean get() = uid() != null

    private fun db(c: Context): FirebaseFirestore =
        try { FirebaseFirestore.getInstance(c.getString(R.string.firestore_database_id)) }
        catch (e: Exception) { throw BackupException(tr("Database tidak tersedia di perangkat ini.")) }

    private fun backups(c: Context) = run {
        val u = uid() ?: throw BackupException(tr("Masuk dengan email terlebih dulu untuk memakai Cadangan Cloud."))
        db(c).collection("users").document(u).collection("backups")
    }

    private suspend fun <T> net(block: suspend () -> T): T = try {
        withTimeout(NETWORK_TIMEOUT_MS) { block() }
    } catch (_: TimeoutCancellationException) {
        throw BackupException(tr("Koneksi internet terlalu lambat atau terputus. Coba lagi."))
    } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
        throw BackupException(
            if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED)
                tr("Akses database ditolak. Pastikan aturan Firestore terbaru sudah di-deploy.")
            else tr("Gagal menghubungi database: {0}", e.message)
        )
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
    suspend fun backupNow(c: Context): Backup = lock.withLock {
        val col = backups(c)
        val json = GoogleDriveBackupManager.createBackupPayload(c)
        val meta = JSONObject(json)
        val encoded = withContext(Dispatchers.Default) { gzipBase64(json) }
        val chunks = encoded.chunked(PART_CHARS)
        if (chunks.size > MAX_PARTS) throw BackupException(tr("Data terlalu besar untuk satu cadangan cloud. Pakai ekspor file."))
        val id = System.currentTimeMillis().toString() + "_" + UUID.randomUUID().toString().take(8)
        val ref = col.document(id)
        net {
            // Isi dulu, ringkasan terakhir: cadangan hanya muncul di daftar bila sudah lengkap
            chunks.forEachIndexed { i, part ->
                ref.collection("parts").document(i.toString()).set(mapOf("index" to i, "data" to part)).await()
            }
            ref.set(
                mapOf(
                    "id" to id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "device" to "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80),
                    "schema" to meta.optInt("schema_version", 2),
                    "format" to "gzip-base64",
                    "sizeBytes" to json.toByteArray(Charsets.UTF_8).size,
                    "parts" to chunks.size,
                    "accounts" to (meta.optJSONArray("accounts")?.length() ?: 0),
                    "pockets" to (meta.optJSONArray("pockets")?.length() ?: 0),
                    "categories" to (meta.optJSONArray("categories")?.length() ?: 0),
                    "transactions" to (meta.optJSONArray("transactions")?.length() ?: 0),
                    "sha256" to sha256(encoded),
                )
            ).await()
        }
        markBackedUp(c)
        runCatching { list(c).drop(KEEP).forEach { delete(c, it) } }
        Backup(id, System.currentTimeMillis(), "${Build.MANUFACTURER} ${Build.MODEL}", json.length.toLong(), chunks.size,
            (meta.optJSONArray("transactions")?.length() ?: 0).toLong(), (meta.optJSONArray("accounts")?.length() ?: 0).toLong())
    }

    /** Daftar cadangan akun ini, terbaru dulu. */
    suspend fun list(c: Context): List<Backup> {
        val snap = net { backups(c).orderBy("createdAt", Query.Direction.DESCENDING).limit(50).get(Source.SERVER).await() }
        return snap.documents.map { d ->
            Backup(
                id = d.id,
                createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                device = d.getString("device").orEmpty(),
                sizeBytes = d.getLong("sizeBytes") ?: 0L,
                parts = (d.getLong("parts") ?: 0L).toInt(),
                txCount = d.getLong("transactions") ?: 0L,
                accountCount = d.getLong("accounts") ?: 0L,
            )
        }
    }

    /** Memulihkan satu cadangan ke database lokal (lalu ikut tersinkron ke akun). Panggil hanya setelah [confirmPassword]. */
    suspend fun restore(c: Context, backup: Backup): Result<BackupStats> = try {
        val ref = backups(c).document(backup.id)
        val (encoded, expected) = net {
            val meta = ref.get(Source.SERVER).await()
            if (!meta.exists()) throw BackupException(tr("Cadangan tidak ditemukan."))
            val parts = (meta.getLong("parts") ?: 0L).toInt()
            val text = StringBuilder()
            for (i in 0 until parts) {
                val p = ref.collection("parts").document(i.toString()).get(Source.SERVER).await()
                text.append(p.getString("data") ?: throw BackupException(tr("Cadangan rusak (bagian {0} hilang).", i + 1)))
            }
            text.toString() to meta.getString("sha256")
        }
        if (expected != null && expected != sha256(encoded)) throw BackupException(tr("Cadangan rusak (checksum tidak cocok)."))
        val json = withContext(Dispatchers.Default) { gunzipBase64(encoded) }
        GoogleDriveBackupManager.restoreFromInputStream(c, json.byteInputStream(Charsets.UTF_8))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun delete(c: Context, backup: Backup) {
        val ref = backups(c).document(backup.id)
        net {
            ref.delete().await()
            for (i in 0 until maxOf(backup.parts, 1)) ref.collection("parts").document(i.toString()).delete().await()
        }
    }

    /**
     * Konfirmasi pemilik akun sebelum memulihkan: kata sandi akun diperiksa ulang oleh Firebase Auth
     * (verifikasi email OTP sementara ditunda).
     */
    suspend fun confirmPassword(password: String) {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: throw BackupException(tr("Masuk dengan email terlebih dulu."))
        val email = user.email ?: throw BackupException(tr("Akun ini tidak memakai email."))
        try {
            withTimeout(30_000) {
                user.reauthenticate(com.google.firebase.auth.EmailAuthProvider.getCredential(email, password)).await()
            }
        } catch (_: TimeoutCancellationException) {
            throw BackupException(tr("Koneksi internet terlalu lambat. Coba lagi."))
        } catch (_: com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
            throw BackupException(tr("Kata sandi salah."))
        } catch (_: com.google.firebase.FirebaseTooManyRequestsException) {
            throw BackupException(tr("Terlalu banyak percobaan. Tunggu beberapa menit lalu coba lagi."))
        } catch (e: com.google.firebase.FirebaseNetworkException) {
            throw BackupException(tr("Tidak ada koneksi internet."))
        }
    }

    /** Cadangan otomatis harian (saat aplikasi ke latar belakang), hanya bila masuk akun dan ada transaksi. */
    fun autoBackupIfDue(context: Context) {
        val app = context.applicationContext
        if (!isSignedIn || !autoEnabled(app)) return
        if (System.currentTimeMillis() - lastBackupAt(app) < AUTO_INTERVAL_MS) return
        appScope.launch {
            try {
                if (AppDb.build(app).dao().txsOnce().isEmpty()) return@launch
                backupNow(app)
            } catch (_: Exception) {
                // Diam-diam: dicoba lagi saat aplikasi berikutnya ke latar belakang
            }
        }
    }
}
