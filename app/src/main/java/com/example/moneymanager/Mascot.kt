package com.example.moneymanager

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.sin

/** Ekspresi Drako, maskot naga kecil DRACK. */
enum class DrakoMood { IDLE, CHEER, SLEEPY, SHY }

private val DrakoBody = Color(0xFFE5433A)
private val DrakoShade = Color(0xFFB42A24)
private val DrakoWing = Color(0xFFFF8A78)
private val DrakoBelly = Color(0xFFFFE6B3)
private val DrakoHorn = Color(0xFFFFC24D)
private val DrakoInk = Color(0xFF2A0F0C)
private val DrakoBlush = Color(0xFFFFB0B8)

/**
 * Drako: naga kecil penjaga koin, digambar sebagai vektor agar bisa bergerak.
 * Diam: bernapas, berkedip, sayap mengepak pelan. Bersorak: melompat dengan tangan terangkat.
 * Mengantuk: mata terpejam dan napas lambat. Malu: kedua tangan menutup mata (dipakai saat kata sandi diketik).
 */
@Composable
fun DrakoMascot(mood: DrakoMood, modifier: Modifier = Modifier, animate: Boolean = !rememberReduceMotion()) {
    val t = if (animate) {
        val inf = rememberInfiniteTransition(label = "drako")
        val v by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(if (mood == DrakoMood.SLEEPY) 3600 else 2400, easing = LinearEasing), RepeatMode.Restart), label = "t")
        v
    } else 0.2f
    Canvas(modifier.semantics { contentDescription = tr("Drako, maskot naga DRACK") }) { drawDrako(mood, t) }
}

