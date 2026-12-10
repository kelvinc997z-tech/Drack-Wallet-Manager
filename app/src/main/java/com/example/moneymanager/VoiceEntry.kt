package com.example.moneymanager

import androidx.compose.runtime.LaunchedEffect
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TransactionType
import com.example.voice.VoiceTransactionParser

/** Hasil ucapan yang sudah diurai. [amount] 0 bila nominal tidak terdengar (jangan menimpa isian pengguna). */
data class VoiceDraft(val heard: String, val title: String, val amount: Long, val income: Boolean, val category: String)

fun parseVoiceDraft(text: String): VoiceDraft {
    val r = VoiceTransactionParser.parse(text)
    return VoiceDraft(
        heard = r.rawText,
        title = r.title,
        amount = if (r.isParsedSuccessfully) Math.round(r.amount) else 0L,
        income = r.type == TransactionType.INCOME,
        category = r.category
    )
}

/**
 * Kategori hasil tebakan suara → salah satu pilihan di form (kata kunci nama, tanpa membedakan huruf besar);
 * null bila tak ada yang cocok, supaya pilihan pengguna tidak ditimpa.
 */
fun <T> matchVoiceCategory(parsed: String, options: List<T>, nameOf: (T) -> String): T? {
    val keys = when (parsed) {
        "Makanan & Minuman" -> listOf("makan", "minum")
        "Transportasi" -> listOf("transport")
        "Tagihan & Utilitas" -> listOf("tagih", "utilit")
        "Belanja" -> listOf("belanja", "rumah")
        "Hiburan & Rekreasi" -> listOf("hibur")
        "Kesehatan" -> listOf("kesehatan")
        "Pendidikan" -> listOf("didik", "sekolah")
        "Keluarga & Anak" -> listOf("keluarga", "anak", "rumah")
        "Gaji & Upah" -> listOf("gaji")
        "Bonus & THR" -> listOf("bonus", "thr")
        "Bisnis & Penjualan" -> listOf("usaha", "bisnis", "jual")
        "Investasi & Dividen" -> listOf("invest", "dividen")
        "Hadiah & Hibah" -> listOf("hadiah", "hibah")
        else -> return null
    }
    for (k in keys) options.firstOrNull { nameOf(it).contains(k, ignoreCase = true) }?.let { return it }
    return null
}

/**
 * Tombol "catat dengan suara": memakai pengenal suara bawaan HP (tanpa izin mikrofon sendiri).
 * Hasil hanya mengisi form; pengguna tetap bisa mengubah kategori dan nominal sebelum menyimpan.
 */
@Composable
fun VoiceEntryButton(modifier: Modifier = Modifier, compact: Boolean = false, onResult: (VoiceDraft) -> Unit) {
    var heard by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = if (res.resultCode == Activity.RESULT_OK)
            res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        else ""
        if (text.isNotBlank()) {
            error = null; heard = text
            onResult(parseVoiceDraft(text))
        } else if (res.resultCode == Activity.RESULT_OK) error = tr("Suara tidak terdengar. Coba lagi.")
    }
    if (compact) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(error) { error?.let { android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_SHORT).show(); error = null } }
        QuickRoundButton(null, tr("Suara"), "btn_voice_entry", accent = true, modifier = modifier, emoji = "🎤") {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, tr("Contoh: beli kopi 25 ribu"))
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                try { launcher.launch(intent) }
                catch (e: ActivityNotFoundException) { error = tr("HP ini tidak punya pengenal suara.") }
        }
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CapsuleAction(text = tr("🎤 Suara"), modifier = Modifier.weight(1f).testTag("btn_voice_entry"), onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, tr("Contoh: beli kopi 25 ribu"))
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                try { launcher.launch(intent) }
                catch (e: ActivityNotFoundException) { error = tr("HP ini tidak punya pengenal suara.") }
            })
        }
        heard?.let { Text(tr("Terdengar: {0}", it), color = Dim, fontSize = 11.sp) }
        error?.let { Text(it, color = appExpenseColor(), fontSize = 12.sp) }
    }
}

/** Tombol kapsul tonal untuk aksi cepat di form catat (suara, foto nota, galeri). */
@Composable
fun CapsuleAction(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier
            .height(44.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
            .background(Hairline.copy(alpha = if (enabled) 0.07f else 0.04f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(text, color = if (enabled) appTextPrimary() else Dim, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
    }
}
