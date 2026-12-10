package com.example.moneymanager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import java.io.File

/** Pilihan avatar bawaan: maskot karakter + gradasi berinisial (sama dengan web). */
private class AvatarPreset(val id: String, val mascot: Int? = null, val grad: List<Color>? = null)
private val PRESETS = listOf(
    AvatarPreset("kucing", mascot = R.drawable.mascot_kucing), AvatarPreset("panda", mascot = R.drawable.mascot_panda), AvatarPreset("kelinci", mascot = R.drawable.mascot_kelinci),
    AvatarPreset("violet", grad = listOf(Color(0xFF6D4AE8), Color(0xFFC4B5FD))), AvatarPreset("ocean", grad = listOf(Color(0xFF0B5BBF), Color(0xFF7CC4F5))),
    AvatarPreset("sunset", grad = listOf(Color(0xFFE0573B), Color(0xFFFFC46B))), AvatarPreset("mint", grad = listOf(Color(0xFF1F9D6B), Color(0xFFA8F0D2))),
    AvatarPreset("grafit", grad = listOf(Color(0xFF2A2C30), Color(0xFF9A9CA1))),
)

/** Foto profil: "" = inisial, "a:<id>" = avatar bawaan, "photo" = foto unggahan (berkas di penyimpanan aplikasi, tidak dikirim ke server). */
object AvatarStore {
    var choice by mutableStateOf("")
        private set
    var photoVersion by mutableIntStateOf(0)
        private set
    private fun prefs(c: Context) = c.getSharedPreferences("avatar", Context.MODE_PRIVATE)
    private fun file(c: Context) = File(c.filesDir, "avatar.jpg")

    fun load(c: Context) { choice = prefs(c).getString("choice", "") ?: "" }
    fun set(c: Context, v: String) {
        choice = v; prefs(c).edit().putString("choice", v).apply()
        if (v != "photo") file(c).delete()
    }
    /** Pangkas persegi, kecilkan ke 256px, simpan JPEG. Gagal baca = pilihan tidak berubah. */
    fun savePhoto(c: Context, uri: Uri) {
        val src = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val opt = BitmapFactory.Options().apply { inSampleSize = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / 512) }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opt) }
        }.getOrNull() ?: return
        val s = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - s) / 2, (src.height - s) / 2, s, s)
        val out = Bitmap.createScaledBitmap(sq, 256, 256, true)
        file(c).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        photoVersion++; set(c, "photo")
    }
    fun photo(c: Context): Bitmap? = file(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
}

/** Isi lingkaran avatar: foto, avatar bawaan, atau huruf inisial. */
@Composable
fun AvatarContent(initial: String, size: Dp, preset: String = AvatarStore.choice, initialColor: Color = Ink) {
    val ctx = LocalContext.current
    val a = if (preset.startsWith("a:")) PRESETS.firstOrNull { it.id == preset.removePrefix("a:") } else null
    when {
        preset == "photo" -> {
            val bmp = remember(AvatarStore.photoVersion) { AvatarStore.photo(ctx) }
            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
            else Text(initial, color = initialColor, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.ExtraBold)
        }
        a?.mascot != null -> Box(Modifier.size(size).clip(CircleShape).background(Color.White), Alignment.Center) { Image(painterResource(a.mascot), null, Modifier.size(size * 0.9f)) }
        a?.grad != null -> Box(Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(a.grad)), Alignment.Center) { Text(initial, color = Color.White, fontSize = (size.value * 0.44f).sp, fontWeight = FontWeight.ExtraBold) }
        else -> Text(initial, color = initialColor, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Pemilih foto profil: avatar bawaan, unggah dari galeri, hapus foto. Dipakai di dialog Ubah profil dan dialog avatar. */
@Composable
fun AvatarChooser(initial: String, onUploaded: () -> Unit = {}) {
    val ctx = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { AvatarStore.savePhoto(ctx, uri); onUploaded() } }
    val ids = listOf("") + PRESETS.map { "a:" + it.id }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ids.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { id ->
                    val on = AvatarStore.choice == id
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).border(if (on) 2.dp else 0.dp, if (on) Mint else Color.Transparent, CircleShape)
                            .pressScale(onClick = { AvatarStore.set(ctx, id) }),
                        Alignment.Center
                    ) { AvatarContent(initial, 42.dp, preset = id) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { pick.launch("image/*") }) { Text(tr("Unggah foto"), color = appIncomeColor(), fontWeight = FontWeight.Bold) }
            if (AvatarStore.choice == "photo") TextButton(onClick = { AvatarStore.set(ctx, "") }) { Text(tr("Hapus foto"), color = Dim) }
        }
    }
}

/** Dialog pilih foto profil (ketuk lingkaran avatar). */
@Composable
fun AvatarPickerDialog(initial: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = DialogSurface,
        title = { Text(tr("Foto profil"), color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Pilih avatar atau unggah foto. Foto disimpan di perangkat ini."), color = Dim, fontSize = 12.sp)
                AvatarChooser(initial, onUploaded = onDismiss)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Tutup"), color = Dim) } },
    )
}
