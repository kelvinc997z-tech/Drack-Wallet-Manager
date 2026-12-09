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

/** Template kartu = produk nyata sebuah bank (mis. Mandiri Debit Gold, BCA Flazz). Hanya warna & motif, bukan logo/desain resmi. */
data class CardVariant(val id: String, val name: String, val skin: BankSkin)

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

    private fun v(id: String, name: String, a: Long, b: Long, c: Long, accent: Long, pattern: String) =
        CardVariant(id, name, BankSkin(listOf(c(a), c(b), c(c)), c(accent), pattern))
    private val SILVER = longArrayOf(0xFFE3E7EC, 0xFFC3CAD3, 0xFF8E97A3)
    private val GRAPHITE = longArrayOf(0xFF4A505A, 0xFF2B2F36, 0xFF14161A)
    private val GOLD = longArrayOf(0xFFF3D78A, 0xFFD4AF37, 0xFF9C7A1C)
    private fun silver(id: String, name: String, accent: Long, pattern: String) = v(id, name, SILVER[0], SILVER[1], SILVER[2], accent, pattern)
    private fun graphite(id: String, name: String, accent: Long, pattern: String) = v(id, name, GRAPHITE[0], GRAPHITE[1], GRAPHITE[2], accent, pattern)
    private fun gold(id: String, name: String, accent: Long, pattern: String) = v(id, name, GOLD[0], GOLD[1], GOLD[2], accent, pattern)

    /** Produk kartu per bank/dompet digital (urutan pertama = bawaan tampilan merek). */
    private val variants: Map<String, List<CardVariant>> = mapOf(
        "bk:bca" to listOf(
            v("everyday", "BCA Everyday", 0xFF0A6FD1, 0xFF005EB8, 0xFF003F87, 0xFFFFFFFF, "waves"),
            gold("gold", "BCA Debit Gold", 0xFF0A4F94, "waves"),
            silver("platinum", "BCA Platinum", 0xFF005EB8, "waves"),
            graphite("black", "BCA Black", 0xFF4FA3F0, "diag"),
            v("flazz", "BCA Flazz", 0xFFFFFFFF, 0xFFE8F1FB, 0xFFB9D4F0, 0xFF005EB8, "band"),
        ),
        "bk:mandiri" to listOf(
            v("debit", "Mandiri Debit", 0xFF0A4F94, 0xFF003D79, 0xFF002650, 0xFFFDB813, "waves"),
            gold("gold", "Mandiri Gold", 0xFF003D79, "waves"),
            graphite("platinum", "Mandiri Platinum", 0xFFFDB813, "waves"),
            v("emoney", "Mandiri e-money", 0xFFFFD54F, 0xFFFDB813, 0xFFE09A00, 0xFF003D79, "band"),
            v("livin", "Livin' by Mandiri", 0xFF3FA9F5, 0xFF1B7FD1, 0xFF0A4F94, 0xFFFDB813, "circles"),
        ),
        "bk:bri" to listOf(
            v("britama", "BRI Britama", 0xFF0B63B8, 0xFF00529C, 0xFF0A3D7A, 0xFFF37021, "band"),
            v("simpedes", "BRI Simpedes", 0xFFFFFFFF, 0xFFE6EFFA, 0xFFB4CCE8, 0xFF00529C, "band"),
            v("brizzi", "BRIZZI", 0xFFFF9248, 0xFFF37021, 0xFFB94F0B, 0xFF00529C, "diag"),
            gold("gold", "BRI Gold", 0xFF00529C, "band"),
            graphite("platinum", "BRI Platinum", 0xFFF37021, "band"),
        ),
        "bk:bni" to listOf(
            v("taplus", "BNI Taplus", 0xFF0A7E9C, 0xFF006883, 0xFF00495C, 0xFFF15A23, "band"),
            silver("silver", "BNI Debit Silver", 0xFF006883, "band"),
            gold("gold", "BNI Debit Gold", 0xFF006883, "band"),
            graphite("emerald", "BNI Emerald", 0xFFF15A23, "diag"),
            v("tapcash", "BNI TapCash", 0xFFF47B3F, 0xFFF15A23, 0xFFB93D0E, 0xFF006883, "circles"),
        ),
        "bk:bsi" to listOf(
            v("mudharabah", "BSI Tabungan Mudharabah", 0xFF0A9B90, 0xFF00857C, 0xFF005F58, 0xFFF2C94C, "band"),
            gold("gold", "BSI Gold", 0xFF00857C, "band"),
            graphite("platinum", "BSI Platinum", 0xFFF2C94C, "band"),
        ),
        "bk:btn" to listOf(
            v("batara", "BTN Batara", 0xFF1A6FC2, 0xFF005BAA, 0xFF003F7A, 0xFFFFD100, "diag"),
            gold("gold", "BTN Gold", 0xFF005BAA, "diag"),
        ),
        "bk:cimb" to listOf(
            v("niaga", "CIMB Niaga Xtra", 0xFFB31212, 0xFF990000, 0xFF5E0000, 0xFFFFFFFF, "diag"),
            graphite("platinum", "CIMB Niaga Platinum", 0xFFE30613, "diag"),
            gold("gold", "CIMB Niaga Gold", 0xFF990000, "diag"),
        ),
        "bk:permata" to listOf(
            v("debit", "PermataBank Debit", 0xFF14A04E, 0xFF00843D, 0xFF005A2A, 0xFFE30613, "circles"),
            graphite("platinum", "PermataBank Platinum", 0xFF14A04E, "circles"),
        ),
        "bk:ocbc" to listOf(
            v("nyala", "OCBC NYALA", 0xFFE0102A, 0xFFD0021B, 0xFF8E0013, 0xFFFFFFFF, "circles"),
            graphite("platinum", "OCBC Platinum", 0xFFE0102A, "circles"),
        ),
        "bk:jago" to listOf(
            v("jago", "Bank Jago", 0xFFFFCB3D, 0xFFFDB913, 0xFFF39C12, 0xFF5B2E91, "circles"),
            graphite("black", "Jago Kartu Hitam", 0xFFFDB913, "circles"),
        ),
        "bk:jenius" to listOf(
            v("blue", "Jenius Card", 0xFF00A3C4, 0xFF0074A6, 0xFF00507A, 0xFFFFFFFF, "waves"),
            graphite("black", "Jenius Black", 0xFF00A3C4, "waves"),
            silver("platinum", "Jenius Platinum", 0xFF0074A6, "waves"),
        ),
        "bk:seabank" to listOf(
            v("orange", "SeaBank", 0xFFF97316, 0xFFEA580C, 0xFFB83E07, 0xFFFFFFFF, "circles"),
            graphite("black", "SeaBank Hitam", 0xFFF97316, "circles"),
        ),
        "ew:gopay" to listOf(
            v("gopay", "GoPay", 0xFF00AED6, 0xFF0093B8, 0xFF007799, 0xFFFFFFFF, "circles"),
            v("plus", "GoPay Plus", 0xFF1F2A44, 0xFF121A2E, 0xFF0A0F1C, 0xFF00AED6, "circles"),
        ),
        "ew:ovo" to listOf(
            v("ovo", "OVO", 0xFF6A4FC0, 0xFF4C3494, 0xFF2E1D63, 0xFFFFFFFF, "waves"),
            v("premier", "OVO Premier", 0xFF2A2A2E, 0xFF18181B, 0xFF0A0A0C, 0xFF6A4FC0, "waves"),
        ),
        "ew:dana" to listOf(
            v("dana", "DANA", 0xFF2A9BF0, 0xFF108EE9, 0xFF0B6FD0, 0xFFFFFFFF, "waves"),
            v("premium", "DANA Premium", 0xFF23324A, 0xFF16233A, 0xFF0B1424, 0xFF108EE9, "waves"),
        ),
    )

    fun variantsOf(brandKey: String?): List<CardVariant> = brandKey?.let { variants[it] }.orEmpty()

    /** Kulit untuk merek + template pilihan; template tak dikenal → kulit bawaan merek. */
    fun of(brand: Brand?, variantId: String?): BankSkin? =
        variantsOf(brand?.key).firstOrNull { it.id == variantId }?.skin ?: of(brand)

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
