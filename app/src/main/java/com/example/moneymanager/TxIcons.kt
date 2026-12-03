package com.example.moneymanager

import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Jenis transaksi untuk ikon aksi: Pengeluaran (↑ uang keluar), Pemasukan (↓ uang masuk), Transfer (⇄). Sama dengan website. */
enum class TxKind { EXPENSE, INCOME, TRANSFER }

/** Warna kotak aksi utama (biru) dan sekunder (abu gelap), sesuai desain ikon. */
val TxTileBlue = Color(0xFF6D4AE8)
val TxTileDark = Color(0xFF1B1D1C)

/**
 * Ikon panah transaksi bergaya membulat (tangkai + kepala segitiga bersudut bulat).
 * Digambar dalam kotak 24×24 lalu diskalakan, jadi tajam di semua ukuran.
 */
@Composable
fun TxGlyph(kind: TxKind, tint: Color = Color.White, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val stroke = 2.6f * u
        fun line(a: Offset, b: Offset) = drawLine(tint, a, b, strokeWidth = stroke, cap = StrokeCap.Round)
        fun head(a: Offset, b: Offset, c: Offset) {
            val path = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }
            drawPath(path, tint, style = Fill)
            drawPath(path, tint, style = Stroke(width = stroke * 0.9f, join = StrokeJoin.Round))
        }
        when (kind) {
            TxKind.EXPENSE -> { // panah ke atas (uang keluar)
                line(p(12f, 19.5f), p(12f, 11f))
                head(p(7f, 11.5f), p(17f, 11.5f), p(12f, 5.2f))
            }
            TxKind.INCOME -> { // panah ke bawah (uang masuk)
                line(p(12f, 4.5f), p(12f, 13f))
                head(p(7f, 12.5f), p(17f, 12.5f), p(12f, 18.8f))
            }
            TxKind.TRANSFER -> {
                // Atas: batang ke kanan dengan setengah kepala di atas; bawah: batang ke kiri dengan setengah kepala di bawah
                line(p(5f, 10f), p(18.5f, 10f))
                head(p(13.2f, 5.6f), p(18.8f, 10f), p(13.2f, 10f))
                line(p(19f, 14f), p(5.5f, 14f))
                head(p(10.8f, 18.4f), p(5.2f, 14f), p(10.8f, 14f))
            }
        }
    }
}

/** Kotak aksi bersudut membulat dengan ikon transaksi; [highlighted] = biru (aksi utama). */
@Composable
fun TxActionTile(
    kind: TxKind,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    labelColor: Color = Color.White,
    tileSize: Dp = 54.dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.pressScale(targetScale = 0.92f) { onClick() }.testTag(testTag)
    ) {
        // Thumbelina: tombol utama warna tema (#F5C7C9) bertepi putih, lainnya kaca putih; ikon memakai ink tema
        val th = ThemeState.theme?.takeIf { it.fx == "flowers" }
        val shape = RoundedCornerShape(tileSize * 0.32f)
        Box(
            Modifier.size(tileSize).clip(shape)
                .background(th?.let { if (highlighted) it.cta else if (it.dark) it.card else Color.White.copy(alpha = 0.55f) } ?: if (highlighted) TxTileBlue else TxTileDark)
                .then(if (th != null) Modifier.border(1.dp, if (th.dark) Color.White.copy(alpha = 0.3f) else Color.White, shape) else Modifier),
            contentAlignment = Alignment.Center
        ) { TxGlyph(kind, th?.let { if (highlighted) it.ctaInk else it.ink } ?: Color.White, size = tileSize * 0.46f) }
        Text(label, color = labelColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
