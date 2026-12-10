package com.example.moneymanager

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.Box
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Penanda "pengguna sedang di aplikasi lain (kamera/galeri) untuk scan nota". Selama penanda aktif (maks. 3 menit) aplikasi tidak
 * mengunci ulang diri saat kembali: kamera sering membuat Activity dibuat ulang, dan layar kunci yang menggantikan form
 * membuat hasil foto kehilangan tujuan. Penanda dihapus begitu hasil diterima, dan hanya dipasang lewat tombol Foto nota/Galeri.
 */
object ExternalPick {
    private const val PREFS = "drack_ext_pick"
    private const val WINDOW_MS = 180_000L
    fun begin(ctx: android.content.Context) { ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putLong("at", System.currentTimeMillis()).apply() }
    fun end(ctx: android.content.Context) { ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().remove("at").apply() }
    fun active(ctx: android.content.Context): Boolean {
        val at = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getLong("at", 0L)
        return at > 0 && System.currentTimeMillis() - at in 0..WINDOW_MS
    }
}

/** Hasil baca nota dari Worker Klepon (Gemini). Selalu diperiksa pengguna sebelum disimpan. */
data class ScannedReceipt(val merchant: String, val total: Long, val date: String, val category: String, val items: List<String>)

/**
 * Tanggal dari nota → epoch ms, hanya bila masuk akal: tidak di masa depan dan paling lama 31 hari lalu.
 * Nota tidak membawa jam yang bisa dipercaya, jadi jamnya memakai jam saat ini (bukan tengah hari) agar transaksi
 * hari ini tercatat di jam pemindaian dan tidak terselip di tengah daftar. Tanggal tetap bisa diubah pengguna.
 */
fun receiptDateMillis(date: String, now: Long = System.currentTimeMillis(), zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long? {
    val d = runCatching { java.time.LocalDate.parse(date) }.getOrNull() ?: return null
    val nowZ = java.time.Instant.ofEpochMilli(now).atZone(zone)
    val t = d.atTime(nowZ.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    return t.takeIf { it <= now && it >= now - 31L * 24 * 3600 * 1000 }
}

/**
 * Kategori nota (daftar Worker) → kategori milik pengguna. Urutan: (1) kata kunci/sinonim dari kategori Worker, (2) nama kategori
 * pengguna yang muncul di nama toko atau barang di nota (mis. "Bensin" untuk struk SPBU), (3) kategori "Lain"; null bila tak ada.
 */
fun <T> matchReceiptCategory(receiptCategory: String, options: List<T>, nameOf: (T) -> String, hint: String = ""): T? {
    val keys = when (receiptCategory) {
        "Makanan & Minuman" -> listOf("makan", "minum", "food", "kuliner", "resto", "kafe", "jajan")
        "Kebutuhan Rumah Tangga" -> listOf("rumah", "belanja", "kebutuhan", "dapur", "harian", "groceries", "supermarket")
        "Tagihan" -> listOf("tagih", "bill", "listrik", "pulsa", "internet", "langganan")
        "Transportasi" -> listOf("transport", "bensin", "bbm", "motor", "mobil", "parkir", "ojek", "kendaraan")
        "Kesehatan" -> listOf("sehat", "kesehatan", "apotek", "obat", "medis", "dokter")
        "Hiburan" -> listOf("hibur", "film", "game", "nonton", "wisata", "rekreasi")
        else -> emptyList()
    }
    for (k in keys) options.firstOrNull { nameOf(it).contains(k, ignoreCase = true) }?.let { return it }
    val h = hint.lowercase()
    if (h.isNotBlank()) options.filter { nameOf(it).trim().length >= 4 && h.contains(nameOf(it).trim().lowercase()) }
        .maxByOrNull { nameOf(it).length }?.let { return it }
    return options.firstOrNull { nameOf(it).trim().equals("lain", true) || nameOf(it).contains("lainnya", true) || nameOf(it).trim().equals("lain-lain", true) }
}

/** Kecilkan foto (sisi terpanjang 1280px, JPEG) sampai base64-nya muat batas Worker (~560KB). */
private fun shrink(context: android.content.Context, uri: Uri): String {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2560) sample *= 2
    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        ?: throw IllegalStateException(tr("Foto tidak bisa dibuka."))
    val k = minOf(1f, 1280f / maxOf(bmp.width, bmp.height))
    var scaled = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true) else bmp
    // Foto kamera menyimpan arah putar di EXIF; BitmapFactory mengabaikannya, jadi putar sendiri agar nota tegak
    val degrees = runCatching {
        context.contentResolver.openInputStream(uri)?.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)
    if (degrees != 0f) scaled = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, android.graphics.Matrix().apply { postRotate(degrees) }, true)
    for (q in intArrayOf(80, 65, 50, 35)) {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (b64.length <= 560_000) return b64
    }
    throw IllegalStateException(tr("Foto terlalu besar. Coba foto lebih dekat."))
}

/**
 * Token akun untuk Worker. Setelah kamera, aplikasi sering dibuat ulang dan sesi login masih dipulihkan dari penyimpanan
 * (status Initializing) saat hasil foto tiba: tunggu sampai status akhir (maks. 10 detik) sebelum menyimpulkan "belum masuk".
 */