/** Gambar Drako memenuhi kotak gambar. [t] 0..1 berulang menggerakkan napas, kedip, dan kepak. */
internal fun DrawScope.drawDrako(mood: DrakoMood, t: Float, stride: Float = 0f, zzz: Boolean = true) {
    val u = minOf(size.width, size.height) / 100f
    val wave = sin(t * 2f * PI.toFloat())
    val hop = if (mood == DrakoMood.CHEER) -maxOf(0f, sin(t * 4f * PI.toFloat())) * 7f else 0f
    val breathe = 1f + wave * (if (mood == DrakoMood.SLEEPY) 0.025f else 0.018f)
    val flap = if (mood == DrakoMood.CHEER) sin(t * 8f * PI.toFloat()) * 14f else wave * 6f
    // Kedip singkat di sekitar t = 0.62
    val blink = if (mood == DrakoMood.SLEEPY) 0f else { val d = kotlin.math.abs(t - 0.62f); if (d < 0.03f) d / 0.03f else 1f }
    fun o(x: Float, y: Float) = Offset((size.width - 100f * u) / 2f + x * u, (size.height - 100f * u) / 2f + (y + hop) * u)
    fun sz(w: Float, h: Float) = Size(w * u, h * u)

    // Bayangan di lantai, mengecil saat melompat
    val shadowW = 40f * (1f + hop / 30f)
    drawOval(Color.Black.copy(alpha = 0.12f), Offset(o(50f - shadowW / 2f, 0f).x, (size.height - 100f * u) / 2f + 93f * u), sz(shadowW, 5f))

    // Ekor dengan ujung sekop
    val tail = Path().apply {
        moveTo(o(66f, 78f).x, o(66f, 78f).y)
        cubicTo(o(84f, 82f).x, o(84f, 82f).y, o(90f, 70f).x, o(90f, 70f).y, o(86f, 60f).x, o(86f, 60f).y)
    }
    drawPath(tail, DrakoBody, style = Stroke(width = 7f * u, cap = StrokeCap.Round))
    val tip = Path().apply {
        moveTo(o(86f, 51f).x, o(86f, 51f).y); lineTo(o(92f, 61f).x, o(92f, 61f).y); lineTo(o(80f, 60f).x, o(80f, 60f).y); close()
    }
    drawPath(tip, DrakoHorn)

    // Sayap di belakang badan
    fun wing(side: Float) {
        val pivot = o(50f + side * 18f, 56f)
        rotate(side * (-12f - flap), pivot) {
            val p = Path().apply {
                moveTo(pivot.x, pivot.y)
                lineTo(o(50f + side * 38f, 40f).x, o(50f + side * 38f, 40f).y)
                quadraticBezierTo(o(50f + side * 36f, 52f).x, o(50f + side * 36f, 52f).y, o(50f + side * 40f, 58f).x, o(50f + side * 40f, 58f).y)
                quadraticBezierTo(o(50f + side * 31f, 58f).x, o(50f + side * 31f, 58f).y, o(50f + side * 30f, 66f).x, o(50f + side * 30f, 66f).y)
                quadraticBezierTo(o(50f + side * 24f, 62f).x, o(50f + side * 24f, 62f).y, pivot.x, pivot.y + 8f * u)
                close()
            }
            drawPath(p, DrakoWing)
        }
    }
    wing(-1f); wing(1f)

    // Badan, bernapas dari titik kaki
    scale(1f, breathe, pivot = o(50f, 90f)) {
        drawOval(DrakoBody, o(26f, 50f), sz(48f, 42f))
        drawOval(DrakoBelly, o(36f, 60f), sz(28f, 29f))
        for (i in 0..1) drawArc(DrakoHorn.copy(alpha = 0.55f), 20f, 140f, false, o(40f, 61f + i * 8f), sz(20f, 6f), style = Stroke(width = 1.4f * u, cap = StrokeCap.Round))
    }
    // Kaki
    // Kaki: saat berjalan [stride] mengangkat kaki kiri (>0) atau kanan (<0)
    drawOval(DrakoShade, o(33f, 86f - maxOf(0f, stride) * 5f), sz(14f, 8f))
    drawOval(DrakoShade, o(53f, 86f - maxOf(0f, -stride) * 5f), sz(14f, 8f))

    // Tangan: menempel di perut, atau terangkat saat bersorak
    fun arm(side: Float) {
        val up = mood == DrakoMood.CHEER
        val base = o(50f + side * 21f, 64f)
        rotate(if (up) side * -130f else side * -25f, base) {
            drawOval(DrakoShade, Offset(base.x - 4f * u, base.y - 2f * u), sz(8f, 14f))
        }
    }
    if (mood != DrakoMood.SHY) { arm(-1f); arm(1f) }

    // Tanduk
    fun horn(side: Float) {
        val p = Path().apply {
            moveTo(o(50f + side * 9f, 20f).x, o(50f + side * 9f, 20f).y)
            quadraticBezierTo(o(50f + side * 15f, 4f).x, o(50f + side * 15f, 4f).y, o(50f + side * 22f, 7f).x, o(50f + side * 22f, 7f).y)
            quadraticBezierTo(o(50f + side * 19f, 14f).x, o(50f + side * 19f, 14f).y, o(50f + side * 20f, 22f).x, o(50f + side * 20f, 22f).y)
            close()
        }
        drawPath(p, DrakoHorn)
    }
    horn(-1f); horn(1f)

    // Kepala besar (gaya chibi) dengan jambul duri kecil
    for (i in -1..1) drawCircle(DrakoShade, 3.6f * u, o(50f + i * 7f, 13.5f + kotlin.math.abs(i) * 1.5f))
    drawOval(DrakoBody, o(23f, 13f), sz(54f, 46f))
    // Moncong
    drawOval(DrakoWing.copy(alpha = 0.55f), o(38f, 40f), sz(24f, 14f))
    drawCircle(DrakoShade, 1.1f * u, o(46f, 44f)); drawCircle(DrakoShade, 1.1f * u, o(54f, 44f))

    // Mata
    for (side in listOf(-1f, 1f)) {
        val c = o(50f + side * 11f, 32f)
        when {
            mood == DrakoMood.SLEEPY -> drawArc(DrakoInk, 10f, 160f, false, Offset(c.x - 5f * u, c.y - 3f * u), sz(10f, 6f), style = Stroke(width = 2f * u, cap = StrokeCap.Round))
            mood == DrakoMood.CHEER -> drawArc(DrakoInk, 200f, 140f, false, Offset(c.x - 5f * u, c.y - 2f * u), sz(10f, 8f), style = Stroke(width = 2.4f * u, cap = StrokeCap.Round))
            else -> {
                val h = 15f * blink.coerceAtLeast(0.12f)
                drawOval(Color.White, Offset(c.x - 6f * u, c.y - h / 2f * u), sz(12f, h))
                if (blink > 0.4f) {
                    drawCircle(DrakoInk, 4.4f * u, Offset(c.x + side * 0.6f * u, c.y + 1.2f * u))
                    drawCircle(Color.White, 1.5f * u, Offset(c.x + 1.6f * u, c.y - 1.2f * u))
                }
            }
        }
        drawOval(DrakoBlush.copy(alpha = 0.6f), o(50f + side * 17f - 4.5f, 40f), sz(9f, 5f))
    }

    // Mulut
    val m = o(50f, 50f)
    when (mood) {
        DrakoMood.CHEER -> {
            val mouth = Path().apply {
                moveTo(m.x - 5f * u, m.y - 1f * u)
                quadraticBezierTo(m.x, m.y + 8f * u, m.x + 5f * u, m.y - 1f * u)
                close()
            }
            drawPath(mouth, DrakoInk)
            drawOval(DrakoBlush, Offset(m.x - 2.5f * u, m.y + 1.5f * u), sz(5f, 3f))
        }
        DrakoMood.SLEEPY -> {
            drawCircle(DrakoInk, 1.6f * u, m)
            // "z" kecil melayang
            if (zzz) {
            val zy = (t * 10f) % 10f
            translate(o(70f, 14f - zy).x - o(0f, 0f).x, 0f) {
                val zs = 6f * u; val y0 = o(0f, 14f - zy).y
                drawPath(Path().apply { moveTo(0f, y0); lineTo(zs, y0); lineTo(0f, y0 + zs); lineTo(zs, y0 + zs) }, DrakoInk.copy(alpha = 1f - zy / 10f), style = Stroke(width = 1.6f * u, cap = StrokeCap.Round))
            }
            }
        }
        else -> drawArc(DrakoInk, 20f, 140f, false, Offset(m.x - 4f * u, m.y - 3f * u), sz(8f, 5f), style = Stroke(width = 1.8f * u, cap = StrokeCap.Round))
    }

    // Malu: lengan naik dari badan, telapak menutup kedua mata
    if (mood == DrakoMood.SHY) for (side in listOf(-1f, 1f)) {
        val shoulder = o(50f + side * 21f, 62f)
        val paw = o(50f + side * 11f, 32f + wave * 0.6f)
        drawLine(DrakoShade, shoulder, paw, strokeWidth = 8f * u, cap = StrokeCap.Round)
        drawOval(DrakoShade, Offset(paw.x - 8f * u, paw.y - 6.5f * u), sz(16f, 13f))
        for (k in -1..1) drawCircle(DrakoBody, 1.4f * u, Offset(paw.x + k * 4f * u, paw.y - 4f * u))
    }
}

