package com.example.moneymanager

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Desain "One island, every state" untuk pencatat otomatis dari notifikasi/SMS.
 * Semua bentuk di sini murni tampilan (tanpa logika bisnis) supaya mudah dites dan dipotret; urutan keadaannya
 * diatur oleh [CaptureIslandCenter] dan dipasang di root aplikasi lewat [CaptureIslandHost].
 *
 * Latar pulau selalu hitam (seperti Dynamic Island) di mode terang maupun gelap.
 */
object IslandPalette {
    val Black = Color(0xFF000000)
    val Card = Color(0xFF16161A)
    val Chip = Color(0xFF232328)
    val Blue = Color(0xFF3B82F6)
    val BlueSoft = Color(0xFF1E2A44)
    val Lime = Color(0xFFD4F58B)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF6B6B)
    val RedSoft = Color(0xFF3A1B1D)
    val Yellow = Color(0xFFF5B921)
    val TextDim = Color(0xFF9A9AA3)
}

enum class DetectKind { DEBIT, CREDIT, AUTOPAY }

/** Keadaan visual pulau. Sesuai urutan di gambar desain. */
sealed interface IslandState {
    /** Ikon bulat saja. */
    data object Minimal : IslandState
    /** Transaksi terdeteksi, nominal ringkas. */
    data class Detected(val kind: DetectKind, val amount: String) : IslandState
    /** Sudah dicatat. */
    data object Added : IslandState
    /** Ada tawaran lain yang menunggu. */
    data class ReviewLater(val count: Int) : IslandState
    /** Pembacaan kurang yakin: minta pengguna memeriksa nominal. */
    data object LowConfidence : IslandState
}

/** Isi kartu "Tambah pengeluaran" yang mengembang. */
data class IslandPrompt(
    val sourceLabel: String,
    val merchant: String,
    val amount: String,
    val isExpense: Boolean,
    val categoryName: String,
    val categoryIcon: ImageVector,
    val timeLabel: String,
    /** Kutipan pesan asli; hanya di memori selama kartu tampil, tidak disimpan. */
    val quote: String?,
    val hint: String?
)

/** Isi kartu "Ditambahkan ke ... · Urungkan". */
data class IslandConfirmed(
    val categoryName: String,
    val amount: String,
    /** Persen anggaran kategori terpakai; null bila kategori tidak punya anggaran. */
    val budgetPercent: Int?
)

// ───────────────────────── Angka gaya piksel (matriks titik 5×7) ─────────────────────────

private val PIXEL_GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    'R' to listOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
    'p' to listOf("00000", "00000", "11110", "10001", "10001", "11110", "10000"),
    '.' to listOf("0", "0", "0", "0", "0", "0", "1"),
    ',' to listOf("0", "0", "0", "0", "0", "1", "1"),
    '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    '+' to listOf("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
    ' ' to listOf("00", "00", "00", "00", "00", "00", "00")
)

/** Teks nominal bergaya matriks titik, digambar di Canvas (tanpa berkas font). */
@Composable
fun PixelAmount(text: String, color: Color = Color.White, dot: Dp = 3.dp, modifier: Modifier = Modifier) {
    val glyphs = remember(text) { text.mapNotNull { PIXEL_GLYPHS[it] } }
    val gap = 1f // jarak antar kolom glyph, dalam satuan titik
    val widthUnits = glyphs.sumOf { it[0].length + gap.toInt() }
    Canvas(modifier.size(dot * widthUnits, dot * 7).testTag("pixel_amount")) {
        val d = dot.toPx()
        var x = 0f
        glyphs.forEach { g ->
            g.forEachIndexed { row, line ->
                line.forEachIndexed { col, c ->
                    if (c == '1') drawRoundRect(
                        color, Offset(x + col * d + d * 0.06f, row * d + d * 0.06f),
                        Size(d * 0.88f, d * 0.88f), CornerRadius(d * 0.18f)
                    )
                }
            }
            x += (g[0].length + gap) * d
        }
    }
}

// ───────────────────────── Bagian kecil ─────────────────────────

@Composable
private fun IslandIcon(icon: ImageVector, tint: Color, bg: Color, size: Dp = 28.dp, iconSize: Dp = 16.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Logo "AI Budget" di kartu: persegi bulat biru dengan ikon kilau. */
@Composable
private fun AppBadge(size: Dp = 30.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(IslandPalette.Blue),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(size * 0.58f)) }
}

private val Pill = RoundedCornerShape(50)

/** Satu keadaan ringkas (pil hitam): ikon bulat di kiri, teks di kanan. */
@Composable
fun IslandPill(state: IslandState, modifier: Modifier = Modifier) {
    val P = IslandPalette
    when (state) {
        IslandState.Minimal -> Box(
            modifier.size(48.dp).clip(CircleShape).background(P.Black).padding(6.dp).testTag("island_minimal"),
            contentAlignment = Alignment.Center
        ) { AppBadge(34.dp) }

        is IslandState.Detected -> {
            val (icon, tint, bg) = when (state.kind) {
                DetectKind.DEBIT -> Triple(Icons.Rounded.AutoAwesome, Color.White, P.Blue)
                DetectKind.CREDIT -> Triple(Icons.Rounded.TrendingUp, Color(0xFF14230A), P.Lime)
                DetectKind.AUTOPAY -> Triple(Icons.Rounded.Sync, Color.White, P.Blue)
            }
            val amountColor = if (state.kind == DetectKind.CREDIT) P.Lime else Color.White
            PillRow(modifier, icon, tint, bg, state.amount, amountColor, "island_detected_${state.kind.name.lowercase()}")
        }

        IslandState.Added -> PillRow(modifier, Icons.Rounded.Check, Color(0xFF14230A), P.Lime, tr("Tercatat"), Color.White, "island_added", wide = false)
        is IslandState.ReviewLater -> PillRow(
            modifier, Icons.Rounded.Sell, Color.White, P.Chip,
            tr("{0} perlu ditinjau", state.count), Color.White, "island_review_later", wide = false
        )
        IslandState.LowConfidence -> PillRow(modifier, Icons.Rounded.Info, Color(0xFF3A2A00), P.Yellow, tr("Periksa nominal"), Color.White, "island_low_confidence", wide = false)
    }
}

