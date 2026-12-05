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
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Rilis terbaru dari https://dl.drack.site/latest.json (ditulis oleh workflow release-apk). */
data class LatestRelease(val version: String, val versionCode: Int, val url: String)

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
            LatestRelease(j.getString("version"), j.getInt("versionCode"), url)
        } finally { conn.disconnect() }
    }.getOrNull()
}

/** Dialog "Versi baru tersedia" bila versionCode di server lebih besar. Pemasangan tetap lewat pemasang Android (kunci tanda tangan harus sama). */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    var latest by remember { mutableStateOf<LatestRelease?>(null) }
    LaunchedEffect(Unit) {
        val r = fetchLatest() ?: return@LaunchedEffect
        val skipped = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("skip", 0)
        if (r.versionCode > BuildConfig.VERSION_CODE && r.versionCode != skipped) latest = r
    }
    val r = latest ?: return
    AlertDialog(
        onDismissRequest = { latest = null },
        title = { Text(tr("Versi baru tersedia")) },
        text = { Text(tr("DRACK Wallet {0} siap diunduh. Data Anda tetap aman saat memperbarui.", r.version)) },
        confirmButton = {
            TextButton(onClick = {
                latest = null
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }) { Text(tr("Unduh")) }
        },
        dismissButton = {
            TextButton(onClick = {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("skip", r.versionCode).apply()
                latest = null
            }) { Text(tr("Lewati versi ini")) }
        }
    )
}
