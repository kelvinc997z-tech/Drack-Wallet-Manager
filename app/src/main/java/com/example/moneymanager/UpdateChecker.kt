package com.example.moneymanager

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Rilis terbaru dari https://dl.drack.site/latest.json (ditulis oleh workflow release-apk). */
data class LatestRelease(val version: String, val versionCode: Int, val url: String, val sha256: String)

private const val LATEST_URL = "https://dl.drack.site/latest.json"
private const val PREFS = "drack_update"

/** null bila gagal/tidak valid; URL unduhan wajib dari dl.drack.site agar JSON palsu tak bisa mengarahkan ke host lain. */
private suspend fun fetchLatest(): LatestRelease? = withContext(Dispatchers.IO) {
    runCatching {
        val conn = java.net.URL(LATEST_URL).openConnection() as java.net.HttpURLConnection
        try {
            conn.connectTimeout = 8_000; conn.readTimeout = 8_000
            if (conn.responseCode !in 200..299) return@runCatching null
            val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val url = j.getString("url")
            if (!url.startsWith("https://dl.drack.site/")) return@runCatching null
            LatestRelease(j.getString("version"), j.getInt("versionCode"), url, j.getString("sha256").lowercase())
        } finally { conn.disconnect() }
    }.getOrNull()
}

/** Unduh APK ke penyimpanan privat dan cocokkan sha256 dengan latest.json; file dihapus bila tidak cocok. */
private suspend fun downloadApk(context: Context, r: LatestRelease, onProgress: (Int) -> Unit): java.io.File = withContext(Dispatchers.IO) {
    val dir = java.io.File(context.filesDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
    val out = java.io.File(dir, "drack-wallet.apk")
    val md = java.security.MessageDigest.getInstance("SHA-256")
    val conn = java.net.URL(r.url).openConnection() as java.net.HttpURLConnection
    try {
        conn.connectTimeout = 10_000; conn.readTimeout = 20_000
        check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
        val total = conn.contentLengthLong
        var done = 0L
        conn.inputStream.use { input -> out.outputStream().use { os ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf); if (n < 0) break
                os.write(buf, 0, n); md.update(buf, 0, n); done += n
                if (total > 0) onProgress((done * 100 / total).toInt())
            }
        } }
    } finally { conn.disconnect() }
    val hex = md.digest().joinToString("") { "%02x".format(it) }
    if (hex != r.sha256) { out.delete(); throw IllegalStateException(tr("File unduhan tidak cocok. Coba lagi nanti.")) }
    out
}

/** Buka pemasang Android; bila izin "pasang dari sumber ini" belum ada, buka pengaturannya dulu. */
private fun installApk(context: Context, apk: java.io.File): Boolean {
    if (!context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return false
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    return true
}

/** Dialog "Versi baru tersedia" bila versionCode di server lebih besar. Unduh di dalam aplikasi, lalu pemasang Android meminta persetujuan (kunci tanda tangan harus sama). */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var latest by remember { mutableStateOf<LatestRelease?>(null) }
    var progress by remember { mutableStateOf<Int?>(null) }   // null = belum mengunduh
    var error by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf<java.io.File?>(null) }
    LaunchedEffect(Unit) {
        val r = fetchLatest() ?: return@LaunchedEffect
        val skipped = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("skip", 0)
        if (r.versionCode > BuildConfig.VERSION_CODE && r.versionCode != skipped) latest = r
    }
    val r = latest ?: return
    val busy = progress != null && ready == null && error == null
    fun start() {
        progress = 0; error = null
        scope.launch {
            try { ready = downloadApk(context, r) { progress = it }; installApk(context, ready!!) }
            catch (e: Exception) { error = e.message ?: tr("Unduhan gagal."); progress = null }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) latest = null },
        title = { Text(tr("Versi baru tersedia")) },
        text = {
            Text(when {
                busy -> tr("Mengunduh… {0}%", progress ?: 0)
                error != null -> error!!
                ready != null -> tr("Unduhan selesai. Tekan Pasang dan setujui di layar Android. Bila diminta izin, aktifkan lalu kembali ke sini.")
                else -> tr("DRACK Wallet {0} siap diunduh. Data Anda tetap aman saat memperbarui.", r.version)
            })
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { if (ready != null) installApk(context, ready!!) else start() }) {
                Text(if (ready != null) tr("Pasang") else if (error != null) tr("Coba lagi") else tr("Unduh"))
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("skip", r.versionCode).apply()
                latest = null
            }) { Text(tr("Lewati versi ini")) }
        }
    )
}
