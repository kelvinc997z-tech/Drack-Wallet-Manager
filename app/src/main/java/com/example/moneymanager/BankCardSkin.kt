package com.example.moneymanager

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Tampilan kartu rekening bergaya kartu bank: gradien dan motif mengikuti identitas warna tiap bank/dompet digital.
 * Bukan logo resmi; hanya warna dan pola agar kartu mudah dikenali.
 */
data class BankSkin(val colors: List<Color>, val accent: Color, val pattern: String)

object BankSkins {
    private fun c(v: Long) = Color(v)
    private val map = mapOf(
        "bk:bca" to BankSkin(listOf(c(0xFF0A6FD1), c(0xFF005EB8), c(0xFF003F87)), c(0xFFFFFFFF), "waves"),
        "bk:bri" to BankSkin(listOf(c(0xFF0B63B8), c(0xFF00529C), c(0xFF0A3D7A)), c(0xFFF37021), "band"),
        "bk:bni" to BankSkin(listOf(c(0xFF0A7E9C), c(0xFF006883), c(0xFF00495C)), c(0xFFF15A23), "band"),
        "bk:mandiri" to BankSkin(listOf(c(0xFF0A4F94), c(0xFF003D79), c(0xFF002650)), c(0xFFFDB813), "waves"),
        "bk:bsi" to BankSkin(listOf(c(0xFF0A9B90), c(0xFF00857C), c(0xFF005F58)), c(0xFFF2C94C), "band"),
        "bk:btn" to BankSkin(listOf(c(0xFF1A6FC2), c(0xFF005BAA), c(0xFF003F7A)), c(0xFFFFD100), "diag"),
        "bk:cimb" to BankSkin(listOf(c(0xFFB31212), c(0xFF990000), c(0xFF5E0000)), c(0xFFFFFFFF), "diag"),
        "bk:permata" to BankSkin(listOf(c(0xFF14A04E), c(0xFF00843D), c(0xFF005A2A)), c(0xFFE30613), "circles"),
        "bk:danamon" to BankSkin(listOf(c(0xFFFFA43A), c(0xFFF7941D), c(0xFFD9730A)), c(0xFF003B7A), "band"),
        "bk:ocbc" to BankSkin(listOf(c(0xFFE0102A), c(0xFFD0021B), c(0xFF8E0013)), c(0xFFFFFFFF), "circles"),
        "bk:maybank" to BankSkin(listOf(c(0xFFFFD54F), c(0xFFFFC72C), c(0xFFE8A800)), c(0xFF1A1A1A), "diag"),
        "bk:jago" to BankSkin(listOf(c(0xFFFFCB3D), c(0xFFFDB913), c(0xFFF39C12)), c(0xFF5B2E91), "circles"),
        "bk:blu" to BankSkin(listOf(c(0xFF00A3E0), c(0xFF0077C8), c(0xFF0A4F9E)), c(0xFFFFFFFF), "waves"),
        "bk:seabank" to BankSkin(listOf(c(0xFFF97316), c(0xFFEA580C), c(0xFFB83E07)), c(0xFFFFFFFF), "circles"),
        "bk:jenius" to BankSkin(listOf(c(0xFF00A3C4), c(0xFF0074A6), c(0xFF00507A)), c(0xFFFFFFFF), "waves"),
        "bk:linebank" to BankSkin(listOf(c(0xFF1BC25C), c(0xFF06A847), c(0xFF047A33)), c(0xFFFFFFFF), "circles"),
        "ew:gopay" to BankSkin(listOf(c(0xFF00AED6), c(0xFF0093B8), c(0xFF007799)), c(0xFFFFFFFF), "circles"),
        "ew:ovo" to BankSkin(listOf(c(0xFF6A4FC0), c(0xFF4C3494), c(0xFF2E1D63)), c(0xFFFFFFFF), "waves"),
        "ew:dana" to BankSkin(listOf(c(0xFF2A9BF0), c(0xFF108EE9), c(0xFF0B6FD0)), c(0xFFFFFFFF), "waves"),
        "ew:shopeepay" to BankSkin(listOf(c(0xFFFF6A3D), c(0xFFEE4D2D), c(0xFFC5301A)), c(0xFFFFFFFF), "circles"),
        "ew:linkaja" to BankSkin(listOf(c(0xFFE8333A), c(0xFFD31F26), c(0xFF9E1218)), c(0xFFFFFFFF), "diag"),
    )

