package com.example.moneymanager

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig

/**
 * Catatan rilis per versionCode. Tambahkan satu entri setiap kali merilis versi baru (versionCode harus naik).
 * Pengguna yang melompati beberapa versi melihat gabungan semua versi di antaranya.
 */
private val RELEASE_NOTES: Map<Int, Pair<String, List<String>>> = sortedMapOf(
    3 to ("1.1.0" to listOf(
        "Belanja pasangan: tiap barang punya harga, kategori, dan subkategori (boleh diketik sendiri). Saat dicentang, otomatis masuk ke pengeluaran Kas Bersama.",
        "Scan nota: foto nota dibaca Klepon dan mengisi form pengeluaran, di pengeluaran pribadi maupun pasangan.",
        "Tema Thumbelina memakai latar foto bunga.",
    )),
    4 to ("1.1.1" to listOf(
        "Pembaruan di dalam aplikasi: unduh dan pasang versi baru langsung dari dialog pembaruan, dengan pemeriksaan keaslian file.",
    )),
    5 to ("1.1.2" to listOf(
        "Catatan pembaruan: setelah aplikasi diperbarui, daftar yang baru tampil sekali seperti ini.",
        "Unduhan pembaruan selalu mengambil berkas versi yang benar.",
    )),
)

private const val PREFS = "drack_update"
private const val KEY_SEEN = "seen_version_code"
/** versionCode rilis terakhir sebelum fitur ini ada (1.0.0). */
private const val LEGACY_CODE = 2

/** Catatan untuk versi yang belum dilihat pengguna; kosong bila pemasangan baru atau tidak ada yang baru. */
private fun pendingNotes(context: Context): List<Pair<String, List<String>>> {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val current = BuildConfig.VERSION_CODE
    var seen = prefs.getInt(KEY_SEEN, 0)
    if (seen == 0) {
        // Belum pernah tercatat: pemasangan baru (tidak ditampilkan) atau pembaruan dari versi lama
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        seen = if (pi.lastUpdateTime > pi.firstInstallTime) LEGACY_CODE else current
    }
    return RELEASE_NOTES.filterKeys { it in (seen + 1)..current }.values.toList()
}

private fun markSeen(context: Context) =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SEEN, BuildConfig.VERSION_CODE).apply()

/** Dialog "Yang baru" sekali setelah aplikasi diperbarui. */
@Composable
fun WhatsNewPrompt() {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(pendingNotes(context)) }
    if (notes.isEmpty()) { markSeen(context); return }
    AlertDialog(
        onDismissRequest = { markSeen(context); notes = emptyList() },
        title = { Text(tr("Yang baru di DRACK Wallet")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                notes.reversed().forEach { (version, items) ->
                    Text(tr("Versi {0}", version), fontSize = 14.sp)
                    items.forEach { Text("• " + tr(it), fontSize = 13.sp) }
                    Spacer(Modifier.height(10.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = { markSeen(context); notes = emptyList() }) { Text(tr("Mengerti")) } }
    )
}
