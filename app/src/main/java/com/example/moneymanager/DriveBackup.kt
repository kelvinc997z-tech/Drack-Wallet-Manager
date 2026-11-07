package com.example.moneymanager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Backup ke Google Drive milik pengguna, di folder aplikasi tersembunyi (appDataFolder).
 *
 * - Izin yang diminta hanya `drive.appdata`: aplikasi TIDAK bisa melihat file lain di Drive pengguna,
 *   dan file cadangan tidak terlihat/terhapus tidak sengaja dari Drive.
 * - Otorisasi lewat Google Identity Services (AuthorizationClient); token akses pendek umurnya,
 *   tidak disimpan oleh aplikasi.
 * - Isi cadangan = format yang sama dengan file .json manual ([GoogleDriveBackupManager]).
 */
object DriveBackup {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
    private const val PREFS = "drack_drive_backup"
    /** Jumlah cadangan yang disimpan; yang lebih lama dihapus otomatis. */
    const val KEEP = 10
    /** Cadangan otomatis paling sering sekali sehari. */
    private const val AUTO_INTERVAL_MS = 24L * 60 * 60 * 1000

    private val lock = Mutex()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    data class BackupFile(val id: String, val name: String, val createdAt: Long, val sizeBytes: Long, val owner: String?)

    sealed interface Auth {
        data class Token(val value: String) : Auth
        /** Pengguna perlu memilih akun Google / menyetujui izin lewat layar Google. */
        data class NeedsConsent(val pendingIntent: PendingIntent) : Auth
    }

    class DriveException(message: String, val unauthorized: Boolean = false) : IOException(message)

    // ---------------- status lokal ----------------

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isConnected(context: Context): Boolean = prefs(context).getBoolean("connected", false)
    fun autoEnabled(context: Context): Boolean = prefs(context).getBoolean("auto", true)
    fun setAutoEnabled(context: Context, on: Boolean) = prefs(context).edit().putBoolean("auto", on).apply()
    fun lastBackupAt(context: Context): Long = prefs(context).getLong("last_backup_at", 0L)

    private fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    private fun currentEmail(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.email }.getOrNull()

    private fun markConnected(context: Context) {
        prefs(context).edit()
            .putBoolean("connected", true)
            .putString("owner_uid", currentUid() ?: "")
            .apply()
    }

    /** Memutus sambungan di perangkat ini (cadangan di Drive tetap ada). */
    fun disconnect(context: Context) {
        prefs(context).edit().clear().apply()
    }

    // ---------------- otorisasi ----------------

    private fun request(): AuthorizationRequest =
        AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()

    /** Meminta token akses. Bila izin belum pernah diberikan, kembalikan [Auth.NeedsConsent]. */
    suspend fun authorize(context: Context): Auth {
        val result = try {
            Identity.getAuthorizationClient(context).authorize(request()).await()
        } catch (e: Exception) {
            throw DriveException(
                "Layanan Google Play tidak dapat memberi izin Google Drive (${e.message ?: e.javaClass.simpleName}). " +
                    "Pastikan Google Play Services terbaru dan ada akun Google di HP ini."
            )
        }
        val pending = result.pendingIntent
        if (result.hasResolution() && pending != null) return Auth.NeedsConsent(pending)
        val token = result.accessToken ?: throw DriveException("Google tidak mengembalikan token akses.")
        markConnected(context)
        return Auth.Token(token)
    }

    /** Mengambil token dari hasil layar persetujuan Google. */
    fun tokenFromConsent(context: Context, data: Intent?): String {
        val result = try {
            Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        } catch (e: Exception) {
            throw DriveException("Izin Google Drive tidak diberikan.")
        }
        val token = result.accessToken ?: throw DriveException("Izin Google Drive tidak diberikan.")
        markConnected(context)
        return token
    }

    // ---------------- Drive REST v3 ----------------

    private fun authed(url: String, token: String) = Request.Builder().url(url).header("Authorization", "Bearer $token")

    private fun execute(req: Request): String = client.newCall(req).execute().use { res ->
        val body = res.body?.string().orEmpty()
        if (!res.isSuccessful) {
            val msg = runCatching { JSONObject(body).getJSONObject("error").optString("message") }.getOrNull()
            when (res.code) {
                401 -> throw DriveException("Sesi Google Drive kedaluwarsa, coba lagi.", unauthorized = true)
                403 -> throw DriveException(
                    if (msg?.contains("has not been used", true) == true || msg?.contains("disabled", true) == true)
                        "Google Drive API belum diaktifkan di Google Cloud project aplikasi ini."
                    else "Akses Google Drive ditolak${msg?.let { ": $it" } ?: ""}."
                )
                404 -> throw DriveException("File cadangan tidak ditemukan di Drive.")
                else -> throw DriveException("Google Drive error ${res.code}${msg?.let { ": $it" } ?: ""}")
            }
        }
        body
    }