    /** Kulit kartu untuk merek ini; merek lain memakai warna mereknya sendiri dengan motif gelombang. */
    fun of(brand: Brand?): BankSkin? = brand?.let { b ->
        map[b.key] ?: Color(b.bg).let { base ->
            BankSkin(listOf(androidx.compose.ui.graphics.lerp(base, Color.White, 0.12f), base, androidx.compose.ui.graphics.lerp(base, Color.Black, 0.3f)), Color.White, "waves")
        }
    }

    /** Empat digit tersamar yang stabil per rekening (bukan nomor asli). */
    fun last4(id: Long): String = ((id * 7919L + 2741L) % 10000L).let { if (it < 0) -it else it }.toString().padStart(4, '0')
}

/** Motif kartu: gelombang, lingkaran, garis diagonal, atau pita aksen. */
fun DrawScope.drawBankPattern(skin: BankSkin) {
    val w = size.width; val h = size.height
    if (w < 1f) return
    when (skin.pattern) {
        "waves" -> for (k in 0 until 4) {
            val p = Path()
            var x = 0f
            p.moveTo(0f, h * (0.55f + k * 0.12f))
            while (x <= w) { p.lineTo(x, h * (0.55f + k * 0.12f) + sin(x / w * 6.2f + k) * h * 0.06f); x += 6f }
            drawPath(p, skin.accent.copy(alpha = 0.10f + k * 0.02f), style = Stroke(width = 1.6.dp.toPx()))
        }
        "circles" -> {
            drawCircle(Color.White.copy(alpha = 0.10f), w * 0.42f, Offset(w * 0.95f, h * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.08f), w * 0.30f, Offset(w * 0.78f, h * 1.02f))
            drawCircle(skin.accent.copy(alpha = 0.14f), w * 0.14f, Offset(w * 0.98f, h * 0.62f))
        }
        "diag" -> {
            var x = -h
            while (x < w) {
                drawLine(skin.accent.copy(alpha = 0.07f), Offset(x, h), Offset(x + h, 0f), strokeWidth = 10.dp.toPx())
                x += 28.dp.toPx()
            }
        }
        "band" -> {
            val p = Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.35f, h * 0.62f, w * 0.65f, h * 1.0f, w, h * 0.70f)
                lineTo(w, h * 0.80f)
                cubicTo(w * 0.65f, h * 1.08f, w * 0.35f, h * 0.72f, 0f, h * 0.88f)
                close()
            }
            drawPath(p, skin.accent.copy(alpha = 0.85f))
        }
    }
    // Kilap kartu dari kiri atas
    drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), Offset.Zero, Offset(w * 0.6f, h * 0.6f)))
}

/** Chip EMV emas. */
@Composable
fun CardChip(modifier: Modifier = Modifier) {
    Canvas(modifier.size(34.dp, 26.dp)) {
        val r = CornerRadius(5.dp.toPx())
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFF6E3A1), Color(0xFFD4AF37), Color(0xFFB8902A))), cornerRadius = r)
        val line = Color(0xFF8C6B1F).copy(alpha = 0.6f); val sw = 1.dp.toPx()
        drawLine(line, Offset(size.width * 0.33f, 0f), Offset(size.width * 0.33f, size.height), sw)
        drawLine(line, Offset(size.width * 0.67f, 0f), Offset(size.width * 0.67f, size.height), sw)
        drawLine(line, Offset(0f, size.height * 0.5f), Offset(size.width * 0.33f, size.height * 0.5f), sw)
        drawLine(line, Offset(size.width * 0.67f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), sw)
        drawRoundRect(line, Offset(size.width * 0.33f, size.height * 0.25f), Size(size.width * 0.34f, size.height * 0.5f), CornerRadius(3.dp.toPx()), style = Stroke(sw))
    }
}

/** Ikon nirsentuh (contactless). */
@Composable
fun ContactlessMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        for (k in 0 until 3) {
            val r = size.minDimension * (0.25f + k * 0.22f)
            drawArc(color.copy(alpha = 0.9f), -50f, 100f, false, Offset(size.width * 0.1f - r, size.height / 2 - r), Size(r * 2, r * 2), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