private suspend fun accessToken(): String? {
    Supa.client.auth.currentAccessTokenOrNull()?.let { return it }
    kotlinx.coroutines.withTimeoutOrNull(10_000L) {
        Supa.client.auth.sessionStatus.first { it !is io.github.jan.supabase.auth.status.SessionStatus.Initializing }
    }
    return Supa.client.auth.currentAccessTokenOrNull()
}

private suspend fun scanReceipt(context: android.content.Context, uri: Uri): ScannedReceipt {
    val token = accessToken() ?: throw IllegalStateException(tr("Masuk untuk memakai scan nota."))
    val image = withContext(Dispatchers.IO) { shrink(context, uri) }
    val body = JSONObject().put("mode", "receipt").put("mime", "image/jpeg").put("image", image)
    val text = withTimeout(40_000L) {
        withContext(Dispatchers.IO) {
            val conn = java.net.URL("https://drack.site/api/klepon").openConnection() as java.net.HttpURLConnection
            try {
                conn.requestMethod = "POST"; conn.connectTimeout = 10_000; conn.readTimeout = 40_000; conn.doOutput = true
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            } finally { conn.disconnect() }
        }
    }
    val root = JSONObject(text.ifBlank { "{}" })
    root.optJSONObject("error")?.let { throw IllegalStateException(it.optString("message", tr("Nota tidak terbaca."))) }
    val r = root.optJSONObject("receipt") ?: throw IllegalStateException(tr("Nota tidak terbaca."))
    val items = r.optJSONArray("items")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.orEmpty()
    return ScannedReceipt(r.optString("merchant"), r.optLong("total"), r.optString("date"), r.optString("category", "Lainnya"), items)
}

/** Tombol "Foto nota" (membuka kamera langsung) dan "Galeri": hasil dibaca Klepon lalu [onResult] mengisi form. */
@Composable
fun ScanReceiptButton(modifier: Modifier = Modifier, compact: Boolean = false, onResult: (ScannedReceipt) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    // Berkas foto selalu sama; tidak disimpan di state karena Activity bisa dibuat ulang saat kamera terbuka (HP RAM kecil)
    fun shotFile() = java.io.File(context.filesDir, "scans").apply { mkdirs() }.let { java.io.File(it, "nota.jpg") }
    fun read(uri: Uri, cleanup: java.io.File? = null) {
        busy = true; error = null
        scope.launch {
            try { onResult(scanReceipt(context, uri)) }
            catch (e: Exception) { error = e.message ?: tr("Nota tidak terbaca.") }
            finally { busy = false; cleanup?.delete() }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> ExternalPick.end(context); if (uri != null) read(uri) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = shotFile()
        ExternalPick.end(context)
        scope.launch {
            // Sebagian aplikasi kamera (mis. di HP Oppo/Xiaomi) mengembalikan "batal" padahal foto sudah tersimpan,
            // atau baru selesai menulis berkas sesaat setelahnya: periksa berkas langsung, bukan hanya hasil kamera.
            var waited = 0
            while (f.length() <= 0 && waited < 1500) { kotlinx.coroutines.delay(150); waited += 150 }
            if (f.length() > 0) read(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f), f)
            else {
                f.delete()
                error = if (ok) tr("Foto tidak tersimpan. Coba lagi atau pakai Galeri.") else tr("Foto belum diambil. Coba lagi atau pakai Galeri.")
            }
        }
    }
    if (compact) {
        var menu by remember { mutableStateOf(false) }
        LaunchedEffect(error) { error?.let { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show(); error = null } }
        Box(modifier) {
            QuickRoundButton(null, tr("Foto nota"), "btn_scan_receipt", loading = busy, enabled = !busy, emoji = "📷") { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = DialogSurface) {
                DropdownMenuItem(text = { Text(tr("Foto nota")) }, modifier = Modifier.testTag("btn_scan_camera"), onClick = {
                    menu = false
                    val f = shotFile().apply { delete() }
                    ExternalPick.begin(context)
                    try { camera.launch(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)) }
                    catch (e: Exception) { ExternalPick.end(context); error = tr("Kamera tidak bisa dibuka. Pakai Galeri.") }
                })
                DropdownMenuItem(text = { Text(tr("Galeri")) }, modifier = Modifier.testTag("btn_scan_gallery"), onClick = { menu = false; ExternalPick.begin(context); gallery.launch("image/*") })
            }
        }
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CapsuleAction(text = if (busy) tr("Membaca nota…") else tr("Foto nota"), enabled = !busy, modifier = Modifier.weight(1f).testTag("btn_scan_receipt"), onClick = {
                val f = shotFile().apply { delete() }
                ExternalPick.begin(context)
                try { camera.launch(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)) }
                catch (e: Exception) { ExternalPick.end(context); error = tr("Kamera tidak bisa dibuka. Pakai Galeri.") }
            })
            CapsuleAction(text = tr("Galeri"), enabled = !busy, modifier = Modifier.weight(1f).testTag("btn_scan_gallery"), onClick = { ExternalPick.begin(context); gallery.launch("image/*") })
        }
        error?.let { Text(it, color = appExpenseColor(), fontSize = 12.sp) }
    }
}