    private fun parseTime(rfc3339: String): Long = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .parse(rfc3339)!!.time
    }.getOrDefault(0L)

    suspend fun list(token: String): List<BackupFile> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode("trashed = false", "UTF-8")
        val fields = URLEncoder.encode("files(id,name,createdTime,size,appProperties)", "UTF-8")
        val order = URLEncoder.encode("createdTime desc", "UTF-8")
        val url = "$API?spaces=appDataFolder&q=$q&fields=$fields&orderBy=$order&pageSize=100"
        val files = JSONObject(execute(authed(url, token).get().build())).optJSONArray("files") ?: JSONArray()
        (0 until files.length()).map { i ->
            val f = files.getJSONObject(i)
            BackupFile(
                id = f.getString("id"),
                name = f.optString("name"),
                createdAt = parseTime(f.optString("createdTime")),
                sizeBytes = f.optString("size").toLongOrNull() ?: 0L,
                owner = f.optJSONObject("appProperties")?.optString("owner")?.takeIf { it.isNotBlank() }
            )
        }
    }

    private fun upload(token: String, json: String): BackupFile {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val meta = JSONObject().apply {
            put("name", "drack_wallet_backup_$stamp.json")
            put("mimeType", "application/json")
            put("parents", JSONArray().put("appDataFolder"))
            put("appProperties", JSONObject().apply { currentEmail()?.let { put("owner", it) } })
        }
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(json.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()
        val url = "$UPLOAD?uploadType=multipart&fields=id,name,createdTime,size"
        val f = JSONObject(execute(authed(url, token).post(body).build()))
        return BackupFile(f.getString("id"), f.optString("name"), parseTime(f.optString("createdTime")),
            f.optString("size").toLongOrNull() ?: json.length.toLong(), currentEmail())
    }

    suspend fun download(token: String, id: String): String = withContext(Dispatchers.IO) {
        execute(authed("$API/${URLEncoder.encode(id, "UTF-8")}?alt=media", token).get().build())
    }

    suspend fun delete(token: String, id: String) = withContext(Dispatchers.IO) {
        execute(authed("$API/${URLEncoder.encode(id, "UTF-8")}", token).delete().build())
        Unit
    }

    // ---------------- alur ----------------

    /** Membuat cadangan baru lalu menghapus cadangan lama di luar [KEEP] terbaru. */
    suspend fun backupNow(context: Context, token: String): BackupFile = lock.withLock {
        val json = GoogleDriveBackupManager.createBackupPayload(context)
        withContext(Dispatchers.IO) {
            val file = upload(token, json)
            prefs(context).edit().putLong("last_backup_at", System.currentTimeMillis()).apply()
            runCatching { list(token).drop(KEEP).forEach { delete(token, it.id) } }
            file
        }
    }

    /** Memulihkan satu cadangan dari Drive ke database lokal (lalu ikut tersinkron ke cloud). */
    suspend fun restore(context: Context, token: String, id: String): Result<BackupStats> {
        val json = try { download(token, id) } catch (e: Exception) { return Result.failure(e) }
        return GoogleDriveBackupManager.restoreFromInputStream(context, json.byteInputStream(Charsets.UTF_8))
    }

    /**
     * Cadangan otomatis tanpa interaksi: hanya bila sudah terhubung, sakelar otomatis aktif,
     * sudah lewat 24 jam, izin masih berlaku, dan akun aplikasi masih sama dengan saat menghubungkan
     * (agar data akun lain tidak masuk ke Drive pemilik sebelumnya).
     */
    fun autoBackupIfDue(context: Context) {
        val app = context.applicationContext
        if (!isConnected(app) || !autoEnabled(app)) return
        if (System.currentTimeMillis() - lastBackupAt(app) < AUTO_INTERVAL_MS) return
        val owner = prefs(app).getString("owner_uid", "") ?: ""
        if (owner != (currentUid() ?: "")) return
        appScope.launch {
            try {
                if (AppDb.build(app).dao().txsOnce().isEmpty()) return@launch
                val auth = authorize(app)
                if (auth is Auth.Token) backupNow(app, auth.value)
            } catch (_: Exception) {
                // Diam-diam: dicoba lagi saat aplikasi berikutnya ke latar belakang
            }
        }
    }
}