/** Fase siklus Drako di lembar streak, untuk pengujian dan pratinjau. */
internal data class DrakoPose(val x: Float, val lying: Float, val mood: DrakoMood, val stride: Float, val faceLeft: Boolean)

internal const val DRAKO_CYCLE_MS = 14000

/**
 * Siklus 14 detik: tidur rebahan, bangun, menggeliat, jalan ke kanan lalu ke kiri, kembali ke tengah,
 * berkedip, mengantuk, lalu rebahan lagi. [sec] = detik dalam siklus. [x] 0..1 = posisi di panggung.
 */
internal fun drakoPose(sec: Float): DrakoPose {
    fun seg(a: Float, b: Float) = ((sec - a) / (b - a)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
    val walking = sec in 6f..11f
    val stride = if (walking) sin((sec - 6f) * 2f * PI.toFloat() * 2.2f) else 0f
    val x = when {
        sec < 6f -> 0.5f
        sec < 7.5f -> 0.5f + 0.35f * ((sec - 6f) / 1.5f)
        sec < 10f -> 0.85f - 0.7f * ((sec - 7.5f) / 2.5f)
        sec < 11f -> 0.15f + 0.35f * ((sec - 10f) / 1f)
        else -> 0.5f
    }
    val lying = when {
        sec < 4f -> 1f
        sec < 5f -> 1f - seg(4f, 5f)
        sec < 13f -> 0f
        else -> seg(13f, 14f)
    }
    val mood = when {
        sec < 4.6f -> DrakoMood.SLEEPY
        sec < 6f -> DrakoMood.CHEER
        sec < 12.2f -> DrakoMood.IDLE
        else -> DrakoMood.SLEEPY
    }
    return DrakoPose(x, lying, mood, stride, faceLeft = sec in 7.5f..10f)
}

/** Panggung kecil tempat Drako hidup: tidur, bangun, dan jalan mondar-mandir. */
@Composable
fun DrakoStroll(modifier: Modifier = Modifier, drakoSize: androidx.compose.ui.unit.Dp = 72.dp, fixedSec: Float? = null) {
    val calm = rememberReduceMotion()
    val ms = if (fixedSec != null || calm) (fixedSec ?: 2f) * 1000f else {
        val inf = rememberInfiniteTransition(label = "stroll")
        val v by inf.animateFloat(0f, DRAKO_CYCLE_MS.toFloat(), infiniteRepeatable(tween(DRAKO_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart), label = "ms")
        v
    }
    val sec = ms / 1000f
    val pose = drakoPose(sec)
    Canvas(modifier.semantics { contentDescription = tr("Drako, maskot naga DRACK") }) {
        val d = drakoSize.toPx()
        val left = (size.width - d) * pose.x
        val top = size.height - d
        // "t" untuk napas dan kedip berjalan terus sepanjang siklus
        val t = (ms % 2400f) / 2400f
        inset(left, top, size.width - left - d, 0f) {
            val pivot = Offset(this.size.width / 2f, this.size.height * 0.9f)
            rotate(-82f * pose.lying, pivot) {
                scale(if (pose.faceLeft) -1f else 1f, 1f, pivot) {
                    drawDrako(pose.mood, t, pose.stride, zzz = false)
                }
            }
        }
        // Zzz tidak ikut berputar saat rebahan
        if (pose.mood == DrakoMood.SLEEPY) {
            val zy = (sec * 0.8f) % 1f
            for (k in 0..1) {
                val ph = (zy + k * 0.5f) % 1f
                val zs = d * (0.08f + 0.05f * ph)
                val zx = left + d * (if (pose.lying > 0.5f) 0.1f else 0.75f) + ph * d * 0.15f
                val zt = top + d * (if (pose.lying > 0.5f) 0.35f else 0.05f) - ph * d * 0.35f
                drawPath(Path().apply { moveTo(zx, zt); lineTo(zx + zs, zt); lineTo(zx, zt + zs); lineTo(zx + zs, zt + zs) },
                    DrakoInk.copy(alpha = 0.75f * (1f - ph)), style = Stroke(width = d * 0.022f, cap = StrokeCap.Round))
            }
        }
    }
}