@Composable
private fun PillRow(
    modifier: Modifier, icon: ImageVector, tint: Color, bg: Color, text: String, textColor: Color, tag: String,
    wide: Boolean = true
) {
    Row(
        modifier
            .then(if (wide) Modifier.widthIn(min = 220.dp) else Modifier)
            .height(52.dp)
            .clip(Pill)
            .background(IslandPalette.Black)
            .padding(start = 8.dp, end = 22.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(28.dp)
    ) {
        IslandIcon(icon, tint, bg, size = 36.dp, iconSize = 18.dp)
        Text(text, color = textColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Kartu mengembang "Tambah pengeluaran". */
@Composable
fun IslandExpandedPrompt(
    p: IslandPrompt,
    categories: List<Pair<String, String>>,
    onPickCategory: (String) -> Unit,
    onIgnore: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val P = IslandPalette
    var menu by remember { mutableStateOf(false) }
    Column(
        modifier.clip(RoundedCornerShape(40.dp)).background(P.Black).padding(horizontal = 18.dp, vertical = 18.dp)
            .testTag("island_prompt")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppBadge()
            Spacer(Modifier.width(10.dp))
            Text("DRACK", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            Text("· " + tr("dari {0}", p.sourceLabel), color = P.TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            val fg = if (p.isExpense) P.Red else P.Lime
            Row(
                Modifier.clip(Pill).background(if (p.isExpense) P.RedSoft else Color(0xFF1C2A10)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(fg))
                Spacer(Modifier.width(6.dp))
                Text(if (p.isExpense) tr("Debit") else tr("Kredit"), color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(p.merchant, color = Color(0xFFD6D6DB), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        PixelAmount(p.amount, dot = 3.5.dp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Row(
                    Modifier.clip(Pill).background(P.Chip).clickable { menu = true }
                        .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp).testTag("island_category_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IslandIcon(p.categoryIcon, Color(0xFF0B2A12), P.Green, size = 28.dp, iconSize = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(p.categoryName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Icon(Icons.Rounded.ExpandMore, null, tint = P.TextDim, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    categories.forEach { (id, name) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { menu = false; onPickCategory(id) })
                    }
                }
            }
            Text(
                p.timeLabel, color = Color(0xFFC9C9CF), fontSize = 14.sp, maxLines = 1,
                modifier = Modifier.clip(Pill).background(P.Chip).padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }
        if (!p.quote.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(P.Card).border(1.dp, Color(0xFF26262B), RoundedCornerShape(18.dp)).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(P.Green))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Pesan dari {0}", p.sourceLabel), color = P.TextDim, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(p.quote, color = Color(0xFFD0D0D6), fontSize = 12.sp, fontFamily = FontFamily.Monospace, lineHeight = 17.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!p.hint.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = P.Blue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(p.hint, color = Color(0xFFD0D0D6), fontSize = 13.sp, maxLines = 2)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).height(50.dp).clip(Pill).background(P.Chip).clickable(onClick = onIgnore).testTag("island_ignore"),
                contentAlignment = Alignment.Center
            ) { Text(tr("Abaikan"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            Row(
                Modifier.weight(1.25f).height(50.dp).clip(Pill).background(P.Blue).clickable(onClick = onAdd).testTag("island_add"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (p.isExpense) tr("Tambah pengeluaran") else tr("Tambah pemasukan"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Kartu konfirmasi dengan progres anggaran dan tombol Urungkan. */
@Composable
fun IslandConfirmedUndo(c: IslandConfirmed, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val P = IslandPalette
    Row(
        modifier.clip(RoundedCornerShape(44.dp)).background(P.Black).padding(horizontal = 14.dp, vertical = 14.dp).testTag("island_confirmed"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IslandIcon(Icons.Rounded.Check, Color(0xFF14230A), P.Lime, size = 58.dp, iconSize = 28.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Ditambahkan ke {0}", c.categoryName), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                if (c.budgetPercent != null) tr("{0} · {1}% anggaran", c.amount, c.budgetPercent) else c.amount,
                color = P.TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (c.budgetPercent != null) {
                Spacer(Modifier.height(8.dp))
                val frac = (c.budgetPercent / 100f).coerceIn(0f, 1f)
                val bar = if (c.budgetPercent >= 100) P.Red else if (c.budgetPercent >= 85) P.Yellow else P.Green
                Box(Modifier.fillMaxWidth().height(5.dp).clip(Pill).background(Color(0xFF2B2B30))) {
                    Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(Pill).background(bar))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.clip(Pill).background(P.BlueSoft).clickable(onClick = onUndo).padding(horizontal = 14.dp, vertical = 11.dp).testTag("island_undo"),
            contentAlignment = Alignment.Center
        ) { Text(tr("Urungkan"), color = Color(0xFF6BA6FF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
    }
}
